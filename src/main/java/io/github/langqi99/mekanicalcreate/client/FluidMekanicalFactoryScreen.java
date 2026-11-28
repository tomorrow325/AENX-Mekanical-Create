package io.github.langqi99.aenx_mekanical_create.client;

import io.github.langqi99.aenx_mekanical_create.content.MekanicalFactoryContainer;
import io.github.langqi99.aenx_mekanical_create.content.MekanicalFactoryControllerBlockEntity;
import io.github.langqi99.aenx_mekanical_create.content.MekanicalFactoryGuiLayout;
import java.util.ArrayList;
import java.util.List;
import mekanism.api.inventory.IInventorySlot;
import mekanism.client.gui.GuiMekanismTile;
import mekanism.client.gui.element.bar.GuiVerticalPowerBar;
import mekanism.client.gui.element.gauge.GaugeType;
import mekanism.client.gui.element.gauge.GuiFluidGauge;
import mekanism.client.gui.element.progress.GuiProgress;
import mekanism.client.gui.element.progress.ProgressType;
import mekanism.client.gui.element.tab.GuiEnergyTab;
import mekanism.common.MekanismLang;
import mekanism.common.inventory.container.slot.InventoryContainerSlot;
import mekanism.common.inventory.warning.WarningTracker.WarningType;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.util.text.EnergyDisplay;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

public final class FluidMekanicalFactoryScreen extends GuiMekanismTile<MekanicalFactoryControllerBlockEntity, MekanicalFactoryContainer> {
   private final List<GuiFluidGauge> inputGauges = new ArrayList<>();
   private final List<GuiFluidGauge> outputGauges = new ArrayList<>();

   public FluidMekanicalFactoryScreen(MekanicalFactoryContainer var1, Inventory var2, Component var3) {
      super(var1, var2, var3);
      int var4 = ((MekanicalFactoryControllerBlockEntity)this.tile).getFluidTankCount();
      int var5 = ((MekanicalFactoryControllerBlockEntity)this.tile).getCatalystSlotCount();
      this.imageWidth = MekanicalFactoryGuiLayout.imageWidth(var4, var5);
      this.imageHeight = 190;
      this.inventoryLabelX = MekanicalFactoryGuiLayout.inventoryLabelX(var4, var5);
      this.inventoryLabelY = 95;
      this.dynamicSlots = true;
   }

   protected void addGuiElements() {
      super.addGuiElements();
      this.inputGauges.clear();
      this.outputGauges.clear();
      ((GuiVerticalPowerBar)this.addRenderableWidget(
            new GuiVerticalPowerBar(this, ((MekanicalFactoryControllerBlockEntity)this.tile).getEnergyContainer(), 11, 24)
         ))
         .warning(WarningType.NOT_ENOUGH_ENERGY, ((MekanicalFactoryControllerBlockEntity)this.tile)::isEnergyStarved);
      int var1 = ((MekanicalFactoryControllerBlockEntity)this.tile).getFluidTankCount();
      int var2 = ((MekanicalFactoryControllerBlockEntity)this.tile).getCatalystSlotCount();

      for (int var3 = 0; var3 < var1; var3++) {
         int var4 = var3;
         GuiFluidGauge var5 = (GuiFluidGauge)this.addRenderableWidget(
            new GuiFluidGauge(
               () -> ((MekanicalFactoryControllerBlockEntity)this.tile).getAllInputFluidTanks().get(var4),
               ((MekanicalFactoryControllerBlockEntity)this.tile)::getActiveFluidTanks,
               GaugeType.SMALL_MED.with(DataType.INPUT),
               this,
               MekanicalFactoryGuiLayout.inputFluidGaugeX(var1, var2, var3),
               24
            )
         );
         GuiFluidGauge var6 = (GuiFluidGauge)this.addRenderableWidget(
            new GuiFluidGauge(
               () -> ((MekanicalFactoryControllerBlockEntity)this.tile).getAllOutputFluidTanks().get(var4),
               ((MekanicalFactoryControllerBlockEntity)this.tile)::getActiveFluidTanks,
               GaugeType.SMALL_MED.with(DataType.OUTPUT),
               this,
               MekanicalFactoryGuiLayout.outputFluidGaugeX(var1, var2, var3),
               24
            )
         );
         this.inputGauges.add(var5);
         this.outputGauges.add(var6);
      }

      this.addRenderableWidget(
         new GuiProgress(
            ((MekanicalFactoryControllerBlockEntity)this.tile)::getScaledProgress,
            ProgressType.SMALL_RIGHT,
            this,
            MekanicalFactoryGuiLayout.progressX(var1, var2),
            43
         )
      );
      this.addRenderableWidget(
         new GuiEnergyTab(
            this,
            () -> List.of(
                  MekanismLang.USING
                     .translate(
                        new Object[]{
                           EnergyDisplay.of(
                              ((MekanicalFactoryControllerBlockEntity)this.tile).getActive()
                                 ? ((MekanicalFactoryControllerBlockEntity)this.tile).getEnergyPerTick()
                                 : 0L
                           )
                        }
                     ),
                  MekanismLang.NEEDED
                     .translate(new Object[]{EnergyDisplay.of(((MekanicalFactoryControllerBlockEntity)this.tile).getEnergyContainer().getNeeded())})
               )
         )
      );
   }

   protected DataType findDataType(InventoryContainerSlot var1) {
      IInventorySlot var2 = var1.getInventorySlot();
      if (((MekanicalFactoryControllerBlockEntity)this.tile).getInputSlots().contains(var2)) {
         return DataType.INPUT;
      } else if (((MekanicalFactoryControllerBlockEntity)this.tile).getCatalystSlots().contains(var2)) {
         return DataType.EXTRA;
      } else {
         return ((MekanicalFactoryControllerBlockEntity)this.tile).getOutputSlots().contains(var2) ? DataType.OUTPUT : super.findDataType(var1);
      }
   }

   protected void drawForegroundText(@NotNull GuiGraphics var1, int var2, int var3) {
      this.renderTitleText(var1);
      this.renderInventoryText(var1);
      super.drawForegroundText(var1, var2, var3);
   }
}
