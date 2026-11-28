package io.github.langqi99.aenx_mekanical_create.content;

import com.simibubi.create.content.kinetics.base.IRotate;
import io.github.langqi99.aenx_mekanical_create.registry.ModStress;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public class FactoryStressPortBlock extends Block implements EntityBlock, IRotate {
   public static final DirectionProperty FACING = BlockStateProperties.FACING;

   public FactoryStressPortBlock(Properties var1) {
      super(var1);
      this.registerDefaultState((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH));
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> var1) {
      var1.add(new Property[]{FACING});
   }

   public BlockState getStateForPlacement(BlockPlaceContext var1) {
      return (BlockState)this.defaultBlockState().setValue(FACING, var1.getClickedFace());
   }

   public BlockState rotate(BlockState var1, Rotation var2) {
      return (BlockState)var1.setValue(FACING, var2.rotate((Direction)var1.getValue(FACING)));
   }

   public BlockState mirror(BlockState var1, Mirror var2) {
      return var1.rotate(var2.getRotation((Direction)var1.getValue(FACING)));
   }

   public boolean hasShaftTowards(LevelReader var1, BlockPos var2, BlockState var3, Direction var4) {
      return var4 == var3.getValue(FACING);
   }

   public Axis getRotationAxis(BlockState var1) {
      return ((Direction)var1.getValue(FACING)).getAxis();
   }

   public InteractionResult useWithoutItem(BlockState var1, Level var2, BlockPos var3, Player var4, BlockHitResult var5) {
      if (!var2.isClientSide && var2.getBlockEntity(var3) instanceof FactoryStressPortBlockEntity var6) {
         var4.openMenu(
            new SimpleMenuProvider(
               (var1x, var2x, var3x) -> new MekanicalStressInterfaceMenu(var1x, var2x, var6),
               Component.translatable("gui.aenx_mekanical_create.stress_interface.title")
            ),
            var3
         );
      }

      return InteractionResult.sidedSuccess(var2.isClientSide);
   }

   @Nullable
   public BlockEntity newBlockEntity(BlockPos var1, BlockState var2) {
      return new FactoryStressPortBlockEntity(ModStress.stressPortType(), var1, var2);
   }

   @Nullable
   public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level var1, BlockState var2, BlockEntityType<T> var3) {
      return var3 != ModStress.stressPortType() ? null : (var0, var1x, var2x, var3x) -> {
         if (var3x instanceof FactoryStressPortBlockEntity var4) {
            var4.tick();
            var4.serverTick();
         }
      };
   }
}
