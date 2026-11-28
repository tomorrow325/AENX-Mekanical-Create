package io.github.langqi99.aenx_mekanical_create.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.content.kinetics.simpleRelays.ShaftBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public final class MachineShaftHubRenderer implements BlockEntityRenderer<BlockEntity> {
   private static final BlockState SHAFT = (BlockState)AllBlocks.SHAFT.getDefaultState().setValue(ShaftBlock.AXIS, Axis.Y);
   private static final int FULL_LIGHT = 15728880;

   public MachineShaftHubRenderer(Context var1) {
   }

   public void render(BlockEntity var1, float var2, PoseStack var3, MultiBufferSource var4, int var5, int var6) {
      Level var7 = var1.getLevel();
      BlockState var8 = var1.getBlockState();
      if (var7 != null && var8.hasProperty(BlockStateProperties.FACING)) {
         Direction var9 = (Direction)var8.getValue(BlockStateProperties.FACING);
         if (!var9.getAxis().isVertical()) {
            BlockPos var10 = var1.getBlockPos();
            Direction[] var11 = new Direction[]{var9.getClockWise(), var9.getCounterClockWise()};
            float var12 = 0.0F;

            for (Direction var16 : var11) {
               if (var7.getBlockEntity(var10.relative(var16)) instanceof KineticBlockEntity var17) {
                  var12 = KineticBlockEntityRenderer.getAngleForBe(var17, var17.getBlockPos(), var16.getAxis());
                  break;
               }
            }

            for (Direction var22 : var11) {
               var3.pushPose();
               var3.translate(0.5 + (double)var22.getStepX() * 1.02, 0.5 + (double)var22.getStepY() * 1.02, 0.5 + (double)var22.getStepZ() * 1.02);
               switch (var22.getAxis()) {
                  case X:
                     var3.mulPose(com.mojang.math.Axis.YP.rotationDegrees(90.0F));
                     break;
                  case Z:
                     var3.mulPose(com.mojang.math.Axis.XP.rotationDegrees(90.0F));
               }

               var3.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-var12));
               var3.scale(0.62F, 0.62F, 0.62F);
               var3.translate(-0.5, -0.5, -0.5);
               Minecraft.getInstance().getBlockRenderer().renderSingleBlock(SHAFT, var3, var4, 15728880, var6);
               var3.popPose();
            }
         }
      }
   }
}
