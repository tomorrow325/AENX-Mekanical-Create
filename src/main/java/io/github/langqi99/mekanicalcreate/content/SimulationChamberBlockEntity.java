package io.github.langqi99.aenx_mekanical_create.content;

import com.simibubi.create.AllBlocks;
import io.github.langqi99.aenx_mekanical_create.MekanicalConfig;
import io.github.langqi99.aenx_mekanical_create.registry.ModBlocks;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.IContentsListener;
import mekanism.api.RelativeSide;
import mekanism.api.Upgrade;
import mekanism.api.fluid.IExtendedFluidTank;
import mekanism.api.inventory.IInventorySlot;
import mekanism.api.tier.BaseTier;
import mekanism.common.block.attribute.Attribute;
import mekanism.common.capabilities.energy.MachineEnergyContainer;
import mekanism.common.capabilities.fluid.BasicFluidTank;
import mekanism.common.capabilities.holder.energy.EnergyContainerHelper;
import mekanism.common.capabilities.holder.energy.IEnergyContainerHolder;
import mekanism.common.capabilities.holder.fluid.FluidTankHelper;
import mekanism.common.capabilities.holder.fluid.IFluidTankHolder;
import mekanism.common.capabilities.holder.slot.IInventorySlotHolder;
import mekanism.common.capabilities.holder.slot.InventorySlotHelper;
import mekanism.common.inventory.container.MekanismContainer;
import mekanism.common.inventory.container.slot.ContainerSlotType;
import mekanism.common.inventory.container.slot.InventoryContainerSlot;
import mekanism.common.inventory.container.slot.SlotOverlay;
import mekanism.common.inventory.container.sync.SyncableBoolean;
import mekanism.common.inventory.container.sync.SyncableInt;
import mekanism.common.inventory.container.sync.SyncableLong;
import mekanism.common.inventory.slot.BasicInventorySlot;
import mekanism.common.inventory.slot.EnergyInventorySlot;
import mekanism.common.inventory.slot.InputInventorySlot;
import mekanism.common.inventory.slot.OutputInventorySlot;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.registries.MekanismSounds;
import mekanism.common.tier.FactoryTier;
import mekanism.common.tile.component.ITileComponent;
import mekanism.common.tile.component.TileComponentEjector;
import mekanism.common.tile.component.config.ConfigInfo;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.component.config.slot.FluidSlotInfo;
import mekanism.common.tile.component.config.slot.InventorySlotInfo;
import mekanism.common.tile.interfaces.IBoundingBlock;
import mekanism.common.tile.prefab.TileEntityConfigurableMachine;
import mekanism.common.upgrade.IUpgradeData;
import mekanism.common.upgrade.MachineUpgradeData;
import mekanism.common.util.MekanismUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.Vec3i;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class SimulationChamberBlockEntity extends TileEntityConfigurableMachine implements IBoundingBlock {
   public static final int INPUT_COUNT = 16;
   public static final int OUTPUT_COUNT = 4;
   public static final int INPUT_FLUID_TANK_COUNT = 2;
   public static final int OUTPUT_FLUID_TANK_COUNT = 2;
   public static final int FLUID_TANK_CAPACITY = 10000;
   private static final long BASE_ENERGY_CAPACITY = 100000L;
   private static final long BASE_ENERGY_USAGE = 100L;
   private static final int DEFAULT_DURATION = 100;
   private MachineEnergyContainer<SimulationChamberBlockEntity> energyContainer;
   private EnergyInventorySlot energySlot;
   private BasicInventorySlot moduleSlot;
   private BasicInventorySlot conditionSlot;
   private MultiTankFluidInventorySlot fluidContainerSlot;
   private OutputInventorySlot fluidContainerOutputSlot;
   private List<InputInventorySlot> inputSlots;
   private List<OutputInventorySlot> outputSlots;
   private List<IExtendedFluidTank> inputFluidTanks;
   private List<IExtendedFluidTank> outputFluidTanks;
   private int progress;
   private int duration = 100;
   private int activeLaneCount;
   private int runningLaneCount;
   private boolean energyStarved;
   private boolean stressStarved;
   private static final int MAX_RELAY_LENGTH = 48;
   private long syncedStressSupply;
   private double rotationCarry;
   private long syncedStressDemand;
   private boolean planDirty = true;
   private boolean schedulingNeeded = true;
   private long observedRecipeEpoch = SimulationRecipeResolver.cacheEpoch();
   private final RecipeLookupThrottle lookupThrottle = new RecipeLookupThrottle();
   private final RecipeRoundRobinState roundRobinState = new RecipeRoundRobinState();
   private final List<SimulationChamberBlockEntity.LaneState> lanes = new ArrayList<>();

   public SimulationChamberBlockEntity(BlockPos var1, BlockState var2) {
      this(ModBlocks.SIMULATION_CHAMBER, var1, var2);
   }

   public SimulationChamberBlockEntity(Holder<Block> var1, BlockPos var2, BlockState var3) {
      super(var1, var2, var3);
      this.configComponent.setupItemIOConfig(List.copyOf(this.inputSlots), List.copyOf(this.outputSlots), this.energySlot, false);
      ConfigInfo var4 = this.configComponent.getConfig(TransmissionType.ITEM);
      if (var4 != null) {
         ArrayList var5 = new ArrayList();
         var5.add(this.moduleSlot);
         var5.add(this.conditionSlot);
         if (this.supportsFluids()) {
            var5.add(this.fluidContainerSlot);
         }

         var4.addSlotInfo(DataType.EXTRA, new InventorySlotInfo(true, true, var5));
         ArrayList var6 = new ArrayList<>(this.outputSlots);
         if (this.supportsFluids()) {
            var6.add(this.fluidContainerOutputSlot);
         }

         var4.addSlotInfo(DataType.OUTPUT, new InventorySlotInfo(false, true, var6));

         for (RelativeSide var10 : RelativeSide.values()) {
            var4.setDataType(DataType.INPUT, var10);
         }

         var4.setDataType(DataType.OUTPUT, RelativeSide.RIGHT);
         var4.setDataType(DataType.EXTRA, RelativeSide.BOTTOM);
         var4.setDataType(DataType.ENERGY, RelativeSide.BACK);
      }

      ConfigInfo var11 = this.configComponent.setupInputConfig(TransmissionType.ENERGY, this.energyContainer);
      if (var11 != null) {
         for (RelativeSide var18 : RelativeSide.values()) {
            var11.setDataType(DataType.INPUT, var18);
         }
      }

      ConfigInfo var13 = this.supportsFluids() ? this.configComponent.getConfig(TransmissionType.FLUID) : null;
      if (var13 != null && this.inputFluidTanks != null && this.outputFluidTanks != null) {
         var13.addSlotInfo(DataType.INPUT, new FluidSlotInfo(true, false, this.inputFluidTanks));
         var13.addSlotInfo(DataType.OUTPUT, new FluidSlotInfo(false, true, this.outputFluidTanks));

         for (RelativeSide var20 : RelativeSide.values()) {
            var13.setDataType(DataType.INPUT, var20);
         }

         var13.setDataType(DataType.OUTPUT, RelativeSide.RIGHT);
         var13.setEjecting(true);
      }

      this.ejectorComponent = new TileComponentEjector(this);
      if (this.supportsFluids()) {
         this.ejectorComponent.setOutputData(this.configComponent, new TransmissionType[]{TransmissionType.ITEM, TransmissionType.FLUID});
      } else {
         this.ejectorComponent.setOutputData(this.configComponent, new TransmissionType[]{TransmissionType.ITEM});
      }
   }

   public static long getBaseEnergyCapacity() {
      return getBaseEnergyCapacity(null);
   }

   public static long getBaseEnergyUsage() {
      return getBaseEnergyUsage(null);
   }

   public static long getBaseEnergyCapacity(@Nullable BaseTier var0) {
      return 100000L * getTierMultiplier(var0);
   }

   public static long getBaseEnergyUsage(@Nullable BaseTier var0) {
      return 100L;
   }

   private static long getTierMultiplier(@Nullable BaseTier var0) {
      if (var0 == null) {
         return 1L;
      } else {
         return switch (var0) {
            case BASIC -> 2L;
            case ADVANCED -> 4L;
            case ELITE -> 8L;
            case ULTIMATE, CREATIVE -> 16L;
            default -> throw new MatchException(null, null);
         };
      }
   }

   @NotNull
   protected IEnergyContainerHolder getInitialEnergyContainers(IContentsListener var1) {
      EnergyContainerHelper var2 = EnergyContainerHelper.forSideWithConfig(this);
      var2.addContainer(this.energyContainer = MachineEnergyContainer.input(this, var1));
      return var2.build();
   }

   @Nullable
   protected IFluidTankHolder getInitialFluidTanks(IContentsListener var1) {
      if (!this.supportsFluids()) {
         return null;
      } else {
         this.inputFluidTanks = new ArrayList<>(2);
         this.outputFluidTanks = new ArrayList<>(2);
         IContentsListener var2 = () -> {
            var1.onContentsChanged();
            this.onInputsChanged();
         };
         FluidTankHelper var3 = FluidTankHelper.forSideWithConfig(this);

         for (int var4 = 0; var4 < 2; var4++) {
            this.inputFluidTanks.add(var3.addTank(BasicFluidTank.input(10000, var0 -> true, var2)));
         }

         for (int var5 = 0; var5 < 2; var5++) {
            this.outputFluidTanks.add(var3.addTank(BasicFluidTank.output(10000, var1)));
         }

         return var3.build();
      }
   }

   @NotNull
   protected IInventorySlotHolder getInitialInventory(IContentsListener var1) {
      this.inputSlots = new ArrayList<>(16);
      this.outputSlots = new ArrayList<>(4);
      IContentsListener var2 = () -> {
         var1.onContentsChanged();
         this.lookupThrottle.clear();
         this.invalidatePlan();
      };
      IContentsListener var3 = () -> {
         var1.onContentsChanged();
         this.onInputsChanged();
      };
      InventorySlotHelper var4 = InventorySlotHelper.forSideWithConfig(this);
      this.moduleSlot = (BasicInventorySlot)var4.addSlot(BasicInventorySlot.at(this::isSupportedModule, var2, 25, 24, 1));
      this.conditionSlot = (BasicInventorySlot)var4.addSlot(
         new BasicInventorySlot(
            1,
            (var0, var1x) -> true,
            (var1x, var2x) -> this.isConditionModuleInstalled(),
            var1x -> SimulationRecipeResolver.isCompatibleCondition(this.moduleSlot.getStack(), var1x),
            var2,
            25,
            42
         ) {
            public InventoryContainerSlot createContainerSlot() {
               return new InventoryContainerSlot(this, 25, 42, ContainerSlotType.NORMAL, null, null, this::setStackUnchecked) {
                  public boolean isActive() {
                     return SimulationChamberBlockEntity.this.isConditionModuleInstalled() || !isEmpty();
                  }
               };
            }
         }
      );

      for (int var5 = 0; var5 < 16; var5++) {
         int var6 = 51 + var5 % 4 * 18;
         int var7 = 24 + var5 / 4 * 18;
         this.inputSlots.add((InputInventorySlot)var4.addSlot(InputInventorySlot.at(var3, var6, var7)));
      }

      int var8 = this.supportsFluids() ? 246 : 154;

      for (int var9 = 0; var9 < 4; var9++) {
         this.outputSlots.add((OutputInventorySlot)var4.addSlot(OutputInventorySlot.at(var1, var8, 24 + var9 * 18)));
      }

      if (this.supportsFluids()) {
         this.fluidContainerSlot = (MultiTankFluidInventorySlot)var4.addSlot(
            new MultiTankFluidInventorySlot(this.inputFluidTanks, this.outputFluidTanks, var1, 138, 60)
         );
         this.fluidContainerSlot.setSlotOverlay(SlotOverlay.PLUS);
         this.fluidContainerOutputSlot = (OutputInventorySlot)var4.addSlot(OutputInventorySlot.at(var1, 212, 60));
         this.fluidContainerOutputSlot.setSlotOverlay(SlotOverlay.MINUS);
      }

      this.energySlot = (EnergyInventorySlot)var4.addSlot(EnergyInventorySlot.fillOrConvert(this.energyContainer, this::getLevel, var1, 6, 80));
      return var4.build();
   }

   protected boolean onUpdateServer() {
      boolean var1 = super.onUpdateServer();
      this.energySlot.fillContainerOrConvert();
      if (this.supportsFluids()) {
         this.fluidContainerSlot.handleContainer(this.fluidContainerOutputSlot);
      }

      Level var2 = this.getLevel();
      if (var2 != null && this.canFunction()) {
         this.ensureLaneCount();
         this.syncedStressDemand = this.requiredStressSu();
         this.syncedStressSupply = this.stressSupplySu();
         long var3 = SimulationRecipeResolver.cacheEpoch();
         if (this.observedRecipeEpoch != var3) {
            this.observedRecipeEpoch = var3;
            this.lookupThrottle.clear();
            this.lookupThrottle.deferUntil(var2.getGameTime() + (long)Math.floorMod(this.getBlockPos().hashCode(), 5));
            this.invalidatePlan();
         }

         boolean var5 = this.planDirty || this.hasEmptyLane() && this.schedulingNeeded;
         SimulationChamberBlockEntity.InputReservation var6 = null;
         if (var5) {
            var6 = this.createInputReservation();
            this.validateLaneReservations(var6);
            this.planDirty = false;
         }

         boolean var7 = false;
         if (this.hasEmptyLane() && this.schedulingNeeded) {
            if (this.lookupThrottle.shouldWait(var2.getGameTime())) {
               var7 = true;
               if (this.lookupThrottle.isExplicitWait(var2.getGameTime())) {
                  SimulationRecipeResolver.recordReloadDeferral();
               } else {
                  SimulationRecipeResolver.recordDebounceDeferral();
               }
            } else {
               if (var6 == null) {
                  var6 = this.createInputReservation();
                  this.validateLaneReservations(var6);
               }

               this.fillEmptyLanes(var2, var6);
               this.lookupThrottle.resolved();
               this.schedulingNeeded = false;
            }
         }

         boolean var8 = this.processLanes();
         this.updateClientLaneState();
         this.setActive(var8);
         if (var8 || this.activeLaneCount > 0 || var7) {
            this.markForSave();
         }

         return var1;
      } else {
         this.runningLaneCount = 0;
         this.energyStarved = false;
         this.stressStarved = false;
         this.setActive(false);
         return var1;
      }
   }

   private void ensureLaneCount() {
      int var1;
      for (var1 = this.getParallelProcessCount(); this.lanes.size() < var1; this.schedulingNeeded = true) {
         this.lanes.add(new SimulationChamberBlockEntity.LaneState());
      }

      while (this.lanes.size() > var1) {
         this.lanes.removeLast();
         this.planDirty = true;
         this.schedulingNeeded = true;
      }
   }

   private boolean hasEmptyLane() {
      for (SimulationChamberBlockEntity.LaneState var2 : this.lanes) {
         if (var2.plan == null) {
            return true;
         }
      }

      return false;
   }

   private SimulationChamberBlockEntity.InputReservation createInputReservation() {
      IContentsListener var1 = () -> {
      };
      ArrayList var2 = new ArrayList(this.inputSlots.size());

      for (IInventorySlot var4 : this.inputSlots) {
         BasicInventorySlot var5 = BasicInventorySlot.at(var1, 0, 0);
         var5.setStack(var4.getStack().copy());
         var2.add(var5);
      }

      ArrayList var7 = new ArrayList();
      if (this.supportsFluids()) {
         for (IExtendedFluidTank var9 : this.inputFluidTanks) {
            BasicFluidTank var6 = BasicFluidTank.input(var9.getCapacity(), var0 -> true, var1);
            var6.setStackUnchecked(var9.getFluid().copy());
            var7.add(var6);
         }
      }

      return new SimulationChamberBlockEntity.InputReservation(var2, var7);
   }

   private void validateLaneReservations(SimulationChamberBlockEntity.InputReservation var1) {
      boolean[] var2 = FactoryLanePolicy.reserveInOrder(this.lanes, var1x -> {
         SimulationRecipeResolver.ExecutionPlan var2x = var1x.completionPlan != null ? var1x.completionPlan : var1x.plan;
         return var2x == null || var1.reserve(var2x);
      });

      for (int var3 = 0; var3 < this.lanes.size(); var3++) {
         if (!var2[var3]) {
            this.lanes.get(var3).clear();
         }
      }
   }

   private void fillEmptyLanes(Level var1, SimulationChamberBlockEntity.InputReservation var2) {
      if (!this.isFanModuleInstalled() || !this.lanes.stream().anyMatch(var0 -> var0.plan != null && var0.plan.isFanProcessing())) {
         RecipeRoundRobinState var3 = new RecipeRoundRobinState();
         var3.restore(this.roundRobinState.snapshot());

         for (SimulationChamberBlockEntity.LaneState var5 : this.lanes) {
            if (var5.plan != null) {
               SimulationRecipeResolver.ExecutionPlan var6 = var5.completionPlan != null ? var5.completionPlan : var5.plan;
               var6.advanceRoundRobin(var3);
            }
         }

         for (SimulationChamberBlockEntity.LaneState var8 : this.lanes) {
            if (var8.plan == null) {
               SimulationRecipeResolver.ExecutionPlan var9 = null;
               if (var8.repeatEligible && var8.repeatPlan != null) {
                  var9 = var8.repeatPlan.repeat(var1, var2.items, var2.fluids).orElse(null);
               }

               var8.repeatEligible = false;
               var8.repeatPlan = null;
               if (var9 == null) {
                  var9 = SimulationRecipeResolver.resolve(
                        var1, this.moduleSlot.getStack(), this.conditionSlot.getStack(), var2.items, var2.fluids, this.supportsFluids(), var3
                     )
                     .orElse(null);
               }

               if (var9 == null || !var2.reserve(var9)) {
                  break;
               }

               var8.start(var9, this.adjustedDuration(var9), this.adjustedEnergy(var9));
               var9.advanceRoundRobin(var3);
               if (var9.isFanProcessing()) {
                  break;
               }
            }
         }
      }
   }

   private boolean processLanes() {
      Level var1 = this.getLevel();
      if (var1 == null) {
         return false;
      } else if (!this.isStressSatisfied()) {
         for (SimulationChamberBlockEntity.LaneState var18 : this.lanes) {
            if (var18.plan != null) {
               var18.status = SimulationChamberBlockEntity.LaneStatus.STRESS_STARVED;
            }
         }

         this.energyContainer.setEnergyPerTick(this.adjustedIdleEnergyUsage());
         this.stressStarved = true;
         this.energyStarved = false;
         return false;
      } else {
         this.stressStarved = false;
         SimulationChamberBlockEntity.OutputReservation var2 = new SimulationChamberBlockEntity.OutputReservation();
         ArrayList var3 = new ArrayList(this.lanes.size());
         long var4 = 0L;
         long var6 = this.energyContainer.getEnergy();
         boolean var8 = false;

         for (int var9 = 0; var9 < this.lanes.size(); var9++) {
            SimulationChamberBlockEntity.LaneState var10 = this.lanes.get(var9);
            if (var10.plan == null) {
               var10.status = SimulationChamberBlockEntity.LaneStatus.IDLE;
            } else {
               boolean var11 = var10.energyPerTick <= var6;
               boolean var12 = var10.progress + 1 >= var10.duration;
               SimulationRecipeResolver.ExecutionPlan var13 = var10.completionPlan != null ? var10.completionPlan : var10.plan;
               if (var11 && FanProcessingPolicy.shouldSnapshotAtCompletion(var10.plan.isFanProcessing(), var12, var10.completionPlan != null)) {
                  var13 = SimulationRecipeResolver.resolveFanCompletion(
                        var1,
                        this.moduleSlot.getStack(),
                        this.conditionSlot.getStack(),
                        this.inputSlots,
                        var2.itemStacks(),
                        this.supportsFluids(),
                        this.roundRobinState
                     )
                     .orElse(null);
                  if (var13 == null) {
                     var10.clear();
                     this.planDirty = true;
                     this.schedulingNeeded = true;
                     continue;
                  }

                  var10.completionPlan = var13;
               }

               if (!var11) {
                  var4 = saturatingAdd(var4, var10.energyPerTick);
                  var10.status = SimulationChamberBlockEntity.LaneStatus.ENERGY_STARVED;
                  var8 = true;
               } else if (FanProcessingPolicy.shouldReserveOutputsBeforeProgress(var10.plan.isFanProcessing(), var12)
                  && !var2.reserve(var13.itemResults(), var13.fluidResults())) {
                  var10.progress = FanProcessingPolicy.progressAfterOutputBlock(var10.plan.isFanProcessing(), var10.progress);
                  var10.status = SimulationChamberBlockEntity.LaneStatus.OUTPUT_BLOCKED;
               } else {
                  var4 = saturatingAdd(var4, var10.energyPerTick);
                  var10.status = SimulationChamberBlockEntity.LaneStatus.RUNNING;
                  var3.add(var10);
                  var6 -= var10.energyPerTick;
               }
            }
         }

         this.energyContainer.setEnergyPerTick(var4 == 0L ? this.adjustedIdleEnergyUsage() : var4);
         boolean var19 = false;

         for (SimulationChamberBlockEntity.LaneState var21 : var3) {
            long var22 = var21.energyPerTick;
            if (this.energyContainer.extract(var22, Action.SIMULATE, AutomationType.INTERNAL) != var22) {
               var21.status = SimulationChamberBlockEntity.LaneStatus.ENERGY_STARVED;
               var8 = true;
            } else {
               this.energyContainer.extract(var22, Action.EXECUTE, AutomationType.INTERNAL);
               this.rotationCarry = this.rotationCarry + this.rotationFactor();

               int var14;
               for (var14 = 0; this.rotationCarry >= 1.0 && var14 < 8; var14++) {
                  this.rotationCarry--;
               }

               var21.progress += var14;
               var19 = var14 > 0;
               if (var21.progress >= var21.duration) {
                  SimulationRecipeResolver.ExecutionPlan var15 = var21.completionPlan != null ? var21.completionPlan : var21.plan;
                  List var16 = this.supportsFluids() ? this.inputFluidTanks : List.of();
                  if (var15.stillValid(this.inputSlots, var16) && this.canFit(var15.itemResults(), var15.fluidResults())) {
                     var15.consume(this.inputSlots, var16);
                     this.insertResults(var15.itemResults());
                     this.insertFluidResults(var15.fluidResults());
                     var15.advanceRoundRobin(this.roundRobinState);
                     var21.complete(var15);
                     this.planDirty = true;
                     this.lookupThrottle.clear();
                  } else {
                     var21.clear();
                     this.planDirty = true;
                  }
               }
            }
         }

         this.energyStarved = var8;
         return var19;
      }
   }

   private int adjustedDuration(SimulationRecipeResolver.ExecutionPlan var1) {
      return Math.max(1, MekanismUtils.getTicks(this, var1.duration()));
   }

   private long adjustedEnergy(SimulationRecipeResolver.ExecutionPlan var1) {
      return Math.max(1L, MekanismUtils.getEnergyPerTick(this, var1.energyPerTick()));
   }

   private long adjustedIdleEnergyUsage() {
      return Math.max(1L, MekanismUtils.getEnergyPerTick(this, 100L));
   }

   private void updateClientLaneState() {
      this.activeLaneCount = 0;
      this.runningLaneCount = 0;
      SimulationChamberBlockEntity.LaneState var1 = null;
      double var2 = 0.0;

      for (SimulationChamberBlockEntity.LaneState var5 : this.lanes) {
         if (var5.plan != null) {
            this.activeLaneCount++;
            if (var5.status == SimulationChamberBlockEntity.LaneStatus.RUNNING) {
               this.runningLaneCount++;
            }

            double var6 = var5.duration <= 0 ? 0.0 : (double)var5.progress / (double)var5.duration;
            if (var1 == null || var6 > var2) {
               var1 = var5;
               var2 = var6;
            }
         }
      }

      if (var1 == null) {
         this.progress = 0;
         this.duration = 100;
         if (this.energyContainer.getEnergyPerTick() != this.adjustedIdleEnergyUsage()) {
            this.resetEnergyUsage();
         }
      } else {
         this.progress = var1.progress;
         this.duration = var1.duration;
      }
   }

   private static long saturatingAdd(long var0, long var2) {
      return var2 > 0L && var0 > Long.MAX_VALUE - var2 ? Long.MAX_VALUE : var0 + var2;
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

      if (!this.supportsFluids()) {
         return var2.isEmpty();
      } else {
         List var12 = this.outputFluidTanks.stream().map(var0 -> var0.getFluid().copy()).collect(Collectors.toCollection(ArrayList::new));

         for (FluidStack var6 : var2) {
            int var7 = var6.getAmount();

            for (int var8 = 0; var8 < var12.size() && var7 > 0; var8++) {
               FluidStack var9 = (FluidStack)var12.get(var8);
               if (!var9.isEmpty() && FluidStack.isSameFluidSameComponents(var9, var6)) {
                  int var10 = Math.min(var7, this.outputFluidTanks.get(var8).getCapacity() - var9.getAmount());
                  var9.grow(var10);
                  var7 -= var10;
               }
            }

            for (int var14 = 0; var14 < var12.size() && var7 > 0; var14++) {
               if (((FluidStack)var12.get(var14)).isEmpty()) {
                  int var15 = Math.min(var7, this.outputFluidTanks.get(var14).getCapacity());
                  var12.set(var14, var6.copyWithAmount(var15));
                  var7 -= var15;
               }
            }

            if (var7 > 0) {
               return false;
            }
         }

         return true;
      }
   }

   private void insertFluidResults(List<FluidStack> var1) {
      if (this.supportsFluids()) {
         for (FluidStack var3 : var1) {
            FluidStack var4 = var3.copy();

            for (IExtendedFluidTank var6 : this.outputFluidTanks) {
               var4 = var6.insert(var4, Action.EXECUTE, AutomationType.INTERNAL);
               if (var4.isEmpty()) {
                  break;
               }
            }
         }
      }
   }

   private void invalidatePlan() {
      for (SimulationChamberBlockEntity.LaneState var2 : this.lanes) {
         var2.clear();
      }

      this.planDirty = true;
      this.schedulingNeeded = true;
      this.progress = 0;
      this.duration = 100;
      this.activeLaneCount = 0;
      this.runningLaneCount = 0;
      this.energyStarved = false;
      this.stressStarved = false;
      this.rotationCarry = 0.0;
      this.resetEnergyUsage();
      if (this.getLevel() != null) {
         this.markForSave();
      }
   }

   private void onInputsChanged() {
      this.planDirty = true;
      this.schedulingNeeded = true;

      for (SimulationChamberBlockEntity.LaneState var2 : this.lanes) {
         var2.repeatPlan = null;
         var2.repeatEligible = false;
      }

      Level var3 = this.getLevel();
      if (var3 != null) {
         this.lookupThrottle.inputChanged(var3.getGameTime());
      }
   }

   private void resetEnergyUsage() {
      this.energyContainer.setEnergyPerTick(this.adjustedIdleEnergyUsage());
   }

   public boolean isFanModuleInstalled() {
      return this.moduleSlot.getStack().is(AllBlocks.ENCASED_FAN.asItem());
   }

   public boolean isConditionModuleInstalled() {
      return this.isFanModuleInstalled() || CreateSifterCompat.isSifterModule(this.moduleSlot.getStack());
   }

   public BasicInventorySlot getModuleSlot() {
      return this.moduleSlot;
   }

   public BasicInventorySlot getConditionSlot() {
      return this.conditionSlot;
   }

   public List<InputInventorySlot> getInputSlots() {
      return List.copyOf(this.inputSlots);
   }

   public List<IExtendedFluidTank> getInputFluidTanks() {
      return this.supportsFluids() ? List.copyOf(this.inputFluidTanks) : List.of();
   }

   public List<IExtendedFluidTank> getOutputFluidTanks() {
      return this.supportsFluids() ? List.copyOf(this.outputFluidTanks) : List.of();
   }

   public boolean supportsFluids() {
      return this.getBlockHolder() == ModBlocks.FLUID_MEKANICAL_FACTORY;
   }

   @Nullable
   public <T> T getOffsetCapabilityIfEnabled(BlockCapability<T, Direction> var1, Direction var2, Vec3i var3) {
      Level var4 = this.getLevel();
      return (T)(var4 == null ? null : var4.getCapability(var1, this.getBlockPos(), var2));
   }

   public MachineEnergyContainer<SimulationChamberBlockEntity> getEnergyContainer() {
      return this.energyContainer;
   }

   public int getParallelProcessCount() {
      return processCountFor((FactoryTier)Attribute.getTier(this.getBlockHolder(), FactoryTier.class));
   }

   static int processCountFor(@Nullable FactoryTier var0) {
      return FactoryLanePolicy.processCount(var0 == null ? 0 : var0.processes);
   }

   public int getActiveLaneCount() {
      return this.activeLaneCount;
   }

   public int getRunningLaneCount() {
      return this.runningLaneCount;
   }

   public double getScaledProgress() {
      return this.duration <= 0 ? 0.0 : (double)this.progress / (double)this.duration;
   }

   public boolean isEnergyStarved() {
      return this.energyStarved;
   }

   public boolean isEnergyInputSide(Direction var1) {
      if (this.configComponent == null) {
         return false;
      } else {
         try {
            RelativeSide var2 = RelativeSide.fromDirections(this.getDirection(), var1);
            DataType var3 = this.configComponent.getDataType(TransmissionType.ENERGY, var2);
            return var3 == DataType.INPUT || var3 == DataType.INPUT_OUTPUT;
         } catch (LinkageError | RuntimeException var4) {
            return false;
         }
      }
   }

   public boolean isStressStarved() {
      return this.stressStarved;
   }

   public long requiredStressSu() {
      if (!MekanicalConfig.stressRequirementEnabled()) {
         return 0L;
      } else {
         FactoryTier var1 = (FactoryTier)Attribute.getTier(this.getBlockHolder(), FactoryTier.class);
         BaseTier var2 = var1 == null ? null : var1.getBaseTier();
         int var3 = this.getComponent().getUpgrades(Upgrade.SPEED);
         int var4 = this.getComponent().getUpgrades(Upgrade.ENERGY);
         return StressDemand.scaledSu((long)StressDemand.baseSuForTier(var2), var3, var4);
      }
   }

   @Nullable
   public FactoryStressPortBlockEntity findStressInterface() {
      Level var1 = this.getLevel();
      if (var1 == null) {
         return null;
      } else {
         HashSet var2 = new HashSet();
         ArrayDeque var3 = new ArrayDeque();
         var3.add(this.getBlockPos());
         var2.add(this.getBlockPos());
         int var4 = 0;

         while (!var3.isEmpty() && var4 < 64) {
            BlockPos var5 = (BlockPos)var3.poll();

            for (Direction var9 : Direction.values()) {
               BlockPos var10 = var5.relative(var9);
               if (var2.add(var10) && var1.isLoaded(var10)) {
                  BlockEntity var12 = var1.getBlockEntity(var10);
                  if (var12 instanceof FactoryStressPortBlockEntity) {
                     return (FactoryStressPortBlockEntity)var12;
                  }

                  if (var1.getBlockEntity(var10) instanceof SimulationChamberBlockEntity
                     || var1.getBlockEntity(var10) instanceof MekanicalFactoryControllerBlockEntity) {
                     var4++;
                     var3.add(var10);
                  }
               }
            }
         }

         return null;
      }
   }

   public long activeStressSu() {
      for (SimulationChamberBlockEntity.LaneState var2 : this.lanes) {
         if (var2.plan != null) {
            return this.requiredStressSu();
         }
      }

      return 0L;
   }

   public boolean isStressSatisfied() {
      if (!MekanicalConfig.stressRequirementEnabled()) {
         return true;
      } else {
         FactoryStressPortBlockEntity var1 = this.findStressInterface();
         if (var1 == null) {
            return false;
         } else {
            long var2 = var1.groupDemand();
            return var2 <= 0L ? true : var1.networkCapacity() >= var2;
         }
      }
   }

   public long stressSupplySu() {
      FactoryStressPortBlockEntity var1 = this.findStressInterface();
      return var1 != null && var1.hasNetwork() ? (long)var1.getOrCreateNetwork().calculateCapacity() : 0L;
   }

   private double rotationFactor() {
      FactoryStressPortBlockEntity var1 = this.findStressInterface();
      if (var1 == null) {
         return 0.0;
      } else {
         double var2 = StressDemand.speedFactor(var1.getSpeed());
         return var1.isOverclocked() ? var2 * 2.0 : var2;
      }
   }

   public long clientStressSupplySu() {
      return this.syncedStressSupply;
   }

   public long clientStressDemandSu() {
      return this.syncedStressDemand;
   }

   public void addContainerTrackers(MekanismContainer var1) {
      super.addContainerTrackers(var1);
      var1.track(SyncableInt.create(() -> this.progress, var1x -> this.progress = var1x));
      var1.track(SyncableInt.create(() -> this.duration, var1x -> this.duration = var1x));
      var1.track(SyncableInt.create(() -> this.activeLaneCount, var1x -> this.activeLaneCount = var1x));
      var1.track(SyncableInt.create(() -> this.runningLaneCount, var1x -> this.runningLaneCount = var1x));
      var1.track(SyncableBoolean.create(() -> this.energyStarved, var1x -> this.energyStarved = var1x));
      var1.track(SyncableBoolean.create(() -> this.stressStarved, var1x -> this.stressStarved = var1x));
      var1.track(SyncableLong.create(() -> this.syncedStressDemand, var1x -> this.syncedStressDemand = var1x));
      var1.track(SyncableLong.create(() -> this.syncedStressSupply, var1x -> this.syncedStressSupply = var1x));
      var1.track(SyncableLong.create(this.energyContainer::getEnergyPerTick, this.energyContainer::setEnergyPerTick));
   }

   public void recalculateUpgrades(Upgrade var1) {
      super.recalculateUpgrades(var1);
      if (var1 == Upgrade.SPEED || var1 == Upgrade.ENERGY) {
         for (SimulationChamberBlockEntity.LaneState var3 : this.lanes) {
            if (var3.plan != null) {
               if (var1 == Upgrade.SPEED) {
                  int var4 = var3.duration;
                  int var5 = this.adjustedDuration(var3.plan);
                  var3.progress = var4 <= 0 ? 0 : Math.min(var5 - 1, (int)Math.floor((double)var3.progress * (double)var5 / (double)var4));
                  var3.duration = var5;
               }

               var3.energyPerTick = this.adjustedEnergy(var3.plan);
            }
         }

         this.updateClientLaneState();
      }
   }

   public void saveAdditional(CompoundTag var1, Provider var2) {
      super.saveAdditional(var1, var2);
      var1.putInt("Progress", this.progress);
      var1.putInt("Duration", this.duration);
      RecipeRoundRobinNbt.write(var1, this.roundRobinState);
   }

   public void loadAdditional(CompoundTag var1, Provider var2) {
      super.loadAdditional(var1, var2);
      RecipeRoundRobinNbt.read(var1, this.roundRobinState);
      this.progress = 0;
      this.duration = 100;
      this.lanes.clear();
      this.activeLaneCount = 0;
      this.runningLaneCount = 0;
      this.energyStarved = false;
      this.planDirty = true;
      this.schedulingNeeded = true;
      this.lookupThrottle.clear();
      this.resetEnergyUsage();
   }

   @NotNull
   public MachineUpgradeData getUpgradeData(Provider var1) {
      ArrayList var2 = new ArrayList(16 + (this.supportsFluids() ? 3 : 2));
      var2.add(this.moduleSlot);
      var2.add(this.conditionSlot);
      var2.addAll(this.inputSlots);
      if (this.supportsFluids()) {
         var2.add(this.fluidContainerSlot);
      }

      ArrayList var3 = new ArrayList<>(this.outputSlots);
      ArrayList var4 = new ArrayList();
      if (this.supportsFluids()) {
         var3.add(this.fluidContainerOutputSlot);
         var4.addAll(this.inputFluidTanks);
         var4.addAll(this.outputFluidTanks);
      }

      return new SimulationChamberUpgradeData(
         var1, this.redstone, this.getControlType(), this.energyContainer, new int[]{this.progress}, this.energySlot, var2, var3, var4, this.getComponents()
      );
   }

   public void parseUpgradeData(Provider var1, @NotNull IUpgradeData var2) {
      if (var2 instanceof SimulationChamberUpgradeData var3
         && var3.inputSlotData.size() == 16 + (this.supportsFluids() ? 3 : 2)
         && var3.outputSlotData.size() == 4 + (this.supportsFluids() ? 1 : 0)
         && var3.fluids.size() == (this.supportsFluids() ? 4 : 0)) {
         this.restoreCommonUpgradeData(var1, var3);
         if (this.supportsFluids()) {
            this.fluidContainerSlot.deserializeNBT(var1, var3.inputSlotData.get(18));
            this.fluidContainerOutputSlot.deserializeNBT(var1, var3.outputSlotData.get(4));
            ArrayList var4 = new ArrayList<>(this.inputFluidTanks);
            var4.addAll(this.outputFluidTanks);

            for (int var5 = 0; var5 < var4.size(); var5++) {
               ((IExtendedFluidTank)var4.get(var5)).setStackUnchecked(var3.fluids.get(var5).copy());
            }

            Level var6 = this.getLevel();
            if (var6 != null && !var6.isClientSide()) {
               var6.playSound(null, this.getBlockPos(), (SoundEvent)MekanismSounds.HYDRAULIC.get(), SoundSource.BLOCKS, 0.8F, 1.0F);
            }
         }

         return;
      }

      super.parseUpgradeData(var1, var2);
   }

   private void restoreCommonUpgradeData(Provider var1, SimulationChamberUpgradeData var2) {
      this.redstone = var2.redstone;
      this.setControlType(var2.controlType);
      this.energyContainer.setEnergy(var2.storedEnergy);
      this.energySlot.deserializeNBT(var1, var2.energySlotData);
      this.moduleSlot.deserializeNBT(var1, var2.inputSlotData.get(0));
      this.conditionSlot.deserializeNBT(var1, var2.inputSlotData.get(1));

      for (int var3 = 0; var3 < 16; var3++) {
         this.inputSlots.get(var3).deserializeNBT(var1, var2.inputSlotData.get(var3 + 2));
      }

      for (int var5 = 0; var5 < 4; var5++) {
         this.outputSlots.get(var5).deserializeNBT(var1, var2.outputSlotData.get(var5));
      }

      for (ITileComponent var4 : this.getComponents()) {
         var4.read(var2.components, var1);
      }

      this.progress = 0;
      this.duration = 100;
      this.lanes.clear();
      this.activeLaneCount = 0;
      this.runningLaneCount = 0;
      this.energyStarved = false;
      this.planDirty = true;
      this.schedulingNeeded = true;
      this.lookupThrottle.clear();
      this.resetEnergyUsage();
   }

   private boolean isSupportedModule(ItemStack var1) {
      boolean var2 = var1.is(AllBlocks.DEPLOYER.asItem())
         || var1.is(AllBlocks.MECHANICAL_SAW.asItem())
         || var1.is(AllBlocks.MECHANICAL_PRESS.asItem())
         || var1.is(AllBlocks.MILLSTONE.asItem())
         || var1.is(AllBlocks.CRUSHING_WHEEL.asItem())
         || var1.is(AllBlocks.ENCASED_FAN.asItem())
         || var1.is(AllBlocks.MECHANICAL_CRAFTER.asItem());
      boolean var3 = var2
         || this.supportsFluids()
            && (var1.is(AllBlocks.MECHANICAL_MIXER.asItem()) || var1.is(AllBlocks.SPOUT.asItem()) || var1.is(AllBlocks.ITEM_DRAIN.asItem()));
      Level var4 = this.getLevel();
      return var3 || var4 != null && SimulationRecipeResolver.isSupportedModule(var4, var1, this.supportsFluids());
   }

   private static record InputReservation(List<BasicInventorySlot> items, List<IExtendedFluidTank> fluids) {
      private boolean reserve(SimulationRecipeResolver.ExecutionPlan var1) {
         if (!var1.stillValid(this.items, this.fluids)) {
            return false;
         } else {
            var1.consume(this.items, this.fluids);
            return true;
         }
      }
   }

   private static final class LaneState {
      @Nullable
      private SimulationRecipeResolver.ExecutionPlan plan;
      @Nullable
      private SimulationRecipeResolver.ExecutionPlan repeatPlan;
      @Nullable
      private SimulationRecipeResolver.ExecutionPlan completionPlan;
      private boolean repeatEligible;
      private int progress;
      private int duration = 100;
      private long energyPerTick = 100L;
      private SimulationChamberBlockEntity.LaneStatus status = SimulationChamberBlockEntity.LaneStatus.IDLE;

      private LaneState() {
      }

      private void start(SimulationRecipeResolver.ExecutionPlan var1, int var2, long var3) {
         this.plan = var1;
         this.completionPlan = null;
         this.progress = 0;
         this.duration = var2;
         this.energyPerTick = var3;
         this.status = SimulationChamberBlockEntity.LaneStatus.RUNNING;
      }

      private void complete(SimulationRecipeResolver.ExecutionPlan var1) {
         this.clearActive();
         this.repeatPlan = var1;
         this.repeatEligible = true;
      }

      private void clear() {
         this.clearActive();
         this.repeatPlan = null;
         this.repeatEligible = false;
      }

      private void clearActive() {
         this.plan = null;
         this.completionPlan = null;
         this.progress = 0;
         this.duration = 100;
         this.energyPerTick = 100L;
         this.status = SimulationChamberBlockEntity.LaneStatus.IDLE;
      }
   }

   private static enum LaneStatus {
      IDLE,
      RUNNING,
      OUTPUT_BLOCKED,
      ENERGY_STARVED,
      STRESS_STARVED;

      private LaneStatus() {
      }
   }

   private final class OutputReservation {
      private ItemStackHandler items = new ItemStackHandler(4);
      private List<FluidStack> fluids;

      private OutputReservation() {
         for (int var2 = 0; var2 < 4; var2++) {
            this.items.setStackInSlot(var2, SimulationChamberBlockEntity.this.outputSlots.get(var2).getStack().copy());
         }

         this.fluids = SimulationChamberBlockEntity.this.supportsFluids()
            ? SimulationChamberBlockEntity.this.outputFluidTanks.stream().map(var0 -> var0.getFluid().copy()).collect(Collectors.toCollection(ArrayList::new))
            : List.of();
      }

      private boolean reserve(List<ItemStack> var1, List<FluidStack> var2) {
         ItemStackHandler var3 = new ItemStackHandler(4);

         for (int var4 = 0; var4 < 4; var4++) {
            var3.setStackInSlot(var4, this.items.getStackInSlot(var4).copy());
         }

         for (ItemStack var5 : var1) {
            if (!ItemHandlerHelper.insertItemStacked(var3, var5.copy(), false).isEmpty()) {
               return false;
            }
         }

         if (!SimulationChamberBlockEntity.this.supportsFluids() && !var2.isEmpty()) {
            return false;
         } else {
            List var12 = this.fluids.stream().map(FluidStack::copy).collect(Collectors.toCollection(ArrayList::new));

            for (FluidStack var6 : var2) {
               int var7 = var6.getAmount();

               for (int var8 = 0; var8 < var12.size() && var7 > 0; var8++) {
                  FluidStack var9 = (FluidStack)var12.get(var8);
                  if (!var9.isEmpty() && FluidStack.isSameFluidSameComponents(var9, var6)) {
                     int var10 = Math.min(var7, SimulationChamberBlockEntity.this.outputFluidTanks.get(var8).getCapacity() - var9.getAmount());
                     var9.grow(var10);
                     var7 -= var10;
                  }
               }

               for (int var14 = 0; var14 < var12.size() && var7 > 0; var14++) {
                  if (((FluidStack)var12.get(var14)).isEmpty()) {
                     int var15 = Math.min(var7, SimulationChamberBlockEntity.this.outputFluidTanks.get(var14).getCapacity());
                     var12.set(var14, var6.copyWithAmount(var15));
                     var7 -= var15;
                  }
               }

               if (var7 > 0) {
                  return false;
               }
            }

            this.items = var3;
            this.fluids = var12;
            return true;
         }
      }

      private List<ItemStack> itemStacks() {
         return IntStream.range(0, 4).mapToObj(var1 -> this.items.getStackInSlot(var1).copy()).toList();
      }
   }
}
