package io.github.langqi99.aenx_mekanical_create.content;

import io.github.langqi99.aenx_mekanical_create.registry.ModMenus;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import net.minecraft.world.entity.player.Inventory;

public final class MekanicalFactoryContainer extends MekanismTileContainer<MekanicalFactoryControllerBlockEntity> {
   public MekanicalFactoryContainer(int var1, Inventory var2, MekanicalFactoryControllerBlockEntity var3) {
      super(ModMenus.FLUID_MEKANICAL_FACTORY, var1, var2, var3);
   }

   protected int getInventoryXOffset() {
      return MekanicalFactoryGuiLayout.inventoryXOffset(
         ((MekanicalFactoryControllerBlockEntity)this.tile).getFluidTankCount(), ((MekanicalFactoryControllerBlockEntity)this.tile).getCatalystSlotCount()
      );
   }

   protected int getInventoryYOffset() {
      return 106;
   }
}
