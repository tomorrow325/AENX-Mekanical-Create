package io.github.langqi99.mekanicalcreate.client;

import io.github.langqi99.mekanicalcreate.content.BlockMekanicalMachine;
import io.github.langqi99.mekanicalcreate.content.SimulationChamberBlockEntity;
import io.github.langqi99.mekanicalcreate.content.StressSocket;
import io.github.langqi99.mekanicalcreate.network.SetStressSocketPayload;
import java.util.Locale;
import mekanism.api.RelativeSide;
import mekanism.api.text.EnumColor;
import mekanism.client.gui.IGuiWrapper;
import mekanism.client.gui.element.button.BasicColorButton;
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
 * 叠加原生 SideDataButton 的相邻方块显示；左键选择应力输入面，Shift+左键设为无，右键设为无。
 */
public class GuiStressFaceButton extends BasicColorButton {
    private final SimulationChamberBlockEntity machine;
    private final RelativeSide side;
    private final boolean locked;
    private final Component label;
    private ItemStack otherBlockItem = ItemStack.EMPTY;

    public GuiStressFaceButton(IGuiWrapper gui, int x, int y, SimulationChamberBlockEntity machine, RelativeSide side) {
        super(gui, x, y, 22,
                () -> {
                    if (side == RelativeSide.FRONT) {
                        return EnumColor.BLACK;
                    }
                    return machine.getBlockState().getValue(BlockMekanicalMachine.SOCKET) == socketFor(machine.getDirection(), side)
                            ? EnumColor.YELLOW
                            : EnumColor.DARK_GRAY;
                },
                (element, mouseX, mouseY) -> {
                    if (side == RelativeSide.FRONT) {
                        return false;
                    }
                    StressSocket target = Screen.hasShiftDown() ? StressSocket.NONE : socketFor(machine.getDirection(), side);
                    if (machine.getBlockState().getValue(BlockMekanicalMachine.SOCKET) != target) {
                        PacketDistributor.sendToServer(new SetStressSocketPayload(machine.getBlockPos(), target));
                    }
                    return true;
                },
                (element, mouseX, mouseY) -> {
                    if (side == RelativeSide.FRONT) {
                        return false;
                    }
                    if (machine.getBlockState().getValue(BlockMekanicalMachine.SOCKET) != StressSocket.NONE) {
                        PacketDistributor.sendToServer(new SetStressSocketPayload(machine.getBlockPos(), StressSocket.NONE));
                    }
                    return true;
                });
        this.machine = machine;
        this.side = side;
        this.locked = side == RelativeSide.FRONT;
        this.label = Component.translatable(
                "gui.aenx_mekanical_create.stress_config.face." + side.name().toLowerCase(Locale.ROOT));
        // 原生 SideDataButton 同款：显示该面紧邻方块的物品图标。
        Level level = machine.getLevel();
        if (level != null) {
            Direction globalSide = side.getDirection(machine.getDirection());
            BlockPos otherPos = machine.getBlockPos().relative(globalSide);
            BlockState otherState = level.getBlockState(otherPos);
            if (!otherState.isAir()) {
                otherBlockItem = new ItemStack(otherState.getBlock().asItem());
            }
        }
    }

    @Override
    public void drawBackground(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        super.drawBackground(graphics, mouseX, mouseY, partialTicks);
        // 原生 SideDataButton 同款：GuiUtils.renderItem + getRelativeX 基准（避免坐标基准偏移）。
        if (!otherBlockItem.isEmpty()) {
            mekanism.client.gui.GuiUtils.renderItem(graphics, otherBlockItem,
                    getRelativeX() + 3, getRelativeY() + 3, 1.0F, font(), null, true);
        }
        if (!locked && machine.getBlockState().getValue(BlockMekanicalMachine.SOCKET) == socketFor(machine.getDirection(), side)) {
            graphics.renderOutline(getRelativeX(), getRelativeY(), width, height, 0xFFE0B32E);
        }
    }

    @Override
    public void renderToolTip(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
        if (locked) {
            graphics.renderTooltip(font(), Component.translatable(
                    "gui.aenx_mekanical_create.stress_config.face.front.locked"), mouseX, mouseY);
        } else if (!otherBlockItem.isEmpty()) {
            graphics.renderTooltip(font(), label, mouseX, mouseY);
        }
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
