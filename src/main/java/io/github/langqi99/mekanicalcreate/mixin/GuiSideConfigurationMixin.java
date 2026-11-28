package io.github.langqi99.mekanicalcreate.mixin;

import io.github.langqi99.mekanicalcreate.client.GuiStressFaceButton;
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
import mekanism.client.gui.IGuiWrapper;
import mekanism.client.gui.element.GuiElement;
import mekanism.client.gui.element.GuiInnerScreen;
import mekanism.client.gui.element.button.MekanismButton;
import mekanism.client.gui.element.button.SideDataButton;
import mekanism.client.gui.element.button.TooltipToggleButton;
import mekanism.client.gui.element.tab.GuiConfigTypeTab;
import mekanism.client.gui.element.window.GuiSideConfiguration;
import mekanism.client.gui.tooltip.TooltipUtils;
import mekanism.common.inventory.container.SelectedWindowData;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.util.MekanismUtils;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 在 Mekanism 原生侧配置窗口（输入/输出配置）中为 4 级通用动力工厂追加"应力"子页面：
 * <ul>
 *   <li>子页签排在 Mekanism 侧配置 tab 的下方（同一布点公式，不与其他页签重叠）；</li>
 *   <li>应力面按钮复用原生 BasicColorButton，坐标与原生立方体面阵一致，叠加相邻方块图标；</li>
 *   <li>应力页提供原生样式的清空按钮（clear_sides）；</li>
 *   <li>点击子页签进入应力页（隐藏原生网格），点击任一原生类型页签切回；</li>
 *   <li>窗口标题在应力页显示为"传动"。</li>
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
    private TooltipToggleButton aenx$vanillaClear;

    @Unique
    private TooltipToggleButton aenx$clearButton;

    @Unique
    private final List<GuiStressFaceButton> aenx$pageButtons = new ArrayList<>();

    @Inject(method = "<init>", at = @At("TAIL"), remap = false)
    public void aenx$init(IGuiWrapper gui, int x, int y, TileEntityMekanism tile, SelectedWindowData data, CallbackInfo ci) {
        if (!(tile instanceof SimulationChamberBlockEntity machine)) {
            return;
        }
        GuiElementInvoker invoker = (GuiElementInvoker) this;
        // 应力子页签：排在原生类型页签与 Mekanism 侧配置 tab 的下方（同一布点公式，不重叠）。
        int index = configTabs.size();
        aenx$stressTab = new GuiStressTypeTab(gui, this,
                x + ((index + 1) < 4 ? -26 : 156), y + 2 + 28 * ((index + 1) % 4), (index + 1) < 4);
        invoker.aenx$addChild(aenx$stressTab);
        // 应力面按钮：复用原生 BasicColorButton，坐标与原生立方体面阵完全一致（正面为操作面，不渲染）。
        aenx$addFaceButton(invoker, gui, machine, x + 67, y + 46, RelativeSide.TOP);
        aenx$addFaceButton(invoker, gui, machine, x + 67, y + 92, RelativeSide.BOTTOM);
        aenx$addFaceButton(invoker, gui, machine, x + 44, y + 92, RelativeSide.BACK);
        aenx$addFaceButton(invoker, gui, machine, x + 44, y + 69, RelativeSide.LEFT);
        aenx$addFaceButton(invoker, gui, machine, x + 90, y + 69, RelativeSide.RIGHT);
        // 捕获 Mekanism 自己的清空按钮（应力页隐藏它，展示我们的应力清空按钮）。
        for (var child : ((GuiElement) (Object) this).children()) {
            if (child instanceof TooltipToggleButton toggle) {
                aenx$vanillaClear = toggle;
            }
        }
        // 清空按钮：复用原生 clear_sides 贴图，点击将应力输入面设为无。
        aenx$clearButton = new TooltipToggleButton(gui, x + 136, y + 95, 14,
                MekanismUtils.getResource(MekanismUtils.ResourceType.GUI_BUTTON, "clear_sides.png"),
                () -> machine.getBlockState().getValue(BlockMekanicalMachine.SOCKET) != StressSocket.NONE,
                (element, mouseX, mouseY) -> {
                    aenx$clearStress(machine);
                    return true;
                },
                (element, mouseX, mouseY) -> {
                    aenx$clearStress(machine);
                    return true;
                },
                TooltipUtils.create(Component.translatable("gui.aenx_mekanical_create.stress_config.clear")),
                TooltipUtils.create(Component.translatable("gui.aenx_mekanical_create.stress_config.clear_all")));
        aenx$clearButton.visible = false;
        invoker.aenx$addChild(aenx$clearButton);
    }

    @Unique
    private void aenx$addFaceButton(GuiElementInvoker invoker, IGuiWrapper gui, SimulationChamberBlockEntity machine,
                                    int bx, int by, RelativeSide side) {
        GuiStressFaceButton button = new GuiStressFaceButton(gui, bx, by, machine, side);
        button.visible = false;
        aenx$pageButtons.add(button);
        invoker.aenx$addChild(button);
    }

    @Unique
    private void aenx$clearStress(SimulationChamberBlockEntity machine) {
        if (machine.getBlockState().getValue(BlockMekanicalMachine.SOCKET) != StressSocket.NONE) {
            PacketDistributor.sendToServer(new SetStressSocketPayload(machine.getBlockPos(), StressSocket.NONE));
        }
    }

    @Override
    public void aenx$setStressPage(boolean on) {
        aenx$stressPage = on;
        if (aenx$stressTab != null) {
            aenx$stressTab.visible = !on; // 原版行为：当前页的页签消失
        }
        for (SideDataButton button : sideConfigButtons.values()) {
            button.visible = !on;
        }
        ejectButton.visible = !on;
        if (aenx$vanillaClear != null) {
            aenx$vanillaClear.visible = !on;
        }
        for (var child : ((GuiElement) (Object) this).children()) {
            if (child instanceof GuiInnerScreen screen) {
                screen.visible = !on;
            }
        }
        for (GuiStressFaceButton button : aenx$pageButtons) {
            button.visible = on;
        }
        if (aenx$clearButton != null) {
            aenx$clearButton.visible = on;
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

    // 应力页激活时把窗口标题换成"传动"（其余情况下维持原值）。
    @ModifyExpressionValue(method = "renderForeground", at = @At(value = "INVOKE", target = "Lmekanism/common/MekanismLang;translate([Ljava/lang/Object;)Lnet/minecraft/network/chat/MutableComponent;"), remap = false)
    public net.minecraft.network.chat.MutableComponent aenx$modifyTitle(net.minecraft.network.chat.MutableComponent original) {
        return aenx$stressPage ? Component.translatable("gui.aenx_mekanical_create.stress_config.title") : original;
    }
}
