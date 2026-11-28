package io.github.langqi99.mekanicalcreate.content;

import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.NotNull;

public enum MekanicalFactoryPortMode implements StringRepresentable {
   INPUT(ChatFormatting.RED),
   OUTPUT(ChatFormatting.AQUA),
   CATALYST(ChatFormatting.YELLOW),
   ENERGY(ChatFormatting.GREEN);

   private final ChatFormatting color;

   private MekanicalFactoryPortMode(ChatFormatting nullxx) {
      this.color = nullxx;
   }

   public MekanicalFactoryPortMode next() {
      MekanicalFactoryPortMode[] var1 = values();
      return var1[(this.ordinal() + 1) % var1.length];
   }

   public Component getTextComponent() {
      return Component.translatable("port_mode.mekanicalcreate." + this.getSerializedName()).withStyle(this.color);
   }

   @NotNull
   public String getSerializedName() {
      return this.name().toLowerCase(Locale.ROOT);
   }
}
