package io.github.langqi99.mekanicalcreate.client;

import io.github.langqi99.mekanicalcreate.content.SimulationChamberBlockEntity;
import mekanism.client.gui.IGuiWrapper;
import mekanism.client.gui.element.GuiElement;
import mekanism.client.gui.tooltip.TooltipUtils;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

/**
 * 应力不足警告叠加层：覆盖进度条区域，按原生 {@code GuiInsetElement.draw} 完全相同的混合方式
 * 叠加 {@link GuiElement#WARNING_TEXTURE}（SRC=DST_COLOR / DST=ZERO），视觉与 Mekanism 的
 * "没有电力"警告一致。悬停时给出成因文案。
 */
public final class StressWarningElement extends GuiElement {
    /** warning.png 的源图边长（Mekanism 的 WARNING_TEXTURE 是 256x256 整块图）。 */
    private static final int TEX_SIZE = 256;

    private final SimulationChamberBlockEntity machine;

    public StressWarningElement(IGuiWrapper gui, SimulationChamberBlockEntity machine,
                                int x, int y, int width, int height) {
        super(gui, x, y, width, height);
        this.machine = machine;
    }

    @Override
    public void drawBackground(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        if (machine == null || !machine.isStressStarved()) {
            return;
        }
        // 与原生 GuiInsetElement.draw 相同的暗化混合：源=DstColor、目标=Zero。
        // warning.png 是 256x256 的斜纹图案；UV 必须传源图尺寸（与原生 sipush 256,256 一致），
        // 若传元素尺寸只会裁到左上角一小块，条纹节奏错乱。
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.blendFunc(
                com.mojang.blaze3d.platform.GlStateManager.SourceFactor.DST_COLOR,
                com.mojang.blaze3d.platform.GlStateManager.DestFactor.ZERO);
        graphics.blit(WARNING_TEXTURE, getRelativeX(), getRelativeY(),
                0, 0, width, height, TEX_SIZE, TEX_SIZE);
        com.mojang.blaze3d.systems.RenderSystem.disableBlend();
    }

    @Override
    public void updateTooltip(int mouseX, int mouseY) {
        if (machine == null || !machine.isStressStarved()) {
            return;
        }
        // 走 Mekanism 原生 tooltip 管线（WidgetTooltipHolder），与面格/页签一致；
        // 自绘 renderTooltip 会绕过该管线并导致中文字形取错。
        setTooltip(TooltipUtils.create(
                Component.translatable(machine.stressStarveCause().translationKey())));
    }
}
