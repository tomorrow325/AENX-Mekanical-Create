package io.github.langqi99.aenx_mekanical_create.content;

import mekanism.common.util.EnumUtils;
import mekanism.common.util.VoxelShapeUtils;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class ModBlockShapes {
   public static final VoxelShape[] SIMULATION_CHAMBER = new VoxelShape[EnumUtils.HORIZONTAL_DIRECTIONS.length];

   private ModBlockShapes() {
   }

   private static VoxelShape box(double var0, double var2, double var4, double var6, double var8, double var10) {
      return Block.box(var0, var2, var4, var6, var8, var10);
   }

   static {
      VoxelShapeUtils.setShape(
         VoxelShapeUtils.combine(
            new VoxelShape[]{
               box(0.0, 0.0, 0.0, 16.0, 16.0, 4.0),
               box(4.0, 4.0, 14.0, 12.0, 12.0, 16.0),
               box(1.0, 7.0, 4.0, 15.0, 14.0, 14.0),
               box(2.0, 4.0, 4.0, 14.0, 7.0, 10.0),
               box(5.0, 5.0, 10.0, 11.0, 7.0, 14.0),
               box(0.0, 0.0, 4.0, 16.0, 4.0, 16.0),
               box(0.0, 14.0, 4.0, 16.0, 16.0, 16.0),
               box(0.0, 6.0, 4.0, 2.0, 14.0, 16.0),
               box(14.0, 6.0, 4.0, 16.0, 14.0, 16.0)
            }
         ),
         SIMULATION_CHAMBER
      );
   }
}
