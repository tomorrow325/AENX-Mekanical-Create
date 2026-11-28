package io.github.langqi99.aenx_mekanical_create.content;

import java.util.List;
import java.util.function.IntSupplier;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.IContentsListener;
import mekanism.api.fluid.IExtendedFluidTank;
import mekanism.api.functions.ConstantPredicates;
import mekanism.api.inventory.IInventorySlot;
import mekanism.common.capabilities.Capabilities;
import mekanism.common.inventory.container.slot.InventoryContainerSlot;
import mekanism.common.inventory.slot.FluidInventorySlot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import org.jetbrains.annotations.Nullable;

final class MultiTankFluidInventorySlot extends FluidInventorySlot {
   private final List<IExtendedFluidTank> inputTanks;
   private final List<IExtendedFluidTank> outputTanks;
   private final IntSupplier activeTankCount;
   private final IntSupplier xSupplier;
   private final IntSupplier ySupplier;
   private IExtendedFluidTank selectedTank;

   MultiTankFluidInventorySlot(List<IExtendedFluidTank> var1, List<IExtendedFluidTank> var2, @Nullable IContentsListener var3, int var4, int var5) {
      this(var1, var2, var1::size, var3, () -> var4, () -> var5);
   }

   MultiTankFluidInventorySlot(
      List<IExtendedFluidTank> var1, List<IExtendedFluidTank> var2, IntSupplier var3, @Nullable IContentsListener var4, int var5, int var6
   ) {
      this(var1, var2, var3, var4, () -> var5, () -> var6);
   }

   MultiTankFluidInventorySlot(
      List<IExtendedFluidTank> var1, List<IExtendedFluidTank> var2, IntSupplier var3, @Nullable IContentsListener var4, IntSupplier var5, IntSupplier var6
   ) {
      super(
         (IExtendedFluidTank)var1.getFirst(),
         ConstantPredicates.alwaysFalse(),
         var0 -> FluidInventorySlot.tryGetFluidHandlerUnstacked(var0) != null,
         var4,
         0,
         0
      );
      this.inputTanks = List.copyOf(var1);
      this.outputTanks = List.copyOf(var2);
      this.activeTankCount = var3;
      this.xSupplier = var5;
      this.ySupplier = var6;
      this.selectedTank = (IExtendedFluidTank)var1.getFirst();
   }

   public InventoryContainerSlot createContainerSlot() {
      return new InventoryContainerSlot(
         this, this.xSupplier.getAsInt(), this.ySupplier.getAsInt(), this.getSlotType(), this.getSlotOverlay(), null, this::setStackUnchecked
      );
   }

   public IExtendedFluidTank getFluidTank() {
      return this.selectedTank;
   }

   void handleContainer(IInventorySlot var1) {
      if (!this.isEmpty()) {
         IFluidHandlerItem var2 = FluidInventorySlot.tryGetFluidHandlerUnstacked(this.getStack());
         if (var2 != null) {
            for (int var3 = 0; var3 < var2.getTanks(); var3++) {
               FluidStack var4 = var2.getFluidInTank(var3);
               if (!var4.isEmpty()) {
                  for (int var5 = 0; var5 < this.activeTankCount.getAsInt(); var5++) {
                     IExtendedFluidTank var6 = this.inputTanks.get(var5);
                     if (var6.insert(var4, Action.SIMULATE, AutomationType.INTERNAL).getAmount() < var4.getAmount()) {
                        this.selectedTank = var6;
                        this.fillTank(var1);
                        return;
                     }
                  }
               }
            }

            for (int var7 = 0; var7 < this.activeTankCount.getAsInt(); var7++) {
               IExtendedFluidTank var8 = this.outputTanks.get(var7);
               if (!var8.isEmpty()) {
                  ItemStack var9 = this.getStack().copyWithCount(1);
                  IFluidHandlerItem var10 = (IFluidHandlerItem)Capabilities.FLUID.getCapability(var9);
                  if (var10 != null && var10.fill(var8.getFluid().copy(), FluidAction.SIMULATE) > 0) {
                     this.selectedTank = var8;
                     this.drainTank(var1);
                     return;
                  }
               }
            }
         }
      }
   }
}
