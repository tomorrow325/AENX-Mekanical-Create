package io.github.langqi99.mekanicalcreate.mixin;

import io.github.langqi99.mekanicalcreate.client.GuiStressTypeTab;
import io.github.langqi99.mekanicalcreate.client.StressPageAware;
import io.github.langqi99.mekanicalcreate.content.BlockMekanicalMachine;
import io.github.langqi99.mekanicalcreate.content.SimulationChamberBlockEntity;
import io.github.langqi99.mekanicalcreate.content.StressSocket;
import io.github.langqi99.mekanicalcreate.network.SetStressSocketPayload;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import mekanism.api.RelativeSide;
import mekanism.api.text.EnumColor;
import mekanism.client.gui.IGuiWrapper;
import mekanism.client.gui.element.GuiElement;
import mekanism.client.gui.element.GuiInnerScreen;
import mekanism.client.gui.element.button.BasicColorButton;
import mekanism.client.gui.element.button.MekanismButton;
import mekanism.client.gui.element.button.SideDataButton;
import mekanism.client.gui.element.button.TooltipToggleButton;
import mekanism.client.gui.element.tab.GuiConfigTypeTab;
import mekanism.client.gui.element.window.GuiSideConfiguration;
import mekanism.common.inventory.container.SelectedWindowData;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.base.TileEntityMekanism;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 在 Mekanism 原生侧配置窗口（输入/输出配置）中为 4 级通用动力工厂追加"应力"子页面：
 * <ul>
 *   <li>子页签位于原生类型页签正下方（与原生 updateTabs 同一套布点公式，保证不与其他页签重叠）；</li>
 *   <li>应力面按钮复用原生 {@link BasicColorButton}，坐标与原生立方体面阵一致；</li>
 *   <li>点击子页签进入应力页（隐藏原生的面配置网格），点击任一原生类型页签切回。</li>
 * </ul>
 */
@Mixin(value = GuiSideConfiguration.class, remap = false)
public abstract class GuiSideConfigurationMixin implements StressPageAware {
    @Shadow(remap = false)
    private List<GuiConfigTypeTab> configTabs;

    @Shadow(remap = false)
    private Map<RelativeSide, SideDataButton> sideConfigButtons;

    @Shadow(remap = false)
    private MekanismButton ejectButton;

    @Unique
    private boolean aenx$stressPage;
    @Unique
    private GuiStressTypeTab aenx$stressTab;

    @Unique
    private final List<BasicColorButton> aenx$pageButtons = new ArrayList<>();

    @Inject(method = "<init>", at = @At("TAIL"), remap = false)
    public void aenx$init(IGuiWrapper gui, int x, int y, TileEntityMekanism tile, SelectedWindowData data, CallbackInfo ci) {
        if (!(tile instanceof SimulationChamberBlockEntity machine)) {
            return;
        }
        GuiElementInvoker invoker = (GuiElementInvoker) this;
        // 应力子页签：与原生 updateTabs 相同的布点公式（i<4 左列 -26，否则右列 +宽度），占据下一个空槽。
        int index = configTabs.size();
        aenx$stressTab = new GuiStressTypeTab(gui, this,
                x + (index < 4 ? -26 : 156), y + 2 + 28 * (index % 4), index < 4);
        invoker.aenx$addChild(aenx$stressTab);
        // 应力面按钮：复用原生 BasicColorButton，坐标与原生立方体面阵完全一致。
        aenx$addFaceButton(invoker, gui, machine, x + 67, y + 46, RelativeSide.TOP);
        aenx$addFaceButton(invoker, gui, machine, x + 67, y + 92, RelativeSide.BOTTOM);
        aenx$addFaceButton(invoker, gui, machine, x + 67, y + 69, RelativeSide.FRONT);
        aenx$addFaceButton(invoker, gui, machine, x + 44, y + 92, RelativeSide.BACK);
        aenx$addFaceButton(invoker, gui, machine, x + 44, y + 69, RelativeSide.LEFT);
        aenx$addFaceButton(invoker, gui, machine, x + 90, y + 69, RelativeSide.RIGHT);
    }

    @Unique
    private void aenx$addFaceButton(GuiElementInvoker invoker, IGuiWrapper gui, SimulationChamberBlockEntity machine,
                                    int bx, int by, RelativeSide side) {
        boolean locked = side == RelativeSide.FRONT;
        BasicColorButton button = new BasicColorButton(gui, bx, by, 22,
                () -> {
                    if (locked) {
                        return EnumColor.BLACK;
                    }
                    return machine.getBlockState().getValue(BlockMekanicalMachine.SOCKET) == aenx$socketFor(machine.getDirection(), side)
                            ? EnumColor.YELLOW
                            : EnumColor.DARK_GRAY;
                },
                (element, mouseX, mouseY) -> {
                    if (locked) {
                        return false;
                    }
                    StressSocket target = aenx$socketFor(machine.getDirection(), side);
                    if (machine.getBlockState().getValue(BlockMekanicalMachine.SOCKET) != target) {
                        PacketDistributor.sendToServer(new SetStressSocketPayload(machine.getBlockPos(), target));
                    }
                    return true;
                },
                (element, mouseX, mouseY) -> {
                    if (locked) {
                        return false;
                    }
                    if (machine.getBlockState().getValue(BlockMekanicalMachine.SOCKET) != StressSocket.NONE) {
                        PacketDistributor.sendToServer(new SetStressSocketPayload(machine.getBlockPos(), StressSocket.NONE));
                    }
                    return true;
                });
        button.visible = false;
        aenx$pageButtons.add(button);
        invoker.aenx$addChild(button);
    }

    @Unique
    private static StressSocket aenx$socketFor(Direction front, RelativeSide side) {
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

    @Override
    public void aenx$setStressPage(boolean on) {
        aenx$stressPage = on;
        for (SideDataButton button : sideConfigButtons.values()) {
            button.visible = !on;
        }
        ejectButton.visible = !on;
        for (var child : ((GuiElement) (Object) this).children()) {
            if (child instanceof GuiInnerScreen || child instanceof TooltipToggleButton) {
                ((GuiElement) child).visible = !on;
            }
        }
        for (BasicColorButton button : aenx$pageButtons) {
            button.visible = on;
        }
    }

    @Override
    public boolean aenx$isStressPage() {
        return aenx$stressPage;
    }

    @Inject(method = "setCurrentType", at = @At("TAIL"), remap = false)
    public void aenx$onSetCurrentType(TransmissionType type, CallbackInfo ci) {
        if (aenx$stressPage) {
            aenx$setStressPage(false);
        }
    }

    @Inject(method = "renderForeground", at = @At("TAIL"), remap = false)
    public void aenx$renderStressPage(GuiGraphics graphics, int mouseX, int mouseY, CallbackInfo ci) {
        if (!aenx$stressPage) {
            return;
        }
        GuiElement self = (GuiElement) (Object) this;
        // 覆盖原生标题（原生 renderForeground 已画出 "Configuration Type: X"），先铺底色再画我们的标题。
        graphics.fill(self.getRelativeX() + 3, self.getRelativeY() + 3,
                self.getRelativeX() + 153, self.getRelativeY() + 17, 0xFFC6C6C6);
        self.drawTitleText(graphics, Component.translatable("gui.aenx_mekanical_create.stress_config.title"), 5);
        // 副标题与原生 "Slots" 同款：drawScrollingString 在窗口宽度内滚动，不会溢出边框。
        // 原生 renderForeground 已画出 "Slots"，先铺底色盖住再画我们的副标题。
        graphics.fill(self.getRelativeX() + 3, self.getRelativeY() + 115,
                self.getRelativeX() + 153, self.getRelativeY() + 131, 0xFFC6C6C6);
        self.drawScrollingString(graphics, Component.translatable("gui.aenx_mekanical_create.stress_config.select"),
                0, 120, mekanism.client.render.IFancyFontRenderer.TextAlignment.CENTER, self.subheadingTextColor(), 4, false);
    }
}
