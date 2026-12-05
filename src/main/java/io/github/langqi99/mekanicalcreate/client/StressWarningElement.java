package io.github.langqi99.mekanicalcreate.client;

import io.github.langqi99.mekanicalcreate.content.StressStarveCause;
import mekanism.client.gui.IGuiWrapper;
import mekanism.client.gui.element.GuiElement;
import mekanism.client.gui.tooltip.TooltipUtils;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

import java.util.function.Supplier;

/**
 * 应力不足警告叠加层：覆盖进度条区域，按原生 {@code GuiInsetElement.draw} 完全相同的混合方式
 * 叠加 {@link GuiElement#WARNING_TEXTURE}（SRC=DST_COLOR / DST=ZERO），视觉与 Mekanism 的
 * "没有电力"警告一致。悬停时给出成因文案。
 * <p>元素本身不持有机器类型：单方块与多方块界面各传一套 supplier，
 * 纹理、UV 与混合方式因此天然逐像素一致。</p>
 */
public final class StressWarningElement extends GuiElement {
    /** warning.png 的源图边长（Mekanism 的 WARNING_TEXTURE 是 256x256 整块图）。 */
    private static final int TEX_SIZE = 256;

    private final Supplier<Long> demand;
    private final Supplier<Long> capacity;
    private final Supplier<Integer> rpm;
    private final java.util.function.BooleanSupplier starved;
    private final Supplier<Component> causeText;

    public StressWarningElement(IGuiWrapper gui, int x, int y, int width, int height,
                                Supplier<Long> demand, Supplier<Long> capacity,
                                Supplier<Integer> rpm, Supplier<StressStarveCause> cause) {
        this(gui, x, y, width, height, demand, capacity, rpm,
                () -> cause.get() != StressStarveCause.NONE,
                () -> Component.translatable(cause.get().translationKey()));
    }

    public StressWarningElement(IGuiWrapper gui, int x, int y, int width, int height,
                                Supplier<Long> demand, Supplier<Long> capacity,
                                Supplier<Integer> rpm,
                                java.util.function.BooleanSupplier starved,
                                Supplier<Component> causeText) {
        super(gui, x, y, width, height);
        this.demand = demand;
        this.capacity = capacity;
        this.rpm = rpm;
        this.starved = starved;
        this.causeText = causeText;
    }

    private boolean isStarved() {
        return starved.getAsBoolean();
    }

    @Override
    public void drawBackground(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        if (!isStarved()) {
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
        if (!isStarved()) {
            return;
        }
        // 走 Mekanism 原生 tooltip 管线（WidgetTooltipHolder），与面格/页签一致；
        // 自绘 renderTooltip 会绕过该管线并导致中文字形取错。
        setTooltip(TooltipUtils.create(java.util.List.of(
                causeText.get(),
                Component.translatable("gui.aenx_mekanical_create.stress_config.demand", demand.get()),
                Component.translatable("gui.aenx_mekanical_create.stress_config.capacity", capacity.get()),
                Component.translatable("gui.aenx_mekanical_create.stress_config.rpm", rpm.get()))));
    }
}