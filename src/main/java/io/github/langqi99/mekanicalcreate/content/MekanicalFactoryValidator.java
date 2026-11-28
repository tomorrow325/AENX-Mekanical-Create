package io.github.langqi99.aenx_mekanical_create.content;

import io.github.langqi99.aenx_mekanical_create.registry.ModBlocks;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import mekanism.common.lib.math.voxel.VoxelCuboid;
import mekanism.common.lib.multiblock.CuboidStructureValidator;
import mekanism.common.lib.multiblock.FormationProtocol;
import mekanism.common.lib.multiblock.FormationProtocol.CasingType;
import mekanism.common.lib.multiblock.FormationProtocol.FormationResult;
import mekanism.common.registries.MekanismBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

public final class MekanicalFactoryValidator extends CuboidStructureValidator<MekanicalFactoryMultiblockData> {
   private static final VoxelCuboid MIN_SIZE = new VoxelCuboid(3, 3, 3);
   private static final VoxelCuboid MAX_SIZE = new VoxelCuboid(7, 7, 7);
   private boolean foundController;
   private boolean foundPort;
   private int speedCores;
   private int energyCores;
   private int fluidCores;
   private int catalystCores;

   public MekanicalFactoryValidator() {
      super(MIN_SIZE, MAX_SIZE);
   }

   protected FormationResult validateFrame(
      FormationProtocol<MekanicalFactoryMultiblockData> var1, BlockPos var2, BlockState var3, CasingType var4, boolean var5
   ) {
      BlockEntity var6 = (BlockEntity)this.structure.getTile(var2);
      boolean var7 = var6 instanceof MekanicalFactoryControllerBlockEntity;
      if (this.foundController && var7) {
         return FormationResult.fail(Component.translatable("multiblock.aenx_mekanical_create.invalid.controller_conflict"), true);
      } else {
         this.foundController |= var7;
         this.foundPort |= var6 instanceof MekanicalFactoryPortBlockEntity;
         return super.validateFrame(var1, var2, var3, var4, var5);
      }
   }

   protected boolean validateInner(BlockState var1, Long2ObjectMap<ChunkAccess> var2, BlockPos var3) {
      if (super.validateInner(var1, var2, var3)) {
         return true;
      } else if (var1.is((Block)ModBlocks.MEKANICAL_FACTORY_SPEED_CORE.get())) {
         this.speedCores++;
         return true;
      } else if (var1.is((Block)ModBlocks.MEKANICAL_FACTORY_ENERGY_CORE.get())) {
         this.energyCores++;
         return true;
      } else if (var1.is((Block)ModBlocks.MEKANICAL_FACTORY_FLUID_CORE.get())) {
         this.fluidCores++;
         return true;
      } else if (var1.is((Block)ModBlocks.MEKANICAL_FACTORY_CATALYST_CORE.get())) {
         this.catalystCores++;
         return true;
      } else {
         return false;
      }
   }

   protected CasingType getCasingType(BlockState var1) {
      if (var1.is((Block)ModBlocks.MEKANICAL_FACTORY_CASING.get())) {
         return CasingType.FRAME;
      } else if (var1.is((Block)MekanismBlocks.STRUCTURAL_GLASS.get())) {
         return CasingType.OTHER;
      } else if (var1.is((Block)ModBlocks.MEKANICAL_FACTORY_PORT.get())) {
         return CasingType.VALVE;
      } else {
         return var1.is((Block)ModBlocks.FLUID_MEKANICAL_FACTORY.get()) ? CasingType.OTHER : CasingType.INVALID;
      }
   }

   public FormationResult postcheck(MekanicalFactoryMultiblockData var1, Long2ObjectMap<ChunkAccess> var2) {
      if (!this.foundController) {
         return FormationResult.fail(Component.translatable("multiblock.aenx_mekanical_create.invalid.no_controller"));
      } else if (!this.foundPort) {
         return FormationResult.fail(Component.translatable("multiblock.aenx_mekanical_create.invalid.no_port"));
      } else {
         var1.setUpgradeCoreCounts(this.speedCores, this.energyCores, this.fluidCores, this.catalystCores);
         return FormationResult.SUCCESS;
      }
   }
}
