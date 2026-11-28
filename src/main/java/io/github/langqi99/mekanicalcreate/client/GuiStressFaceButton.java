package io.github.langqi99.mekanicalcreate.client;

import io.github.langqi99.mekanicalcreate.content.BlockMekanicalMachine;
import io.github.langqi99.mekanicalcreate.content.SimulationChamberBlockEntity;
import io.github.langqi99.mekanicalcreate.content.StressSocket;
import io.github.langqi99.mekanicalcreate.network.SetStressSocketPayload;
import java.util.List;
import mekanism.api.RelativeSide;
import mekanism.api.text.EnumColor;
import mekanism.client.gui.IGuiWrapper;
import mekanism.client.gui.element.button.BasicColorButton;
import mekanism.client.gui.tooltip.TooltipUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * 应力子页面的面按钮：继承原生 {@link BasicColorButton}（格子外观与交互习惯完全一致），
 * 叠加原生 SideDataButton 的相邻方块显示；左键选择应力输入面，Shift+左键/右键设为无。
 * <p>正面格以锁定态参与网格排布（保证六格齐全），点击被吞掉但不发送任何配置更新。</p>
 */
public class GuiStressFaceButton extends BasicColorButton {
    private final SimulationChamberBlockEntity machine;
    private final RelativeSide side;
    private final boolean locked;
    private final Component label;
    private ItemStack otherBlockItem = ItemStack.EMPTY;

    public GuiStressFaceButton(IGuiWrapper gui, int x, int y, SimulationChamberBlockEntity machine,
                               RelativeSide side, boolean locked) {
        super(gui, x, y, 22,
                () -> colorFor(machine, side, locked),
                (element, mouseX, mouseY) -> {
                    // 锁定格：吞掉点击（保持原生点击音），但不产生任何配置变更。
                    if (locked) {
                        return true;
                    }
                    StressSocket target = Screen.hasShiftDown() ? StressSocket.NONE : socketFor(machine.getDirection(), side);
                    if (machine.getBlockState().getValue(BlockMekanicalMachine.SOCKET) != target) {
                        PacketDistributor.sendToServer(new SetStressSocketPayload(machine.getBlockPos(), target));
                    }
                    return true;
                },
                (element, mouseX, mouseY) -> {
                    if (locked) {
                        return true;
                    }
                    if (machine.getBlockState().getValue(BlockMekanicalMachine.SOCKET) != StressSocket.NONE) {
                        PacketDistributor.sendToServer(new SetStressSocketPayload(machine.getBlockPos(), StressSocket.NONE));
                    }
                    return true;
                });
        this.machine = machine;
        this.side = side;
        this.locked = locked;
        this.label = Component.translatable(
                "gui.aenx_mekanical_create.stress_config.face." + side.name().toLowerCase(java.util.Locale.ROOT));
        // 原生 SideDataButton 同款：显示该面紧邻方块的物品形态（getCloneItemStack 带上下文，优于 asItem）。
        Level level = machine.getLevel();
        if (level != null) {
            Direction globalSide = side.getDirection(machine.getDirection());
            BlockPos otherPos = machine.getBlockPos().relative(globalSide);
            BlockState otherState = level.getBlockState(otherPos);
            if (!otherState.isAir()) {
                otherBlockItem = otherState.getCloneItemStack(
                        new BlockHitResult(otherPos.getCenter(), globalSide.getOpposite(), otherPos, false),
                        level, otherPos, Minecraft.getInstance().player);
            }
        }
    }

    /** 未选 = GRAY（同原生 {@code DataType.NONE}）、选中 = YELLOW、正面锁定 = DARK_GRAY。 */
    private static EnumColor colorFor(SimulationChamberBlockEntity machine, RelativeSide side, boolean locked) {
        if (locked) {
            return EnumColor.DARK_GRAY;
        }
        return machine.getBlockState().getValue(BlockMekanicalMachine.SOCKET) == socketFor(machine.getDirection(), side)
                ? EnumColor.YELLOW
                : EnumColor.GRAY;
    }

    @Override
    public void drawBackground(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        super.drawBackground(graphics, mouseX, mouseY, partialTicks);
        // 原生 SideDataButton 同款：GuiUtils.renderItem + getRelativeX 基准（避免坐标基准偏移）。
        if (!otherBlockItem.isEmpty()) {
            mekanism.client.gui.GuiUtils.renderItem(graphics, otherBlockItem,
                    getRelativeX() + 3, getRelativeY() + 3, 1.0F, font(), null, true);
        }
    }

    @Override
    public void updateTooltip(int mouseX, int mouseY) {
        // 原生 SideDataButton 同款三行结构：面名 / 选中状态 / 相邻方块名（无相邻方块时省略）。
        List<Component> info = new java.util.ArrayList<>(3);
        info.add(label);
        if (locked) {
            info.add(Component.translatable("gui.aenx_mekanical_create.stress_config.face.locked"));
        } else if (machine.getBlockState().getValue(BlockMekanicalMachine.SOCKET) == socketFor(machine.getDirection(), side)) {
            info.add(EnumColor.YELLOW.getColoredName());
        } else {
            info.add(EnumColor.GRAY.getColoredName());
        }
        if (!otherBlockItem.isEmpty()) {
            info.add(otherBlockItem.getHoverName());
        }
        setTooltip(TooltipUtils.create(info));
    }

    /** 相对侧 → 绝对方向 → 应力输入面枚举。 */
    @Nullable
    private static StressSocket socketFor(Direction front, RelativeSide side) {
        Direction abs = side.getDirection(front);
        if (abs == Direction.UP) {
            return StressSocket.TOP;
        }
        if (abs == Direction.DOWN) {
            return StressSocket.BOTTOM;
        }
        if (abs == front.getOpposite()) {
            return StressSocket.BACK;
        }
        if (abs == front.getClockWise()) {
            return StressSocket.RIGHT;
        }
        if (abs == front.getCounterClockWise()) {
            return StressSocket.LEFT;
        }
        return StressSocket.NONE;
    }
}
