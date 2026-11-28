package io.github.langqi99.mekanicalcreate.mixin;

import java.util.Map;
import mekanism.api.RelativeSide;
import mekanism.client.gui.element.button.MekanismButton;
import mekanism.client.gui.element.button.SideDataButton;
import mekanism.client.gui.element.window.GuiSideConfiguration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** 暴露 GuiSideConfiguration 的私有字段，供应力子页面切换可见性。 */
@Mixin(value = GuiSideConfiguration.class, remap = false)
public interface GuiSideConfigurationAccessor {
    @Accessor("sideConfigButtons")
    Map<RelativeSide, SideDataButton> aenx$getSideConfigButtons();

    @Accessor("ejectButton")
    MekanismButton aenx$getEjectButton();
}
