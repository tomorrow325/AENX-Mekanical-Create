package io.github.langqi99.aenx_mekanical_create.content;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Collectors;

final class StackedOutputCapacity<K> {
   private final int slotCount;
   private List<StackedOutputCapacity.Stack<K>> contents;

   StackedOutputCapacity(int var1, List<StackedOutputCapacity.Stack<K>> var2) {
      if (var1 <= 0) {
         throw new IllegalArgumentException("slotCount must be positive");
      } else if (var2.size() > var1) {
         throw new IllegalArgumentException("initial contents exceed slot count");
      } else {
         this.slotCount = var1;
         this.contents = new ArrayList<>(var1);

         for (StackedOutputCapacity.Stack var4 : var2) {
            this.contents.add(var4.copy());
         }

         while (this.contents.size() < var1) {
            this.contents.add(StackedOutputCapacity.Stack.empty());
         }
      }
   }

   boolean tryReserve(List<StackedOutputCapacity.Stack<K>> var1) {
      List var2 = this.snapshot();

      for (StackedOutputCapacity.Stack var4 : var1) {
         int var5 = var4.count;
         if (var5 != 0) {
            for (int var6 = 0; var6 < this.slotCount && var5 > 0; var6++) {
               StackedOutputCapacity.Stack var7 = (StackedOutputCapacity.Stack)var2.get(var6);
               if (var7.count != 0 && Objects.equals(var7.key, var4.key)) {
                  int var8 = Math.min(var7.maxStackSize, var4.maxStackSize);
                  int var9 = Math.min(var5, Math.max(0, var8 - var7.count));
                  if (var9 > 0) {
                     var2.set(var6, var7.withCount(var7.count + var9));
                     var5 -= var9;
                  }
               }
            }

            for (int var10 = 0; var10 < this.slotCount && var5 > 0; var10++) {
               if (((StackedOutputCapacity.Stack)var2.get(var10)).count == 0) {
                  int var11 = Math.min(var5, var4.maxStackSize);
                  var2.set(var10, var4.withCount(var11));
                  var5 -= var11;
               }
            }

            if (var5 > 0) {
               return false;
            }
         }
      }

      this.contents = var2;
      return true;
   }

   <U> StackedOutputCapacity.Admission<U> admit(
      List<StackedOutputCapacity.Stack<K>> var1, Supplier<StackedOutputCapacity.RolledOutput<K, U>> var2, boolean var3
   ) {
      StackedOutputCapacity var4 = this.copy();
      if (var4.tryReserve(var1)) {
         StackedOutputCapacity.RolledOutput var7 = (StackedOutputCapacity.RolledOutput)var2.get();
         StackedOutputCapacity var8 = this.copy();
         this.contents = var8.tryReserve(var7.results) ? var8.snapshot() : var4.snapshot();
         return StackedOutputCapacity.Admission.accepted(var7.value);
      } else if (var3) {
         return StackedOutputCapacity.Admission.stopped();
      } else {
         StackedOutputCapacity.RolledOutput var5 = (StackedOutputCapacity.RolledOutput)var2.get();
         StackedOutputCapacity var6 = this.copy();
         if (var6.tryReserve(var5.results)) {
            this.contents = var6.snapshot();
            return StackedOutputCapacity.Admission.accepted(var5.value);
         } else {
            return StackedOutputCapacity.Admission.blocked(var5.value);
         }
      }
   }

   StackedOutputCapacity<K> copy() {
      return new StackedOutputCapacity<>(this.slotCount, this.contents);
   }

   List<StackedOutputCapacity.Stack<K>> snapshot() {
      return this.contents.stream().map(StackedOutputCapacity.Stack::copy).collect(Collectors.toCollection(ArrayList::new));
   }

   static record Admission<U>(StackedOutputCapacity.AdmissionStatus status, Optional<U> value) {
      private static <U> StackedOutputCapacity.Admission<U> accepted(U var0) {
         return new StackedOutputCapacity.Admission<>(StackedOutputCapacity.AdmissionStatus.ACCEPTED, Optional.of((U)var0));
      }

      private static <U> StackedOutputCapacity.Admission<U> stopped() {
         return new StackedOutputCapacity.Admission<>(StackedOutputCapacity.AdmissionStatus.STOPPED, Optional.empty());
      }

      private static <U> StackedOutputCapacity.Admission<U> blocked(U var0) {
         return new StackedOutputCapacity.Admission<>(StackedOutputCapacity.AdmissionStatus.BLOCKED, Optional.of((U)var0));
      }
   }

   static enum AdmissionStatus {
      ACCEPTED,
      STOPPED,
      BLOCKED;

      private AdmissionStatus() {
      }
   }

   static record RolledOutput<K, U>(List<StackedOutputCapacity.Stack<K>> results, U value) {
      RolledOutput(List<StackedOutputCapacity.Stack<K>> results, U value) {
         results = List.copyOf(results);
         this.results = results;
         this.value = (U)value;
      }
   }

   static record Stack<K>(K key, int count, int maxStackSize) {
      Stack(K key, int count, int maxStackSize) {
         if (count < 0) {
            throw new IllegalArgumentException("count cannot be negative");
         } else if (count > 0 && maxStackSize <= 0) {
            throw new IllegalArgumentException("maxStackSize must be positive");
         } else if (count > 0 && key == null) {
            throw new IllegalArgumentException("non-empty stack requires a key");
         } else {
            this.key = (K)key;
            this.count = count;
            this.maxStackSize = maxStackSize;
         }
      }

      static <K> StackedOutputCapacity.Stack<K> empty() {
         return new StackedOutputCapacity.Stack<>(null, 0, 0);
      }

      private StackedOutputCapacity.Stack<K> withCount(int var1) {
         return var1 == 0 ? empty() : new StackedOutputCapacity.Stack<>(this.key, var1, this.maxStackSize);
      }

      private StackedOutputCapacity.Stack<K> copy() {
         return new StackedOutputCapacity.Stack<>(this.key, this.count, this.maxStackSize);
      }
   }
}
