package io.github.langqi99.mekanicalcreate.client;

import io.github.langqi99.mekanicalcreate.content.SimulationChamberBlockEntity;
import java.util.ArrayList;
import java.util.List;
import mekanism.client.gui.GuiConfigurableTile;
import mekanism.client.gui.element.GuiElement;
import mekanism.client.gui.element.bar.GuiVerticalPowerBar;
import mekanism.client.gui.element.gauge.GaugeType;
import mekanism.client.gui.element.gauge.GuiFluidGauge;
import mekanism.client.gui.element.progress.GuiProgress;
import mekanism.client.gui.element.progress.ProgressType;
import mekanism.client.gui.element.tab.GuiEnergyTab;
import mekanism.common.MekanismLang;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import mekanism.common.inventory.warning.WarningTracker.WarningType;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.util.text.EnergyDisplay;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

public final class SimulationChamberScreen extends AbstractSimulationChamberScreen<SimulationChamberBlockEntity> {
    public SimulationChamberScreen(MekanismTileContainer<SimulationChamberBlockEntity> menu,
                                   Inventory inventory, Component title) {
        super(menu, inventory, title);
    }
}

abstract class AbstractSimulationChamberScreen<TILE extends SimulationChamberBlockEntity>
        extends GuiConfigurableTile<TILE, MekanismTileContainer<TILE>> {
    protected AbstractSimulationChamberScreen(MekanismTileContainer<TILE> menu,
                                              Inventory inventory, Component title) {
        super(menu, inventory, title);
        if (menu.getTileEntity().supportsFluids()) {
            imageWidth += 92;
            inventoryLabelX += 46;
        }
        imageHeight += 36;
        inventoryLabelY += 36;
        dynamicSlots = true;
    }

    @Override
    protected void addGuiElements() {
        super.addGuiElements();
        addRenderableWidget(new GuiVerticalPowerBar(this, tile.getEnergyContainer(), 11, 24))
                .warning(WarningType.NOT_ENOUGH_ENERGY, tile::isEnergyStarved);
        int progressX;
        if (tile.supportsFluids()) {
            for (int tank = 0; tank < 2; tank++) {
                int index = tank;
                addRenderableWidget(new GuiFluidGauge(
                        () -> tile.getInputFluidTanks().get(index),
                        () -> tile.getFluidTanks(null),
                        GaugeType.SMALL.with(DataType.INPUT), this, 128 + tank * 20, 24));
                addRenderableWidget(new GuiFluidGauge(
                        () -> tile.getOutputFluidTanks().get(index),
                        () -> tile.getFluidTanks(null),
                        GaugeType.SMALL.with(DataType.OUTPUT), this, 202 + tank * 20, 24));
            }
            progressX = 170;
        } else {
            progressX = 123;
        }
        ProgressType progressType = ProgressType.SMALL_RIGHT;
        addRenderableWidget(new GuiProgress(tile::getScaledProgress,
                progressType, this, progressX, 55));
        addRenderableWidget(new GuiElement(this, progressX, 43, 28, 9) {
            @Override
            public void drawBackground(@NotNull GuiGraphics graphics, int mouseX,
                                       int mouseY, float partialTicks) {
                int capacity = tile.getParallelProcessCount();
                if (capacity <= 1) {
                    return;
                }
                String text = tile.getActiveLaneCount() + "/" + capacity;
                graphics.drawString(font(), text,
                        getX() + (width - font().width(text)) / 2, getY(),
                        0x404040, false);
            }

            @Override
            public void renderToolTip(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
                int capacity = tile.getParallelProcessCount();
                if (capacity > 1) {
                    graphics.renderTooltip(font(), Component.translatable(
                            "gui.aenx_mekanical_create.parallel_lanes.tooltip",
                            tile.getActiveLaneCount(), tile.getRunningLaneCount(), capacity),
                            mouseX, mouseY);
                }
            }
        });
        addRenderableWidget(new GuiEnergyTab(this, () -> {
            SimulationChamberBlockEntity machine = tile;
            List<Component> info = new ArrayList<>(5);
            info.add(MekanismLang.USING.translate(EnergyDisplay.of(
                    machine.getActive() ? machine.getEnergyContainer().getEnergyPerTick() : 0)));
            info.add(MekanismLang.NEEDED.translate(EnergyDisplay.of(
                    machine.getEnergyContainer().getNeeded())));
            // 应力读数并入同一个 tooltip：需求 / 网络容量 / 转速；
            // 处于并联组内时再补一行"组内需求"，让非锚点成员也能看到整组账目。
            info.add(Component.translatable("gui.aenx_mekanical_create.stress_config.demand",
                    machine.clientStressDemandSu()));
            info.add(Component.translatable("gui.aenx_mekanical_create.stress_config.capacity",
                    machine.clientStressSupplySu()));
            info.add(Component.translatable("gui.aenx_mekanical_create.stress_config.rpm",
                    machine.clientStressRpm()));
            if (machine.isStressParallel()) {
                info.add(Component.translatable("gui.aenx_mekanical_create.stress_config.group_demand",
                        machine.clientGroupDemandSu()));
                if (!machine.clientGroupHasNetwork()) {
                    info.add(Component.translatable(
                            "gui.aenx_mekanical_create.stress_config.group_no_network"));
                }
            }
            return info;
        }));
        addRenderableWidget(new StressWarningElement(this, progressX, 55,
                progressType.getWidth(), progressType.getHeight(),
                tile::clientStressDemandSu,
                tile::clientStressSupplySu,
                tile::clientStressRpm,
                tile::stressStarveCause));
    }

    @Override
    protected void drawForegroundText(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
        renderTitleText(graphics);
        renderInventoryText(graphics);
        super.drawForegroundText(graphics, mouseX, mouseY);
    }
}
