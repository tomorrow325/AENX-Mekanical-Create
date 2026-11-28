package io.github.langqi99.aenx_mekanical_create.client;

import io.github.langqi99.aenx_mekanical_create.content.MekanicalStressInterfaceMenu;
import io.github.langqi99.aenx_mekanical_create.content.StressDemand;
import mekanism.client.gui.GuiMekanism;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Inventory;

public final class StressInterfaceScreen extends GuiMekanism<MekanicalStressInterfaceMenu> {
   public StressInterfaceScreen(MekanicalStressInterfaceMenu var1, Inventory var2, Component var3) {
      super(var1, var2, var3);
      this.imageWidth = 176;
      this.imageHeight = 96;
      this.inventoryLabelY = this.imageHeight - 10;
   }

   protected void addGuiElements() {
   }

   public void render(GuiGraphics var1, int var2, int var3, float var4) {
      super.render(var1, var2, var3, var4);
      long var5 = ((MekanicalStressInterfaceMenu)this.menu).demand();
      long var7 = ((MekanicalStressInterfaceMenu)this.menu).capacity();
      int var9 = (this.width - this.imageWidth) / 2 + 8;
      int var10 = (this.height - this.imageHeight) / 2;
      var1.drawString(
         this.font(), Component.translatable("gui.aenx_mekanical_create.stress_interface.values", new Object[]{var5, var7}), var9, var10 + 16, 4210752, false
      );
      MutableComponent var11;
      int var12;
      if (var5 > 0L && var7 < var5) {
         var11 = Component.translatable("gui.aenx_mekanical_create.stress_interface.starved");
         var12 = 11674146;
      } else if (var5 > 0L && var7 >= Math.round((double)var5 * 1.5)) {
         var11 = Component.translatable("gui.aenx_mekanical_create.stress_interface.overclocked");
         var12 = 3046706;
      } else {
         var11 = Component.translatable("gui.aenx_mekanical_create.stress_interface.normal");
         var12 = 4210752;
      }

      var1.drawString(this.font(), var11, var9, var10 + 34, var12, false);
      float var13 = ((MekanicalStressInterfaceMenu)this.menu).rpm();
      double var14 = StressDemand.speedFactor(var13) * 100.0;
      var1.drawString(
         this.font(),
         Component.translatable("gui.aenx_mekanical_create.stress_interface.rpm", new Object[]{String.format("%.0f", Math.abs(var13)), String.format("%.0f", var14)}),
         var9,
         var10 + 52,
         4210752,
         false
      );
   }

   public boolean isPauseScreen() {
      return false;
   }
}
