package io.github.langqi99.aenx_mekanical_create.content;

import java.util.List;
import java.util.function.Supplier;
import net.minecraft.world.item.ItemStack;

final class FanOutputCapacity {
   private static final int DEFAULT_SLOT_LIMIT = 64;
   private final StackedOutputCapacity<FanOutputCapacity.ItemKey> contents;

   FanOutputCapacity(int var1, List<ItemStack> var2) {
      if (var1 <= 0) {
         throw new IllegalArgumentException("slotCount must be positive");
      } else if (var2.size() > var1) {
         throw new IllegalArgumentException("initial contents exceed slot count");
      } else {
         List var3 = var2.stream().map(FanOutputCapacity::describe).toList();
         this.contents = new StackedOutputCapacity<>(var1, var3);
      }
   }

   StackedOutputCapacity.Admission<List<ItemStack>> admit(List<ItemStack> var1, Supplier<List<ItemStack>> var2, boolean var3) {
      return this.contents.admit(var1.stream().map(FanOutputCapacity::describe).toList(), () -> {
         List var1x = (List)var2.get();
         return new StackedOutputCapacity.RolledOutput<>(var1x.stream().map(FanOutputCapacity::describe).toList(), var1x);
      }, var3);
   }

   private static StackedOutputCapacity.Stack<FanOutputCapacity.ItemKey> describe(ItemStack var0) {
      return var0.isEmpty()
         ? StackedOutputCapacity.Stack.empty()
         : new StackedOutputCapacity.Stack<>(new FanOutputCapacity.ItemKey(var0), var0.getCount(), Math.min(64, var0.getMaxStackSize()));
   }

   private static final class ItemKey {
      private final ItemStack exemplar;
      private final int hash;

      private ItemKey(ItemStack var1) {
         this.exemplar = var1.copyWithCount(1);
         this.hash = ItemStack.hashItemAndComponents(this.exemplar);
      }

      @Override
      public boolean equals(Object var1) {
         if (this == var1) {
            return true;
         } else {
            if (var1 instanceof FanOutputCapacity.ItemKey var2 && ItemStack.isSameItemSameComponents(this.exemplar, var2.exemplar)) {
               return true;
            }

            return false;
         }
      }

      @Override
      public int hashCode() {
         return this.hash;
      }
   }
}
