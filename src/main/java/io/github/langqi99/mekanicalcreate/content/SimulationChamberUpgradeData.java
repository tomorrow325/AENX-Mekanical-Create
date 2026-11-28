package io.github.langqi99.aenx_mekanical_create.content;

import java.util.List;
import mekanism.api.energy.IEnergyContainer;
import mekanism.api.fluid.IExtendedFluidTank;
import mekanism.api.inventory.IInventorySlot;
import mekanism.common.inventory.slot.EnergyInventorySlot;
import mekanism.common.tile.component.ITileComponent;
import mekanism.common.tile.interfaces.IRedstoneControl.RedstoneControl;
import mekanism.common.upgrade.MachineUpgradeData;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.fluids.FluidStack;

final class SimulationChamberUpgradeData extends MachineUpgradeData {
   final long storedEnergy;
   final CompoundTag energySlotData;
   final List<CompoundTag> inputSlotData;
   final List<CompoundTag> outputSlotData;
   final List<FluidStack> fluids;

   SimulationChamberUpgradeData(
      Provider var1,
      boolean var2,
      RedstoneControl var3,
      IEnergyContainer var4,
      int[] var5,
      EnergyInventorySlot var6,
      List<IInventorySlot> var7,
      List<IInventorySlot> var8,
      List<IExtendedFluidTank> var9,
      List<ITileComponent> var10
   ) {
      super(var1, var2, var3, var4, var5, var6, var7, var8, false, var10);
      this.storedEnergy = var4.getEnergy();
      this.energySlotData = var6.serializeNBT(var1).copy();
      this.inputSlotData = var7.stream().map(var1x -> var1x.serializeNBT(var1).copy()).toList();
      this.outputSlotData = var8.stream().map(var1x -> var1x.serializeNBT(var1).copy()).toList();
      this.fluids = var9.stream().map(var0 -> var0.getFluid().copy()).toList();
   }
}
