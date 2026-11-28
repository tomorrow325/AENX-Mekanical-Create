package io.github.langqi99.aenx_mekanical_create.content;

import com.simibubi.create.content.kinetics.base.IRotate;
import java.util.function.UnaryOperator;
import mekanism.common.block.prefab.BlockTile;
import mekanism.common.content.blocktype.BlockTypeTile;
import mekanism.common.tile.base.TileEntityMekanism;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public class BlockMekanicalMachine<TILE extends TileEntityMekanism, TYPE extends BlockTypeTile<TILE>> extends BlockTile<TILE, TYPE> implements IRotate {
   public BlockMekanicalMachine(TYPE var1, UnaryOperator<Properties> var2) {
      super(var1, var2);
   }

   public static Direction facingOf(BlockState var0) {
      return var0.hasProperty(BlockStateProperties.FACING) ? (Direction)var0.getValue(BlockStateProperties.FACING) : Direction.NORTH;
   }

   public boolean hasShaftTowards(LevelReader var1, BlockPos var2, BlockState var3, Direction var4) {
      Direction var5 = facingOf(var3);
      return var4 == var5.getClockWise() || var4 == var5.getCounterClockWise();
   }

   public Axis getRotationAxis(BlockState var1) {
      return facingOf(var1).getClockWise().getAxis();
   }
}
