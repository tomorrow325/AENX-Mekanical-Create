package io.github.langqi99.aenx_mekanical_create.content;

import io.github.langqi99.aenx_mekanical_create.MekanicalCreate;
import mekanism.common.lib.multiblock.MultiblockManager;
import mekanism.common.tile.prefab.TileEntityMultiblock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

public class MekanicalFactoryBlockEntity extends TileEntityMultiblock<MekanicalFactoryMultiblockData> {
   private final RecipeRoundRobinState roundRobinState = new RecipeRoundRobinState();

   protected MekanicalFactoryBlockEntity(Holder<Block> var1, BlockPos var2, BlockState var3) {
      super(var1, var2, var3);
   }

   @NotNull
   public MekanicalFactoryMultiblockData createMultiblock() {
      return new MekanicalFactoryMultiblockData(this);
   }

   public MultiblockManager<MekanicalFactoryMultiblockData> getManager() {
      return MekanicalCreate.MEKANICAL_FACTORY_MANAGER;
   }

   public boolean canBeMaster() {
      return false;
   }

   RecipeRoundRobinState getRecipeRoundRobinState() {
      return this.roundRobinState;
   }

   void roundRobinChanged() {
      this.markForSave();
   }

   public void saveAdditional(CompoundTag var1, Provider var2) {
      super.saveAdditional(var1, var2);
      RecipeRoundRobinNbt.write(var1, this.roundRobinState);
   }

   public void loadAdditional(CompoundTag var1, Provider var2) {
      super.loadAdditional(var1, var2);
      RecipeRoundRobinNbt.read(var1, this.roundRobinState);
   }
}
