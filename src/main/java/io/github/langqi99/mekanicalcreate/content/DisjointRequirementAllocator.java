package io.github.langqi99.aenx_mekanical_create.content;

import java.util.Arrays;
import java.util.List;
import java.util.function.BiPredicate;
import java.util.function.IntUnaryOperator;
import java.util.function.ToIntFunction;
import org.jetbrains.annotations.Nullable;

final class DisjointRequirementAllocator {
   private DisjointRequirementAllocator() {
   }

   @Nullable
   static <S> DisjointRequirementAllocator.Allocation allocate(
      List<S> var0, ToIntFunction<S> var1, int var2, IntUnaryOperator var3, BiPredicate<S, Integer> var4
   ) {
      int[] var5 = new int[var0.size()];
      int[] var6 = new int[var2];
      Arrays.fill(var6, -1);

      for (int var7 = 0; var7 < var2; var7++) {
         int var8 = var3.applyAsInt(var7);
         if (var8 < 0) {
            throw new IllegalArgumentException("Requirement demand cannot be negative");
         }

         for (int var9 = 0; var9 < var0.size() && var8 > 0; var9++) {
            Object var10 = var0.get(var9);
            if (var4.test(var10, var7)) {
               int var11 = Math.max(0, var1.applyAsInt(var10) - var5[var9]);
               int var12 = Math.min(var11, var8);
               if (var12 > 0) {
                  var5[var9] += var12;
                  var8 -= var12;
                  if (var6[var7] < 0) {
                     var6[var7] = var9;
                  }
               }
            }
         }

         if (var8 > 0) {
            return null;
         }
      }

      return new DisjointRequirementAllocator.Allocation(var5, var6);
   }

   static record Allocation(int[] usedBySlot, int[] firstSlotByRequirement) {
      Allocation(int[] usedBySlot, int[] firstSlotByRequirement) {
         usedBySlot = (int[])usedBySlot.clone();
         firstSlotByRequirement = (int[])firstSlotByRequirement.clone();
         this.usedBySlot = usedBySlot;
         this.firstSlotByRequirement = firstSlotByRequirement;
      }

      public int[] usedBySlot() {
         return (int[])this.usedBySlot.clone();
      }

      public int[] firstSlotByRequirement() {
         return (int[])this.firstSlotByRequirement.clone();
      }
   }
}
