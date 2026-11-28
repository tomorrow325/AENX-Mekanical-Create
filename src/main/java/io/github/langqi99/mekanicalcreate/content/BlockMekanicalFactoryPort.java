package io.github.langqi99.aenx_mekanical_create.content;

import java.util.function.UnaryOperator;
import mekanism.common.block.prefab.BlockBasicMultiblock;
import mekanism.common.content.blocktype.BlockTypeTile;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import org.jetbrains.annotations.NotNull;

public final class BlockMekanicalFactoryPort extends BlockBasicMultiblock<MekanicalFactoryPortBlockEntity> {
   public static final EnumProperty<MekanicalFactoryPortMode> MODE = EnumProperty.create("mode", MekanicalFactoryPortMode.class);

   public BlockMekanicalFactoryPort(BlockTypeTile<MekanicalFactoryPortBlockEntity> var1, UnaryOperator<Properties> var2) {
      super(var1, var2);
   }

   protected void createBlockStateDefinition(@NotNull Builder<Block, BlockState> var1) {
      super.createBlockStateDefinition(var1);
      var1.add(new Property[]{MODE});
   }
}
