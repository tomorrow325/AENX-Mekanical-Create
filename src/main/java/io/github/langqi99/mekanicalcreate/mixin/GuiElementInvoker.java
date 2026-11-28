package io.github.langqi99.mekanicalcreate.mixin;

import mekanism.client.gui.element.GuiElement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** 暴露 GuiElement.addChild（protected，声明在 GuiElement 上）供窗口注入使用。 */
@Mixin(value = GuiElement.class, remap = false)
public interface GuiElementInvoker {
    @Invoker("addChild")
    <E extends GuiElement> E aenx$addChild(E element);
}
