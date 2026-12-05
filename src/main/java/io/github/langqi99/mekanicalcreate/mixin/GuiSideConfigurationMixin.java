package io.github.langqi99.mekanicalcreate.mixin;

import io.github.langqi99.mekanicalcreate.client.GuiStressFaceButton;
import io.github.langqi99.mekanicalcreate.client.GuiStressTypeTab;
import io.github.langqi99.mekanicalcreate.client.StressPageAware;
import io.github.langqi99.mekanicalcreate.content.BlockMekanicalMachine;
import io.github.langqi99.mekanicalcreate.content.SimulationChamberBlockEntity;
import io.github.langqi99.mekanicalcreate.content.StressSocket;
import io.github.langqi99.mekanicalcreate.network.SetStressParallelPayload;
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

    @Shadow(remap = false)
    private TransmissionType currentType;

    @Shadow(remap = false)
    public abstract void updateTabs();

    @Unique
    private boolean aenx$stressPage;

    @Unique
    private GuiStressTypeTab aenx$stressTab;

    @Unique
    private TooltipToggleButton aenx$vanillaClear;

    @Unique
    private TooltipToggleButton aenx$clearButton;

    /** 应力页顶部的并联开关按钮（替代原生自动弹出按钮位）。 */
    @Unique
    private TooltipToggleButton aenx$parallelButton;

    @Unique
    private GuiInnerScreen aenx$stressScreen;

    @Unique
    private final List<GuiStressFaceButton> aenx$pageButtons = new ArrayList<>();

    @Inject(method = "<init>", at = @At("TAIL"), remap = false)
    public void aenx$init(IGuiWrapper gui, int x, int y, TileEntityMekanism tile, SelectedWindowData data, CallbackInfo ci) {
        if (!(tile instanceof SimulationChamberBlockEntity machine)) {
            return;
        }
        GuiElementInvoker invoker = (GuiElementInvoker) this;
        // 应力子页签：与原生 updateTabs 同构的布点公式，紧凑接排在最后一个类型页签之后。
        int index = configTabs.size();
        aenx$stressTab = new GuiStressTypeTab(gui, this,
                x + (index < 4 ? -26 : 156), y + 2 + 28 * (index % 4), index < 4);
        invoker.aenx$addChild(aenx$stressTab);
        // 应力面按钮：复用原生 BasicColorButton，坐标与原生立方体面阵完全一致（六格齐全）。
        // 正面为操作面，以锁定格占位：可点但拒绝，保证网格无缺口。
        aenx$addFaceButton(invoker, gui, machine, x + 67, y + 46, RelativeSide.TOP, false);
        aenx$addFaceButton(invoker, gui, machine, x + 67, y + 92, RelativeSide.BOTTOM, false);
        aenx$addFaceButton(invoker, gui, machine, x + 67, y + 69, RelativeSide.FRONT, true);
        aenx$addFaceButton(invoker, gui, machine, x + 44, y + 92, RelativeSide.BACK, false);
        aenx$addFaceButton(invoker, gui, machine, x + 44, y + 69, RelativeSide.LEFT, false);
        aenx$addFaceButton(invoker, gui, machine, x + 90, y + 69, RelativeSide.RIGHT, false);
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
        // 并联开关：占用原生自动弹出按钮的同一坐标与贴图槽位，点击切换本机并联状态。
        aenx$parallelButton = new TooltipToggleButton(gui, x + 136, y + 6, 14,
                MekanismUtils.getResource(MekanismUtils.ResourceType.GUI_BUTTON, "auto_eject.png"),
                machine::isStressParallel,
                (element, mouseX, mouseY) -> {
                    aenx$toggleParallel(machine);
                    return true;
                },
                (element, mouseX, mouseY) -> {
                    aenx$toggleParallel(machine);
                    return true;
                },
                TooltipUtils.create(Component.translatable(
                        "gui.aenx_mekanical_create.stress_config.parallel.tooltip.on")),
                TooltipUtils.create(Component.translatable(
                        "gui.aenx_mekanical_create.stress_config.parallel.tooltip.off")));
        aenx$parallelButton.visible = false;
        invoker.aenx$addChild(aenx$parallelButton);
        // 顶部状态条：应力页不适用自动弹出，用同坐标同纹理的实例显示并联状态，逐像素一致。
        aenx$stressScreen = new GuiInnerScreen(gui, x + 38, y + 25, 80, 12,
                () -> java.util.List.of(Component.translatable(machine.isStressParallel()
                        ? "gui.aenx_mekanical_create.stress_config.parallel.status.on"
                        : "gui.aenx_mekanical_create.stress_config.parallel.status.off",
                        Math.max(1, machine.clientGroupSize()))))
                .tooltip(() -> java.util.List.of(Component.translatable(machine.isStressParallel()
                        ? "gui.aenx_mekanical_create.stress_config.parallel.status.tooltip.on"
                        : "gui.aenx_mekanical_create.stress_config.parallel.status.tooltip.off")));
        aenx$stressScreen.visible = false;
        invoker.aenx$addChild(aenx$stressScreen);
    }

    @Unique
    private void aenx$toggleParallel(SimulationChamberBlockEntity machine) {
        PacketDistributor.sendToServer(new SetStressParallelPayload(
                machine.getBlockPos(), !machine.isStressParallel()));
    }

    @Unique
    private void aenx$addFaceButton(GuiElementInvoker invoker, IGuiWrapper gui, SimulationChamberBlockEntity machine,
                                    int bx, int by, RelativeSide side, boolean locked) {
        GuiStressFaceButton button = new GuiStressFaceButton(gui, bx, by, machine, side, locked);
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
        for (SideDataButton button : sideConfigButtons.values()) {
            button.visible = !on;
        }
        if (aenx$vanillaClear != null) {
            aenx$vanillaClear.visible = !on;
        }
        // 原生状态条留在非应力页显示；应力页由固定"无法弹出"的同类实例接管。
        for (var child : ((GuiElement) (Object) this).children()) {
            if (child instanceof GuiInnerScreen screen && screen != aenx$stressScreen) {
                screen.visible = !on;
            }
        }
        if (aenx$stressScreen != null) {
            aenx$stressScreen.visible = on;
        }
        // 自动弹出按钮：应力页隐藏，由同坐标的并联开关按钮接管。
        ejectButton.visible = !on;
        ejectButton.active = true;
        if (!on) {
            updateTabs(); // 原生重算：恢复 active = config.canEject()
        }
        if (aenx$parallelButton != null) {
            aenx$parallelButton.visible = on;
        }
        for (GuiStressFaceButton button : aenx$pageButtons) {
            button.visible = on;
        }
        if (aenx$clearButton != null) {
            aenx$clearButton.visible = on;
        }
        aenx$refreshTabs();
    }

    /**
     * 页签可见性的唯一出口：应力页把"当前页"从类型页签接管，因此此时没有哪个类型是当前页——
     * 类型页签全显、应力页签自身隐藏；离开应力页后按原生规则 {@code currentType != type} 还原。
     */
    @Unique
    private void aenx$refreshTabs() {
        for (GuiConfigTypeTab tab : configTabs) {
            tab.visible = aenx$stressPage || currentType != tab.getTransmissionType();
        }
        if (aenx$stressTab != null) {
            aenx$stressTab.visible = !aenx$stressPage;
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

    // 应力页激活时把副标题（原生无参 translate() 的 SLOTS）换成"传动"。
    // 目标描述符为无参重载，与上方标题注入的有参重载互不影响。
    @ModifyExpressionValue(method = "renderForeground", at = @At(value = "INVOKE", target = "Lmekanism/common/MekanismLang;translate()Lnet/minecraft/network/chat/MutableComponent;"), remap = false)
    public net.minecraft.network.chat.MutableComponent aenx$modifySubtitle(net.minecraft.network.chat.MutableComponent original) {
        return aenx$stressPage ? Component.translatable("gui.aenx_mekanical_create.stress_config.subtitle") : original;
    }
}
