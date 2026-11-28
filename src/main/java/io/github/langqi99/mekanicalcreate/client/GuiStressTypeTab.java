package io.github.langqi99.mekanicalcreate.client;

import io.github.langqi99.mekanicalcreate.MekanicalCreate;
import mekanism.client.gui.IGuiWrapper;
import mekanism.client.gui.element.GuiInsetElement;
import mekanism.client.render.MekanismRenderer;
import mekanism.client.gui.tooltip.TooltipUtils;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** 原生侧配置窗口里的"应力"子页签：排在输入输出类型页签下方，样式与 GuiConfigTypeTab 一致。 */
public class GuiStressTypeTab extends GuiInsetElement<Void> {
    private static final ResourceLocation ICON = ResourceLocation.fromNamespaceAndPath(
            MekanicalCreate.MOD_ID, "textures/gui/stress_tab_icon.png");

    private final Object window;

    public GuiStressTypeTab(IGuiWrapper gui, Object window, int x, int y, boolean left) {
        super(ICON, gui, null, x, y, 26, 18, left);
        this.window = window;
    }

    @Override
    protected void colorTab(GuiGraphics graphics) {
        MekanismRenderer.color(graphics, 0xFFFFFFFF); // 黑白图标不染色
    }

    @Override
    public void updateTooltip(int mouseX, int mouseY) {
        setTooltip(TooltipUtils.create(Component.translatable("gui.aenx_mekanical_create.stress_config.title")));
    }

    @Override
    public void onClick(double mouseX, double mouseY, int button) {
        ((StressPageAware) window).aenx$setStressPage(true);
    }
}
