package io.github.langqi99.aenx_mekanical_create.content;

import java.util.List;
import mekanism.api.inventory.IInventorySlot;
import mekanism.common.inventory.slot.BasicInventorySlot;
import mekanism.common.lib.multiblock.MultiblockCache;
import mekanism.common.lib.multiblock.MultiblockCache.RejectContents;

public final class MekanicalFactoryMultiblockCache extends MultiblockCache<MekanicalFactoryMultiblockData> {
   public MekanicalFactoryMultiblockCache() {
   }

   public void sync(MekanicalFactoryMultiblockData var1) {
      padInventory(this.getInventorySlots(null), var1.getInventorySlots(null).size());
      super.sync(var1);
   }

   public void merge(MultiblockCache<MekanicalFactoryMultiblockData> var1, RejectContents var2) {
      List var3 = this.getInventorySlots(null);
      List var4 = var1.getInventorySlots(null);
      int var5 = Math.max(var3.size(), var4.size());
      padInventory(var3, var5);
      padInventory(var4, var5);
      super.merge(var1, var2);
   }

   private static void padInventory(List<IInventorySlot> var0, int var1) {
      while (var0.size() < var1) {
         var0.add(BasicInventorySlot.at(null, 0, 0));
      }
   }
}
