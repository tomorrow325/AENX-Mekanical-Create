package io.github.langqi99.aenx_mekanical_create.content;

import io.github.langqi99.aenx_mekanical_create.MekanicalConfig;
import io.github.langqi99.aenx_mekanical_create.registry.ModBlocks;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntSupplier;
import java.util.stream.Collectors;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.IContentsListener;
import mekanism.api.energy.IEnergyContainer;
import mekanism.api.fluid.IExtendedFluidTank;
import mekanism.api.functions.ConstantPredicates;
import mekanism.api.inventory.IInventorySlot;
import mekanism.common.capabilities.energy.BasicEnergyContainer;
import mekanism.common.capabilities.fluid.BasicFluidTank;
import mekanism.common.inventory.container.slot.ContainerSlotType;
import mekanism.common.inventory.container.slot.InventoryContainerSlot;
import mekanism.common.inventory.container.slot.SlotOverlay;
import mekanism.common.inventory.container.sync.dynamic.ContainerSync;
import mekanism.common.inventory.slot.BasicInventorySlot;
import mekanism.common.inventory.slot.EnergyInventorySlot;
import mekanism.common.inventory.slot.InputInventorySlot;
import mekanism.common.lib.math.voxel.VoxelCuboid;
import mekanism.common.lib.multiblock.MultiblockData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

public final class MekanicalFactoryMultiblockData extends MultiblockData {
   public static final int INPUT_COUNT = 16;
   public static final int OUTPUT_COUNT = 4;
   public static final int MAX_FLUID_CORES = 2;
   public static final int MAX_FLUID_TANK_COUNT = 3;
   public static final int MAX_CATALYST_CORES = 3;
   public static final int BASE_CATALYST_SLOT_COUNT = 2;
   public static final int CATALYST_SLOTS_PER_CORE = 2;
   public static final int MAX_CATALYST_SLOT_COUNT = 8;
   public static final int BASE_FLUID_TANK_CAPACITY = 10000;
   public static final int FLUID_CAPACITY_PER_CORE = 5000;
   public static final long BASE_ENERGY_CAPACITY = 100000L;
   public static final long ENERGY_CAPACITY_PER_CORE = 100000L;
   public static final long BASE_ENERGY_PER_TICK = 100L;
   private static final int DEFAULT_DURATION = 100;
   private static final int MAX_OVERFLOW_OPERATIONS_PER_TICK = 1024;
   private static final int HIDDEN_CONTAINER_SLOT_COORDINATE = -10000;
   private final BasicEnergyContainer energyContainer;
   private final EnergyInventorySlot energySlot;
   private final List<BasicInventorySlot> catalystSlots = new ArrayList<>(8);
   private final MultiTankFluidInventorySlot fluidContainerSlot;
   private final BasicInventorySlot fluidContainerOutputSlot;
   private final List<InputInventorySlot> inputSlots = new ArrayList<>(16);
   private final List<BasicInventorySlot> outputSlots = new ArrayList<>(4);
   private final List<IExtendedFluidTank> inputFluidTanks = new ArrayList<>(3);
   private final List<IExtendedFluidTank> outputFluidTanks = new ArrayList<>(3);
   @ContainerSync(
      getter = "getEnergy"
   )
   private long clientEnergy;
   @ContainerSync(
      getter = "getEnergyCapacity"
   )
   private long clientEnergyCapacity = 100000L;
   @ContainerSync(
      getter = "getEnergyPerTick"
   )
   private long clientEnergyPerTick = 100L;
   @ContainerSync
   private final BasicFluidTank inputFluidTank0;
   @ContainerSync
   private final BasicFluidTank inputFluidTank1;
   @ContainerSync
   private final BasicFluidTank inputFluidTank2;
   @ContainerSync
   private final BasicFluidTank outputFluidTank0;
   @ContainerSync
   private final BasicFluidTank outputFluidTank1;
   @ContainerSync
   private final BasicFluidTank outputFluidTank2;
   @ContainerSync
   private int progress;
   @ContainerSync
   private int duration = 100;
   @ContainerSync
   private boolean active;
   @ContainerSync
   private boolean energyStarved;
   @ContainerSync
   private boolean parallelProgressPulse;
   @ContainerSync
   private int speedCoreCount;
   private boolean stressSatisfied = true;
   @ContainerSync
   private int energyCoreCount;
   @ContainerSync
   private int fluidCoreCount;
   @ContainerSync
   private int catalystCoreCount;
   private boolean planDirty = true;
   private long observedRecipeEpoch = SimulationRecipeResolver.cacheEpoch();
   private final RecipeLookupThrottle lookupThrottle = new RecipeLookupThrottle();
   private final RecipeRoundRobinState fallbackRoundRobinState = new RecipeRoundRobinState();
   private boolean repeatEligible;
   private long workProgress;
   @Nullable
   private SimulationRecipeResolver.ExecutionPlan activePlan;
   @Nullable
   private SimulationRecipeResolver.ExecutionPlan fanCompletionPlan;
   @Nullable
   private SimulationRecipeResolver.ExecutionPlan repeatPlan;

   public MekanicalFactoryMultiblockData(MekanicalFactoryBlockEntity var1) {
      super(var1);
      IContentsListener var2 = () -> {
         this.markDirty();
         this.lookupThrottle.clear();
         this.invalidatePlan();
      };
      IContentsListener var3 = () -> {
         this.markDirty();
         this.onInputsChanged();
      };
      this.energyContainers.add(this.energyContainer = new MekanicalFactoryMultiblockData.FactoryEnergyContainer());
      this.inputFluidTanks.add(this.inputFluidTank0 = new MekanicalFactoryMultiblockData.FactoryFluidTank(false, var3));
      this.inputFluidTanks.add(this.inputFluidTank1 = new MekanicalFactoryMultiblockData.FactoryFluidTank(false, var3));
      this.inputFluidTanks.add(this.inputFluidTank2 = new MekanicalFactoryMultiblockData.FactoryFluidTank(false, var3));
      this.outputFluidTanks.add(this.outputFluidTank0 = new MekanicalFactoryMultiblockData.FactoryFluidTank(true, this));
      this.outputFluidTanks.add(this.outputFluidTank1 = new MekanicalFactoryMultiblockData.FactoryFluidTank(true, this));
      this.outputFluidTanks.add(this.outputFluidTank2 = new MekanicalFactoryMultiblockData.FactoryFluidTank(true, this));
      this.fluidTanks.add(this.inputFluidTanks.get(0));
      this.fluidTanks.add(this.inputFluidTanks.get(1));
      this.fluidTanks.add(this.outputFluidTanks.get(0));
      this.fluidTanks.add(this.outputFluidTanks.get(1));
      this.fluidTanks.add(this.inputFluidTanks.get(2));
      this.fluidTanks.add(this.outputFluidTanks.get(2));

      for (final int var4 = 0; var4 < 8; var4++) {
         BasicInventorySlot var6 = new BasicInventorySlot(
            1,
            ConstantPredicates.alwaysTrueBi(),
            (var2x, var3x) -> var4 < this.getCatalystSlotCount(),
            ConstantPredicates.alwaysTrue(),
            var2,
            MekanicalFactoryGuiLayout.catalystX(var4),
            MekanicalFactoryGuiLayout.catalystY(var4)
         ) {
            public InventoryContainerSlot createContainerSlot() {
               boolean var1 = var4 < MekanicalFactoryMultiblockData.this.getCatalystSlotCount() || !this.getStack().isEmpty();
               int var2 = var1 ? MekanicalFactoryGuiLayout.catalystX(var4) : -10000;
               int var3 = var1 ? MekanicalFactoryGuiLayout.catalystY(var4) : -10000;
               return new InventoryContainerSlot(this, var2, var3, ContainerSlotType.NORMAL, null, null, this::setStackUnchecked) {
                  public boolean isActive() {
                     return var4 < MekanicalFactoryMultiblockData.this.getCatalystSlotCount() || this.hasItem();
                  }
               };
            }
         };
         this.catalystSlots.add(var6);
         if (var4 < 2) {
            this.inventorySlots.add(var6);
         }
      }

      for (int var7 = 0; var7 < 16; var7++) {
         int var5 = var7;
         MekanicalFactoryMultiblockData.DynamicInputInventorySlot var11 = new MekanicalFactoryMultiblockData.DynamicInputInventorySlot(
            var3, () -> MekanicalFactoryGuiLayout.inputX(this.getCatalystSlotCount(), var5), () -> MekanicalFactoryGuiLayout.inputY(var5)
         );
         this.inputSlots.add(var11);
         this.inventorySlots.add(var11);
      }

      for (int var8 = 0; var8 < 4; var8++) {
         int var10 = var8;
         MekanicalFactoryMultiblockData.DynamicOutputInventorySlot var12 = new MekanicalFactoryMultiblockData.DynamicOutputInventorySlot(
            this,
            () -> MekanicalFactoryGuiLayout.outputSlotX(this.getFluidTankCount(), this.getCatalystSlotCount(), var10),
            () -> MekanicalFactoryGuiLayout.outputSlotY(var10)
         );
         this.outputSlots.add(var12);
         this.inventorySlots.add(var12);
      }

      this.inventorySlots
         .add(
            this.fluidContainerSlot = new MultiTankFluidInventorySlot(
               this.inputFluidTanks,
               this.outputFluidTanks,
               this::getFluidTankCount,
               this,
               () -> MekanicalFactoryGuiLayout.inputFluidContainerX(this.getFluidTankCount(), this.getCatalystSlotCount()),
               () -> 84
            )
         );
      this.fluidContainerSlot.setSlotOverlay(SlotOverlay.PLUS);
      this.inventorySlots
         .add(
            this.fluidContainerOutputSlot = new MekanicalFactoryMultiblockData.DynamicOutputInventorySlot(
               this, () -> MekanicalFactoryGuiLayout.outputFluidContainerX(this.getFluidTankCount(), this.getCatalystSlotCount()), () -> 84
            )
         );
      this.fluidContainerOutputSlot.setSlotOverlay(SlotOverlay.MINUS);
      this.inventorySlots.add(this.energySlot = EnergyInventorySlot.fillOrConvert(this.energyContainer, var1::getLevel, this, 6, 84));

      for (int var9 = 2; var9 < 8; var9++) {
         this.inventorySlots.add((IInventorySlot)this.catalystSlots.get(var9));
      }
   }

   public boolean tick(Level var1) {
      boolean var2 = super.tick(var1);
      this.energySlot.fillContainerOrConvert();
      this.fluidContainerSlot.handleContainer(this.fluidContainerOutputSlot);
      long var3 = SimulationRecipeResolver.cacheEpoch();
      if (this.observedRecipeEpoch != var3) {
         this.observedRecipeEpoch = var3;
         this.lookupThrottle.clear();
         this.lookupThrottle.deferUntil(var1.getGameTime() + (long)Math.floorMod(this.getMinPos().hashCode(), 5));
         this.invalidatePlan();
      }

      if (this.activePlan != null && this.planDirty) {
         SimulationRecipeResolver.ExecutionPlan var5 = this.fanCompletionPlan != null ? this.fanCompletionPlan : this.activePlan;
         if (!var5.stillValid(this.inputSlots, this.activeInputFluidTanks())) {
            this.invalidatePlan();
         } else {
            this.planDirty = false;
         }
      }

      if (this.activePlan == null) {
         if (!this.planDirty) {
            return this.setIdle(var2);
         }

         if (this.lookupThrottle.shouldWait(var1.getGameTime())) {
            if (this.lookupThrottle.isExplicitWait(var1.getGameTime())) {
               SimulationRecipeResolver.recordReloadDeferral();
            } else {
               SimulationRecipeResolver.recordDebounceDeferral();
            }

            return this.setIdle(var2);
         }

         if (this.repeatEligible && this.repeatPlan != null) {
            this.activePlan = this.repeatPlan.repeat(var1, this.inputSlots, this.activeInputFluidTanks()).orElse(null);
         }

         this.repeatEligible = false;
         this.repeatPlan = null;
         if (this.activePlan == null) {
            this.activePlan = SimulationRecipeResolver.resolve(
                  var1, this.activeCatalystSlots(), this.inputSlots, this.activeInputFluidTanks(), true, this.roundRobinState()
               )
               .orElse(null);
         }

         this.planDirty = false;
         this.lookupThrottle.resolved();
         if (this.activePlan == null) {
            return this.setIdle(var2);
         }

         this.fanCompletionPlan = null;
         this.progress = 0;
         this.duration = Math.max(1, this.activePlan.duration());
      }

      return this.tickWorkBudgetPlan(var1, var2);
   }

   private boolean tickWorkBudgetPlan(Level var1, boolean var2) {
      long var3 = FactorySpeedSchedule.workPerTick(this.speedCoreCount);
      long var5 = this.workProgress;
      this.workProgress = 0L;
      boolean var7 = false;
      boolean var8 = false;
      boolean var9 = false;
      int var10 = 0;

      while (var10 < 1024) {
         SimulationRecipeResolver.ExecutionPlan var11 = this.activePlan;
         if (var11 == null) {
            break;
         }

         long var12 = FactorySpeedSchedule.workPerOperation(var11.duration());
         long var14 = FactorySpeedSchedule.workToAdvance(var12, var5, var3);
         if (var14 == 0L) {
            this.workProgress = var5;
            break;
         }

         long var16 = Math.max(1L, var11.energyPerTick());
         long var18 = Math.min(var14, this.energyContainer.getEnergy() / var16 * 4L);
         if (var18 == 0L) {
            var9 = true;
            this.workProgress = var5;
            break;
         }

         boolean var20 = var5 + var18 >= var12;
         SimulationRecipeResolver.ExecutionPlan var21 = this.fanCompletionPlan != null ? this.fanCompletionPlan : var11;
         if (FanProcessingPolicy.shouldSnapshotAtCompletion(var11.isFanProcessing(), var20, this.fanCompletionPlan != null)) {
            var21 = SimulationRecipeResolver.resolveFanCompletion(
                  var1, this.activeCatalystSlots(), this.inputSlots, this.outputContents(), true, this.roundRobinState()
               )
               .orElse(null);
            if (var21 == null) {
               this.invalidatePlan();
               break;
            }

            this.fanCompletionPlan = var21;
         }

         if (!var21.stillValid(this.inputSlots, this.activeInputFluidTanks())) {
            this.invalidatePlan();
            break;
         }

         if (!this.canFit(var21.itemResults(), var21.fluidResults())) {
            this.workProgress = var11.isFanProcessing() ? 0L : var5;
            this.progress = (int)(this.workProgress / 4L);
            break;
         }

         long var22 = FactorySpeedSchedule.operationEnergy(var16, var18 / 4L);
         this.energyContainer.extract(var22, Action.EXECUTE, AutomationType.INTERNAL);
         var8 = true;
         var3 -= var18;
         var5 += var18;
         if (!var20) {
            this.workProgress = var5;
            this.progress = (int)(var5 / 4L);
            var9 = var18 < var14;
            break;
         }

         var21.consume(this.inputSlots, this.activeInputFluidTanks());
         this.insertResults(var21.itemResults());
         this.insertFluidResults(var21.fluidResults());
         this.advanceRoundRobin(var21);
         var7 = true;
         var10++;
         var5 = 0L;
         this.fanCompletionPlan = null;
         SimulationRecipeResolver.ExecutionPlan var24 = var21.repeat(var1, this.inputSlots, this.activeInputFluidTanks()).orElse(null);
         if (var24 == null) {
            var24 = SimulationRecipeResolver.resolve(
                  var1, this.activeCatalystSlots(), this.inputSlots, this.activeInputFluidTanks(), true, this.roundRobinState()
               )
               .orElse(null);
         }

         this.activePlan = var24;
         this.progress = 0;
         this.planDirty = var24 == null;
         this.repeatPlan = var24 == null ? var21 : null;
         this.repeatEligible = var24 == null;
         this.duration = var24 == null ? 100 : Math.max(1, var24.duration());
         this.lookupThrottle.clear();
         if (var24 != null) {
            this.planDirty = false;
         }

         if (var24 == null) {
            break;
         }
      }

      if (var10 >= 1024 && this.activePlan != null) {
         this.workProgress = var5;
      }

      if (var7) {
         this.markDirty();
         var2 = true;
      }

      if (this.parallelProgressPulse != var7) {
         this.parallelProgressPulse = var7;
         var2 = true;
      }

      if (this.active != var8 || this.energyStarved != var9) {
         var2 = true;
      }

      this.active = var8;
      this.energyStarved = var9;
      return var2;
   }

   private boolean setIdle(boolean var1) {
      if (this.progress == 0 && this.duration == 100 && !this.active && !this.energyStarved && !this.parallelProgressPulse) {
         return var1;
      } else {
         this.progress = 0;
         this.duration = 100;
         this.active = false;
         this.energyStarved = false;
         this.parallelProgressPulse = false;
         this.workProgress = 0L;
         return true;
      }
   }

   private void invalidatePlan() {
      this.activePlan = null;
      this.fanCompletionPlan = null;
      this.repeatPlan = null;
      this.repeatEligible = false;
      this.planDirty = true;
      this.progress = 0;
      this.duration = 100;
      this.parallelProgressPulse = false;
      this.workProgress = 0L;
   }

   private void onInputsChanged() {
      this.planDirty = true;
      this.repeatPlan = null;
      this.repeatEligible = false;
      Level var1 = this.getLevel();
      if (var1 != null) {
         this.lookupThrottle.inputChanged(var1.getGameTime());
      }
   }

   private void insertResults(List<ItemStack> var1) {
      for (ItemStack var3 : var1) {
         ItemStack var4 = StackedOutputInsertion.insert(
            this.outputSlots,
            var3.copy(),
            ItemStack::isEmpty,
            (var0, var1x) -> ItemStack.isSameItemSameComponents(var0.getStack(), var1x),
            var0 -> var0.getStack().isEmpty(),
            (var0, var1x) -> var0.insertItem(var1x, Action.EXECUTE, AutomationType.INTERNAL)
         );
         if (!var4.isEmpty()) {
            throw new IllegalStateException("Output capacity changed after successful reservation");
         }
      }
   }

   private void insertFluidResults(List<FluidStack> var1) {
      for (FluidStack var3 : var1) {
         FluidStack var4 = var3.copy();

         for (IExtendedFluidTank var6 : this.activeOutputFluidTanks()) {
            var4 = var6.insert(var4, Action.EXECUTE, AutomationType.INTERNAL);
            if (var4.isEmpty()) {
               break;
            }
         }
      }
   }

   private boolean canFit(List<ItemStack> var1, List<FluidStack> var2) {
      ItemStackHandler var3 = new ItemStackHandler(4);

      for (int var4 = 0; var4 < 4; var4++) {
         var3.setStackInSlot(var4, this.outputSlots.get(var4).getStack().copy());
      }

      for (ItemStack var5 : var1) {
         if (!ItemHandlerHelper.insertItemStacked(var3, var5.copy(), false).isEmpty()) {
            return false;
         }
      }

      List var13 = this.activeOutputFluidTanks();
      List var14 = var13.stream().map(var0 -> var0.getFluid().copy()).collect(Collectors.toCollection(ArrayList::new));

      for (FluidStack var7 : var2) {
         int var8 = var7.getAmount();

         for (int var9 = 0; var9 < var14.size() && var8 > 0; var9++) {
            FluidStack var10 = (FluidStack)var14.get(var9);
            if (!var10.isEmpty() && FluidStack.isSameFluidSameComponents(var10, var7)) {
               int var11 = Math.min(var8, ((IExtendedFluidTank)var13.get(var9)).getCapacity() - var10.getAmount());
               var10.grow(var11);
               var8 -= var11;
            }
         }

         for (int var15 = 0; var15 < var14.size() && var8 > 0; var15++) {
            if (((FluidStack)var14.get(var15)).isEmpty()) {
               int var16 = Math.min(var8, ((IExtendedFluidTank)var13.get(var15)).getCapacity());
               var14.set(var15, var7.copyWithAmount(var16));
               var8 -= var16;
            }
         }

         if (var8 > 0) {
            return false;
         }
      }

      return true;
   }

   private List<ItemStack> outputContents() {
      return this.outputSlots.stream().map(var0 -> var0.getStack().copy()).toList();
   }

   public IEnergyContainer getEnergyContainer() {
      return this.energyContainer;
   }

   public long getEnergy() {
      return this.isRemote() ? this.clientEnergy : this.energyContainer.getEnergy();
   }

   public long getEnergyCapacity() {
      return this.isRemote() ? this.clientEnergyCapacity : 100000L + (long)this.energyCoreCount * 100000L;
   }

   public long getEnergyPerTick() {
      if (this.isRemote()) {
         return this.clientEnergyPerTick;
      } else {
         long var1 = this.activePlan == null ? 100L : this.activePlan.energyPerTick();
         return FactorySpeedSchedule.scaledEnergyPerTick(var1, this.getSpeedCoreCount());
      }
   }

   public long requiredStressSu() {
      if (!MekanicalConfig.stressRequirementEnabled()) {
         return 0L;
      } else {
         VoxelCuboid var1 = this.getBounds();
         if (var1 != null && this.isFormed()) {
            int var2 = var1.length() * var1.width() * var1.height();
            return StressDemand.withSpeedCores(StressDemand.fluidFactorySu(var2), this.getSpeedCoreCount());
         } else {
            return 0L;
         }
      }
   }

   public boolean isStressSatisfied() {
      return !MekanicalConfig.stressRequirementEnabled() ? true : this.stressSatisfied;
   }

   public void setStressSatisfied(boolean var1) {
      this.stressSatisfied = var1;
   }

   public List<InputInventorySlot> getInputSlots() {
      return List.copyOf(this.inputSlots);
   }

   public List<IInventorySlot> getCatalystSlots() {
      return new ArrayList<>(this.catalystSlots);
   }

   public List<IInventorySlot> getCatalystSlotsForPort() {
      return new ArrayList<>(this.activeCatalystSlots());
   }

   public List<IInventorySlot> getInputSlotsForPort() {
      return new ArrayList<>(this.inputSlots);
   }

   public List<IInventorySlot> getOutputSlotsForPort() {
      return new ArrayList<>(this.outputSlots);
   }

   public List<IExtendedFluidTank> getInputFluidTanks() {
      return List.copyOf(this.activeInputFluidTanks());
   }

   public List<IExtendedFluidTank> getAllInputFluidTanks() {
      return List.copyOf(this.inputFluidTanks);
   }

   public List<IExtendedFluidTank> getOutputFluidTanks() {
      return List.copyOf(this.activeOutputFluidTanks());
   }

   public List<IExtendedFluidTank> getAllOutputFluidTanks() {
      return List.copyOf(this.outputFluidTanks);
   }

   public List<IExtendedFluidTank> getActiveFluidTanks() {
      ArrayList var1 = new ArrayList(this.getFluidTankCount() * 2);
      var1.addAll(this.activeInputFluidTanks());
      var1.addAll(this.activeOutputFluidTanks());
      return var1;
   }

   public int getFluidTankCount() {
      return Math.min(3, 1 + this.getFluidCoreCount());
   }

   public int getFluidTankCapacity() {
      return 10000 + this.getFluidCoreCount() * 5000;
   }

   public int getSpeedCoreCount() {
      return this.getClientStructureCoreCount((Block)ModBlocks.MEKANICAL_FACTORY_SPEED_CORE.get(), this.speedCoreCount, Integer.MAX_VALUE);
   }

   public int getEnergyCoreCount() {
      return this.getClientStructureCoreCount((Block)ModBlocks.MEKANICAL_FACTORY_ENERGY_CORE.get(), this.energyCoreCount, Integer.MAX_VALUE);
   }

   public int getFluidCoreCount() {
      return this.getClientStructureCoreCount((Block)ModBlocks.MEKANICAL_FACTORY_FLUID_CORE.get(), this.fluidCoreCount, 2);
   }

   public int getCatalystCoreCount() {
      return this.getClientStructureCoreCount((Block)ModBlocks.MEKANICAL_FACTORY_CATALYST_CORE.get(), this.catalystCoreCount, 3);
   }

   public int getCatalystSlotCount() {
      return Math.min(8, 2 + this.getCatalystCoreCount() * 2);
   }

   private int getClientStructureCoreCount(Block var1, int var2, int var3) {
      if (this.isRemote() && this.getLevel() != null && this.getBounds() != null) {
         BlockPos var4 = this.getMinPos();
         BlockPos var5 = this.getMaxPos();
         MutableBlockPos var6 = new MutableBlockPos();
         int var7 = 0;

         for (int var8 = var4.getX() + 1; var8 < var5.getX(); var8++) {
            for (int var9 = var4.getY() + 1; var9 < var5.getY(); var9++) {
               for (int var10 = var4.getZ() + 1; var10 < var5.getZ(); var10++) {
                  if (this.getLevel().getBlockState(var6.set(var8, var9, var10)).is(var1)) {
                     if (++var7 >= var3) {
                        return var3;
                     }
                  }
               }
            }
         }

         return var7;
      } else {
         return var2;
      }
   }

   void setUpgradeCoreCounts(int var1, int var2, int var3, int var4) {
      int var5 = Math.max(0, var1);
      this.speedCoreCount = var5;
      this.energyCoreCount = Math.max(0, var2);
      this.fluidCoreCount = Math.min(2, Math.max(0, var3));
      this.catalystCoreCount = Math.min(3, Math.max(0, var4));
   }

   public double getScaledProgress() {
      return this.parallelProgressPulse ? 1.0 : (this.duration <= 0 ? 0.0 : (double)this.progress / (double)this.duration);
   }

   public boolean isActive() {
      return this.active;
   }

   public boolean isEnergyStarved() {
      return this.energyStarved;
   }

   private List<IExtendedFluidTank> activeInputFluidTanks() {
      return this.inputFluidTanks.subList(0, this.getFluidTankCount());
   }

   private List<IExtendedFluidTank> activeOutputFluidTanks() {
      return this.outputFluidTanks.subList(0, this.getFluidTankCount());
   }

   private List<BasicInventorySlot> activeCatalystSlots() {
      return this.catalystSlots.subList(0, this.getCatalystSlotCount());
   }

   private RecipeRoundRobinState roundRobinState() {
      MekanicalFactoryControllerBlockEntity var1 = this.roundRobinController();
      return var1 == null ? this.fallbackRoundRobinState : var1.getRecipeRoundRobinState();
   }

   private void advanceRoundRobin(SimulationRecipeResolver.ExecutionPlan var1) {
      MekanicalFactoryControllerBlockEntity var2 = this.roundRobinController();
      RecipeRoundRobinState var3 = var2 == null ? this.fallbackRoundRobinState : var2.getRecipeRoundRobinState();
      var1.advanceRoundRobin(var3);
      if (var2 != null) {
         var2.roundRobinChanged();
      }
   }

   @Nullable
   private MekanicalFactoryControllerBlockEntity roundRobinController() {
      Level var1 = this.getLevel();
      if (var1 != null) {
         for (BlockPos var3 : this.locations) {
            BlockEntity var5 = var1.getBlockEntity(var3);
            if (var5 instanceof MekanicalFactoryControllerBlockEntity) {
               return (MekanicalFactoryControllerBlockEntity)var5;
            }
         }
      }

      return null;
   }

   private static final class DynamicInputInventorySlot extends InputInventorySlot {
      private final IntSupplier xSupplier;
      private final IntSupplier ySupplier;

      private DynamicInputInventorySlot(IContentsListener var1, IntSupplier var2, IntSupplier var3) {
         super(ConstantPredicates.alwaysTrue(), ConstantPredicates.alwaysTrue(), var1, 0, 0);
         this.xSupplier = var2;
         this.ySupplier = var3;
      }

      public InventoryContainerSlot createContainerSlot() {
         return new InventoryContainerSlot(
            this, this.xSupplier.getAsInt(), this.ySupplier.getAsInt(), this.getSlotType(), this.getSlotOverlay(), null, this::setStackUnchecked
         );
      }
   }

   private static final class DynamicOutputInventorySlot extends BasicInventorySlot {
      private final IntSupplier xSupplier;
      private final IntSupplier ySupplier;

      private DynamicOutputInventorySlot(IContentsListener var1, IntSupplier var2, IntSupplier var3) {
         super(ConstantPredicates.alwaysTrueBi(), ConstantPredicates.internalOnly(), ConstantPredicates.alwaysTrue(), var1, 0, 0);
         this.xSupplier = var2;
         this.ySupplier = var3;
         this.setSlotType(ContainerSlotType.OUTPUT);
      }

      public InventoryContainerSlot createContainerSlot() {
         return new InventoryContainerSlot(
            this, this.xSupplier.getAsInt(), this.ySupplier.getAsInt(), this.getSlotType(), this.getSlotOverlay(), null, this::setStackUnchecked
         );
      }
   }

   private final class FactoryEnergyContainer extends BasicEnergyContainer {
      private FactoryEnergyContainer() {
         super(Long.MAX_VALUE, BasicEnergyContainer.notExternal, ConstantPredicates.alwaysTrue(), MekanicalFactoryMultiblockData.this);
      }

      public long getEnergy() {
         return MekanicalFactoryMultiblockData.this.isRemote() ? MekanicalFactoryMultiblockData.this.clientEnergy : super.getEnergy();
      }

      public long getMaxEnergy() {
         return MekanicalFactoryMultiblockData.this.getEnergyCapacity();
      }
   }

   private final class FactoryFluidTank extends BasicFluidTank {
      private FactoryFluidTank(boolean nullx, IContentsListener nullxx) {
         super(
            Integer.MAX_VALUE,
            (var1, var2) -> nullx || var2 != AutomationType.EXTERNAL,
            (var1, var2) -> !nullx || var2 != AutomationType.EXTERNAL,
            var0 -> true,
            nullxx
         );
      }

      public int getCapacity() {
         return MekanicalFactoryMultiblockData.this.getFluidTankCapacity();
      }
   }
}
