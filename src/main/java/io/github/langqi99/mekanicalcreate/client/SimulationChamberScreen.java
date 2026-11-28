package io.github.langqi99.mekanicalcreate.client;

import io.github.langqi99.mekanicalcreate.content.SimulationChamberBlockEntity;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class SimulationChamberScreen extends AbstractSimulationChamberScreen<SimulationChamberBlockEntity> {
   public SimulationChamberScreen(MekanismTileContainer<SimulationChamberBlockEntity> var1, Inventory var2, Component var3) {
      super(var1, var2, var3);
   }
}
