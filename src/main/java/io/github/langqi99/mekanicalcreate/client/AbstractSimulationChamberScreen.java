package io.github.langqi99.aenx_mekanical_create.client;

import io.github.langqi99.aenx_mekanical_create.content.SimulationChamberBlockEntity;
import mekanism.client.gui.GuiConfigurableTile;
import mekanism.client.gui.element.GuiElement;
import mekanism.client.gui.element.bar.GuiVerticalPowerBar;
import mekanism.client.gui.element.gauge.GaugeType;
import mekanism.client.gui.element.gauge.GuiFluidGauge;
import mekanism.client.gui.element.progress.GuiProgress;
import mekanism.client.gui.element.progress.ProgressType;
import mekanism.client.gui.element.tab.GuiEnergyTab;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import mekanism.common.inventory.warning.WarningTracker.WarningType;
import mekanism.common.tile.component.config.DataType;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

abstract class AbstractSimulationChamberScreen<TILE extends SimulationChamberBlockEntity> extends GuiConfigurableTile<TILE, MekanismTileContainer<TILE>> {
   protected AbstractSimulationChamberScreen(MekanismTileContainer<TILE> var1, Inventory var2, Component var3) {
      super(var1, var2, var3);
      if (((SimulationChamberBlockEntity)var1.getTileEntity()).supportsFluids()) {
         this.imageWidth += 92;
         this.inventoryLabelX += 46;
      }

      this.imageHeight += 36;
      this.inventoryLabelY += 36;
      this.dynamicSlots = true;
   }

   protected void addGuiElements() {
      super.addGuiElements();
      ((GuiVerticalPowerBar)this.addRenderableWidget(new GuiVerticalPowerBar(this, ((SimulationChamberBlockEntity)this.tile).getEnergyContainer(), 11, 24)))
         .warning(WarningType.NOT_ENOUGH_ENERGY, ((SimulationChamberBlockEntity)this.tile)::isEnergyStarved);
      short var1;
      if (((SimulationChamberBlockEntity)this.tile).supportsFluids()) {
         for (int var2 = 0; var2 < 2; var2++) {
            int var3 = var2;
            this.addRenderableWidget(
               new GuiFluidGauge(
                  () -> ((SimulationChamberBlockEntity)this.tile).getInputFluidTanks().get(var3),
                  () -> ((SimulationChamberBlockEntity)this.tile).getFluidTanks(null),
                  GaugeType.SMALL.with(DataType.INPUT),
                  this,
                  128 + var2 * 20,
                  24
               )
            );
            this.addRenderableWidget(
               new GuiFluidGauge(
                  () -> ((SimulationChamberBlockEntity)this.tile).getOutputFluidTanks().get(var3),
                  () -> ((SimulationChamberBlockEntity)this.tile).getFluidTanks(null),
                  GaugeType.SMALL.with(DataType.OUTPUT),
                  this,
                  202 + var2 * 20,
                  24
               )
            );
         }

         var1 = 170;
      } else {
         var1 = 123;
      }

      this.addRenderableWidget(new GuiProgress(((SimulationChamberBlockEntity)this.tile)::getScaledProgress, ProgressType.SMALL_RIGHT, this, var1, 55));
      this.addRenderableWidget(
         new GuiElement(this, var1, 43, 28, 9) {
            public void drawBackground(@NotNull GuiGraphics var1, int var2, int var3, float var4) {
               int var5 = ((SimulationChamberBlockEntity)AbstractSimulationChamberScreen.this.tile).getParallelProcessCount();
               if (var5 > 1) {
                  String var6 = ((SimulationChamberBlockEntity)AbstractSimulationChamberScreen.this.tile).getActiveLaneCount() + "/" + var5;
                  var1.drawString(this.font(), var6, this.getX() + (this.width - this.font().width(var6)) / 2, this.getY(), 4210752, false);
               }
            }

            public void renderToolTip(@NotNull GuiGraphics var1, int var2, int var3) {
               int var4 = ((SimulationChamberBlockEntity)AbstractSimulationChamberScreen.this.tile).getParallelProcessCount();
               if (var4 > 1) {
                  var1.renderTooltip(
                     this.font(),
                     Component.translatable(
                        "gui.aenx_mekanical_create.parallel_lanes.tooltip",
                        new Object[]{
                           ((SimulationChamberBlockEntity)AbstractSimulationChamberScreen.this.tile).getActiveLaneCount(),
                           ((SimulationChamberBlockEntity)AbstractSimulationChamberScreen.this.tile).getRunningLaneCount(),
                           var4
                        }
                     ),
                     var2,
                     var3
                  );
               }
            }
         }
      );
      this.addRenderableWidget(
         new GuiEnergyTab(this, ((SimulationChamberBlockEntity)this.tile).getEnergyContainer(), ((SimulationChamberBlockEntity)this.tile)::getActive)
      );
   }

   protected void drawForegroundText(@NotNull GuiGraphics var1, int var2, int var3) {
      this.renderTitleText(var1);
      this.renderInventoryText(var1);
      super.drawForegroundText(var1, var2, var3);
   }
}
