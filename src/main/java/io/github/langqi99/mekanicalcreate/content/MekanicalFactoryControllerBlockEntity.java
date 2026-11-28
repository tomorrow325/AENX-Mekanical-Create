package io.github.langqi99.aenx_mekanical_create.content;

import io.github.langqi99.aenx_mekanical_create.MekanicalConfig;
import io.github.langqi99.aenx_mekanical_create.registry.ModBlocks;
import java.util.List;
import mekanism.api.energy.IEnergyContainer;
import mekanism.api.fluid.IExtendedFluidTank;
import mekanism.api.inventory.IInventorySlot;
import mekanism.common.inventory.slot.InputInventorySlot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

public final class MekanicalFactoryControllerBlockEntity extends MekanicalFactoryBlockEntity {
   public MekanicalFactoryControllerBlockEntity(BlockPos var1, BlockState var2) {
      super(ModBlocks.FLUID_MEKANICAL_FACTORY, var1, var2);
      this.delaySupplier = NO_DELAY;
   }

   protected boolean onUpdateServer(MekanicalFactoryMultiblockData var1) {
      boolean var2 = this.getActive();
      this.setActive(var1.isFormed() && var1.isActive());
      return var2 != this.getActive();
   }

   @Override
   public boolean canBeMaster() {
      return true;
   }

   public IEnergyContainer getEnergyContainer() {
      return ((MekanicalFactoryMultiblockData)this.getMultiblock()).getEnergyContainer();
   }

   public List<InputInventorySlot> getInputSlots() {
      return ((MekanicalFactoryMultiblockData)this.getMultiblock()).getInputSlots();
   }

   public List<IInventorySlot> getCatalystSlots() {
      return ((MekanicalFactoryMultiblockData)this.getMultiblock()).getCatalystSlots();
   }

   public List<IInventorySlot> getOutputSlots() {
      return ((MekanicalFactoryMultiblockData)this.getMultiblock()).getOutputSlotsForPort();
   }

   public List<IExtendedFluidTank> getInputFluidTanks() {
      return ((MekanicalFactoryMultiblockData)this.getMultiblock()).getInputFluidTanks();
   }

   public List<IExtendedFluidTank> getAllInputFluidTanks() {
      return ((MekanicalFactoryMultiblockData)this.getMultiblock()).getAllInputFluidTanks();
   }

   public List<IExtendedFluidTank> getOutputFluidTanks() {
      return ((MekanicalFactoryMultiblockData)this.getMultiblock()).getOutputFluidTanks();
   }

   public List<IExtendedFluidTank> getAllOutputFluidTanks() {
      return ((MekanicalFactoryMultiblockData)this.getMultiblock()).getAllOutputFluidTanks();
   }

   public List<IExtendedFluidTank> getActiveFluidTanks() {
      return ((MekanicalFactoryMultiblockData)this.getMultiblock()).getActiveFluidTanks();
   }

   public int getFluidTankCount() {
      return ((MekanicalFactoryMultiblockData)this.getMultiblock()).getFluidTankCount();
   }

   public int getCatalystSlotCount() {
      return ((MekanicalFactoryMultiblockData)this.getMultiblock()).getCatalystSlotCount();
   }

   public long getEnergyPerTick() {
      return ((MekanicalFactoryMultiblockData)this.getMultiblock()).getEnergyPerTick();
   }

   public double getScaledProgress() {
      return ((MekanicalFactoryMultiblockData)this.getMultiblock()).getScaledProgress();
   }

   public boolean isEnergyStarved() {
      return ((MekanicalFactoryMultiblockData)this.getMultiblock()).isEnergyStarved();
   }

   protected boolean onUpdateServer() {
      boolean var1 = super.onUpdateServer();
      if (this.getLevel() != null && !this.getLevel().isClientSide && this.getMultiblock() != null) {
         ((MekanicalFactoryMultiblockData)this.getMultiblock()).setStressSatisfied(this.scanStressPort());
      }

      return var1;
   }

   private boolean scanStressPort() {
      if (!MekanicalConfig.stressRequirementEnabled()) {
         return true;
      } else if (this.getLevel() == null) {
         return false;
      } else {
         for (Direction var4 : Direction.values()) {
            if (this.getLevel().getBlockEntity(this.getBlockPos().relative(var4)) instanceof FactoryStressPortBlockEntity var5) {
               return var5.isSupplied();
            }
         }

         return false;
      }
   }

   public long requiredStressSu() {
      return ((MekanicalFactoryMultiblockData)this.getMultiblock()).requiredStressSu();
   }

   public boolean isStressSatisfied() {
      return ((MekanicalFactoryMultiblockData)this.getMultiblock()).isStressSatisfied();
   }
}
