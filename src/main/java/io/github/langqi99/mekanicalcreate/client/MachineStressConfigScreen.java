package io.github.langqi99.mekanicalcreate.client;

import io.github.langqi99.mekanicalcreate.content.BlockMekanicalMachine;
import io.github.langqi99.mekanicalcreate.content.SimulationChamberBlockEntity;
import io.github.langqi99.mekanicalcreate.content.StressSocket;
import io.github.langqi99.mekanicalcreate.network.SetStressSocketPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.NotNull;

/**
 * 传动配置界面：仿 Mekanism 侧配置的六面网格，从正面以外的五个面单选应力输入面
 * （或设为无），同时展示应力需求、网络容量与转速。正面为操作面，永久锁定。
 * 直接读取方块实体的同步数据，点击通过 payload 发往服务端。
 */
public final class MachineStressConfigScreen extends Screen {
    private static final int CELL = 28;
    private static final int CELL_H = 24;
    private static final int PANEL_W = 216;
    private static final int PANEL_H = 150;

    /** 网格展示顺序：后 / 左 / 正面 / 右 / 上 / 下。 */
    private static final StressSocket[] GRID = {StressSocket.BACK, StressSocket.LEFT, null, StressSocket.RIGHT, StressSocket.TOP, StressSocket.BOTTOM};

    private final SimulationChamberBlockEntity machine;
    private int left;
    private int top;

    public MachineStressConfigScreen(SimulationChamberBlockEntity machine) {
        super(Component.translatable("gui.aenx_mekanical_create.stress_config.title"));
        this.machine = machine;
    }

    @Override
    protected void init() {
        left = (width - PANEL_W) / 2;
        top = (height - PANEL_H) / 2;
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.fill(left, top, left + PANEL_W, top + PANEL_H, 0xF0101010);
        graphics.renderOutline(left, top, PANEL_W, PANEL_H, 0xFF4A4A4A);
        graphics.drawString(font, title, left + 10, top + 8, 0xFFFFFF, false);

        StressSocket current = machine.getBlockState().getValue(BlockMekanicalMachine.SOCKET);
        graphics.drawString(font, Component.translatable("gui.aenx_mekanical_create.stress_config.current",
                faceLabel(current)), left + 10, top + 24, 0xC8C8C8, false);

        int gridX = left + 10;
        int gridY = top + 40;
        for (int i = 0; i < GRID.length; i++) {
            int cx = gridX + i * (CELL + 3);
            StressSocket socket = GRID[i];
            boolean locked = socket == null;
            boolean selected = !locked && socket == current;
            int border = locked ? 0xFF555555 : selected ? 0xFFE0B32E : 0xFF8A8A8A;
            int bg = locked ? 0xFF222222 : selected ? 0xFF3A3320 : 0xFF2B2B2B;
            graphics.fill(cx, gridY, cx + CELL, gridY + CELL_H, bg);
            graphics.renderOutline(cx, gridY, CELL, CELL_H, border);
            Component label = locked
                    ? Component.translatable("gui.aenx_mekanical_create.stress_config.face.front")
                    : Component.translatable("gui.aenx_mekanical_create.stress_config.face." + socket.getSerializedName());
            graphics.drawCenteredString(font, label, cx + CELL / 2, gridY + 4, locked ? 0xFF888888 : 0xFFFFFF);
            if (locked) {
                graphics.drawCenteredString(font, "🔒", cx + CELL / 2, gridY + 13, 0xFF888888);
            }
            if (!locked && selected) {
                graphics.drawCenteredString(font, "✓", cx + CELL / 2, gridY + 13, 0xFFE0B32E);
            }
        }

        int noneY = gridY + CELL_H + 8;
        boolean noneSelected = current == StressSocket.NONE;
        graphics.fill(gridX, noneY, gridX + CELL, noneY + CELL_H, noneSelected ? 0xFF3A3320 : 0xFF2B2B2B);
        graphics.renderOutline(gridX, noneY, CELL, CELL_H, noneSelected ? 0xFFE0B32E : 0xFF8A8A8A);
        graphics.drawCenteredString(font, Component.translatable("gui.aenx_mekanical_create.stress_config.face.none"),
                gridX + CELL / 2, noneY + 8, 0xFFFFFF);
        if (noneSelected) {
            graphics.drawCenteredString(font, "✓", gridX + CELL / 2, noneY + 2, 0xFFE0B32E);
        }

        int readY = noneY + CELL_H + 10;
        var shaft = machine.shaft();
        graphics.drawString(font, Component.translatable("gui.aenx_mekanical_create.stress_config.demand",
                shaft.demand()), left + 10, readY, 0xC8C8C8, false);
        graphics.drawString(font, Component.translatable("gui.aenx_mekanical_create.stress_config.capacity",
                shaft.supplySu()), left + 10, readY + 11, 0xC8C8C8, false);
        graphics.drawString(font, Component.translatable("gui.aenx_mekanical_create.stress_config.rpm",
                Math.abs(shaft.getSpeed())), left + 10, readY + 22, 0xC8C8C8, false);

        if (machine.isStressStarved()) {
            graphics.drawString(font, Component.translatable("gui.aenx_mekanical_create.stress_config.warning"),
                    left + 10, top + PANEL_H - 14, 0xFF5555, true);
            Component detail = machine.shaft().hasNetwork()
                    ? Component.translatable("gui.aenx_mekanical_create.stress_config.warning.no_rotation")
                    : Component.translatable("gui.aenx_mekanical_create.stress_config.warning.no_network");
            graphics.drawString(font, detail, left + 10, top + PANEL_H - 28, 0xFFAAAA, true);
        }

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            StressSocket hit = cellAt(mouseX, mouseY);
            if (hit != null) {
                PacketDistributor.sendToServer(new SetStressSocketPayload(machine.getBlockPos(), hit));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    /** 命中测试：返回点击的面；null 表示未点中任何可选格（正面锁定也归入不可点）。 */
    private StressSocket cellAt(double mouseX, double mouseY) {
        int gridX = left + 10;
        int gridY = top + 40;
        for (int i = 0; i < GRID.length; i++) {
            int cx = gridX + i * (CELL + 3);
            if (mouseX >= cx && mouseX < cx + CELL && mouseY >= gridY && mouseY < gridY + CELL_H
                    && GRID[i] != null) {
                return GRID[i];
            }
        }
        int noneY = gridY + CELL_H + 8;
        if (mouseX >= gridX && mouseX < gridX + CELL && mouseY >= noneY && mouseY < noneY + CELL_H) {
            return StressSocket.NONE;
        }
        return null;
    }

    private Component faceLabel(StressSocket socket) {
        if (socket == StressSocket.NONE) {
            return Component.translatable("gui.aenx_mekanical_create.stress_config.face.none");
        }
        return Component.translatable("gui.aenx_mekanical_create.stress_config.face." + socket.getSerializedName());
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
