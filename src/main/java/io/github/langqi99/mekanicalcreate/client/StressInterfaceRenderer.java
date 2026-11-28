package io.github.langqi99.aenx_mekanical_create.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import io.github.langqi99.aenx_mekanical_create.content.FactoryStressPortBlockEntity;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.core.Direction.Axis;

public final class StressInterfaceRenderer extends KineticBlockEntityRenderer<FactoryStressPortBlockEntity> {
   public StressInterfaceRenderer(Context var1) {
      super(var1);
   }

   protected void renderSafe(FactoryStressPortBlockEntity var1, float var2, PoseStack var3, MultiBufferSource var4, int var5, int var6) {
      Axis var7 = ((IRotate)var1.getBlockState().getBlock()).getRotationAxis(var1.getBlockState());
      SuperByteBuffer var8 = this.getRotatedModel(var1, shaft(var7));
      renderRotatingBuffer(var1, var8, var3, var4.getBuffer(RenderType.solid()), var5);
   }

   public boolean shouldRenderOffScreen(FactoryStressPortBlockEntity var1) {
      return true;
   }
}
