package io.github.langqi99.mekanicalcreate.content;

import com.simibubi.create.AllBlocks;
import io.github.langqi99.mekanicalcreate.MekanicalConfig;
import io.github.langqi99.mekanicalcreate.content.SimulationRecipeResolver.ExecutionPlan;
import io.github.langqi99.mekanicalcreate.registry.ModBlocks;
import java.util.ArrayList;
import java.util.List;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.IContentsListener;
import mekanism.api.RelativeSide;
import mekanism.api.Upgrade;
import mekanism.api.energy.IEnergyContainer;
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
import mekanism.common.inventory.slot.BasicInventorySlot;
import mekanism.common.inventory.slot.EnergyInventorySlot;
import mekanism.common.inventory.slot.InputInventorySlot;
import mekanism.common.inventory.slot.OutputInventorySlot;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.registries.MekanismSounds;
import mekanism.common.inventory.container.sync.SyncableLong;
import mekanism.common.tile.component.TileComponentEjector;
import mekanism.common.tile.component.ITileComponent;
import mekanism.common.tile.component.config.ConfigInfo;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.component.config.slot.InventorySlotInfo;
import mekanism.common.tile.component.config.slot.FluidSlotInfo;
import mekanism.common.tile.prefab.TileEntityConfigurableMachine;
import mekanism.common.tile.interfaces.IBoundingBlock;
import mekanism.common.util.MekanismUtils;
import mekanism.common.upgrade.IUpgradeData;
import mekanism.common.upgrade.MachineUpgradeData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class SimulationChamberBlockEntity extends TileEntityConfigurableMachine implements IBoundingBlock, KineticMachine {
    public static final int INPUT_COUNT = 16;
    public static final int OUTPUT_COUNT = 4;
    public static final int INPUT_FLUID_TANK_COUNT = 2;
    public static final int OUTPUT_FLUID_TANK_COUNT = 2;
    public static final int FLUID_TANK_CAPACITY = 10 * FluidType.BUCKET_VOLUME;
    private static final long BASE_ENERGY_CAPACITY = 100_000L;
    private static final long BASE_ENERGY_USAGE = 100L;
    private static final int DEFAULT_DURATION = 100;
    /** 并联组解析的限流间隔（tick）。 */
    private static final int GROUP_RECOMPUTE_INTERVAL = 5;
    /** Parallel switch NBT key, shared with the upgrade snapshot. */
    private static final String PARALLEL_TAG = "StressParallel";

    private MachineEnergyContainer<SimulationChamberBlockEntity> energyContainer;
    private EnergyInventorySlot energySlot;
    private BasicInventorySlot moduleSlot;
    private BasicInventorySlot conditionSlot;
    private MultiTankFluidInventorySlot fluidContainerSlot;
    private OutputInventorySlot fluidContainerOutputSlot;
    private List<InputInventorySlot> inputSlots;
    private List<BasicInventorySlot> outputSlots;
    private List<IExtendedFluidTank> inputFluidTanks;
    private List<IExtendedFluidTank> outputFluidTanks;

    private int progress;
    private int duration = DEFAULT_DURATION;
    private int activeLaneCount;
    private int runningLaneCount;
    private boolean energyStarved;
    private boolean stressStarved;
    private StressStarveCause stressStarveCause = StressStarveCause.NONE;
    private long syncedStressSupply;
    private long syncedStressDemand;
    private int syncedStressRpm;
    /** 并联开关：组内只由锚点向网络计费，非锚点沿用锚点的转速与效率。 */
    private boolean parallel;
    /** 组解析限流计时器：每 {@link #GROUP_RECOMPUTE_INTERVAL} tick 重建一次。 */
    private int groupRecomputeTimer;
    /** 本次组解析得到的成员数（含自身）。 */
    private int groupSize;
    /** 组内成员需求之和（SU）。 */
    private long groupDemand;
    /** 组内当前选出的锚点机；无候选、或未开启并联时为 null。 */
    @Nullable
    private SimulationChamberBlockEntity groupAnchor;
    /** 缓存的组成员（由 BFS 限流重建）。 */
    private List<SimulationChamberBlockEntity> groupMembers = List.of();
    /** 客户端镜像：组内成员数、整组需求与组内是否有网络。 */
    private int syncedGroupSize;
    private long syncedGroupDemand;
    private boolean syncedGroupHasNetwork;
    /** 本机对组的应力贡献（有加工任务时为自身需求，否则为 0）。 */
    private long ownDemandForGroup;
    private boolean planDirty = true;
    private boolean schedulingNeeded = true;
    private long observedRecipeEpoch = SimulationRecipeResolver.cacheEpoch();
    private final RecipeLookupThrottle lookupThrottle = new RecipeLookupThrottle();
    private final RecipeRoundRobinState roundRobinState = new RecipeRoundRobinState();
    private final List<LaneState> lanes = new ArrayList<>();
    private final MachineShaft shaft = new MachineShaft(this);

    public SimulationChamberBlockEntity(BlockPos pos, BlockState state) {
        this(ModBlocks.SIMULATION_CHAMBER, pos, state);
    }

    public SimulationChamberBlockEntity(Holder<Block> blockProvider, BlockPos pos, BlockState state) {
        super(blockProvider, pos, state);

        configComponent.setupItemIOConfig(List.copyOf(inputSlots), List.copyOf(outputSlots), energySlot, false);
        ConfigInfo itemConfig = configComponent.getConfig(TransmissionType.ITEM);
        if (itemConfig != null) {
            List<IInventorySlot> extraSlots = new ArrayList<>();
            extraSlots.add(moduleSlot);
            extraSlots.add(conditionSlot);
            if (supportsFluids()) {
                extraSlots.add(fluidContainerSlot);
            }
            itemConfig.addSlotInfo(DataType.EXTRA,
                    new InventorySlotInfo(true, true, extraSlots));
            List<IInventorySlot> configuredOutputs = new ArrayList<>(outputSlots);
            if (supportsFluids()) {
                configuredOutputs.add(fluidContainerOutputSlot);
            }
            itemConfig.addSlotInfo(DataType.OUTPUT,
                    new InventorySlotInfo(false, true, configuredOutputs));
            for (RelativeSide side : RelativeSide.values()) {
                itemConfig.setDataType(DataType.INPUT, side);
            }
            itemConfig.setDataType(DataType.OUTPUT, RelativeSide.RIGHT);
            itemConfig.setDataType(DataType.EXTRA, RelativeSide.BOTTOM);
            itemConfig.setDataType(DataType.ENERGY, RelativeSide.BACK);
        }
        ConfigInfo energyConfig = configComponent.setupInputConfig(TransmissionType.ENERGY, energyContainer);
        if (energyConfig != null) {
            for (RelativeSide side : RelativeSide.values()) {
                energyConfig.setDataType(DataType.INPUT, side);
            }
        }
        ConfigInfo fluidConfig = supportsFluids()
                ? configComponent.getConfig(TransmissionType.FLUID) : null;
        if (fluidConfig != null && inputFluidTanks != null && outputFluidTanks != null) {
            fluidConfig.addSlotInfo(DataType.INPUT,
                    new FluidSlotInfo(true, false, inputFluidTanks));
            fluidConfig.addSlotInfo(DataType.OUTPUT,
                    new FluidSlotInfo(false, true, outputFluidTanks));
            for (RelativeSide side : RelativeSide.values()) {
                fluidConfig.setDataType(DataType.INPUT, side);
            }
            fluidConfig.setDataType(DataType.OUTPUT, RelativeSide.RIGHT);
            fluidConfig.setEjecting(true);
        }

        ejectorComponent = new TileComponentEjector(this);
        if (supportsFluids()) {
            ejectorComponent.setOutputData(configComponent, TransmissionType.ITEM, TransmissionType.FLUID);
        } else {
            ejectorComponent.setOutputData(configComponent, TransmissionType.ITEM);
        }
    }

    public static long getBaseEnergyCapacity() {
        return getBaseEnergyCapacity(MekanicalFactoryTier.SIMULATION);
    }

    public static long getBaseEnergyUsage() {
        return getBaseEnergyUsage(null);
    }

    public static long getBaseEnergyCapacity(@Nullable MekanicalFactoryTier tier) {
        return BASE_ENERGY_CAPACITY * getTierMultiplier(tier);
    }

    public static long getBaseEnergyUsage(@Nullable BaseTier tier) {
        // Factory tiers add process lanes. They do not make every individual
        // operation intrinsically more expensive; running lanes are summed at
        // runtime just like Mekanism's own factories.
        return BASE_ENERGY_USAGE;
    }

    private static long getTierMultiplier(@Nullable MekanicalFactoryTier tier) {
        return tier == null ? 1 : tier.energyCapacityMultiplier();
    }

    @NotNull
    @Override
    protected IEnergyContainerHolder getInitialEnergyContainers(IContentsListener listener) {
        EnergyContainerHelper builder = EnergyContainerHelper.forSideWithConfig(this);
        builder.addContainer(energyContainer = MachineEnergyContainer.input(this, listener));
        return builder.build();
    }

    @Override
    @Nullable
    protected IFluidTankHolder getInitialFluidTanks(IContentsListener listener) {
        if (!supportsFluids()) {
            return null;
        }
        inputFluidTanks = new ArrayList<>(INPUT_FLUID_TANK_COUNT);
        outputFluidTanks = new ArrayList<>(OUTPUT_FLUID_TANK_COUNT);
        IContentsListener inputListener = () -> {
            listener.onContentsChanged();
            onInputsChanged();
        };
        FluidTankHelper builder = FluidTankHelper.forSideWithConfig(this);
        for (int tank = 0; tank < INPUT_FLUID_TANK_COUNT; tank++) {
            inputFluidTanks.add(builder.addTank(BasicFluidTank.input(
                    FLUID_TANK_CAPACITY, fluid -> true, inputListener)));
        }
        for (int tank = 0; tank < OUTPUT_FLUID_TANK_COUNT; tank++) {
            outputFluidTanks.add(builder.addTank(BasicFluidTank.output(
                    FLUID_TANK_CAPACITY, listener)));
        }
        return builder.build();
    }

    @NotNull
    @Override
    protected IInventorySlotHolder getInitialInventory(IContentsListener listener) {
        inputSlots = new ArrayList<>(INPUT_COUNT);
        outputSlots = new ArrayList<>(OUTPUT_COUNT);

        IContentsListener configurationListener = () -> {
            listener.onContentsChanged();
            lookupThrottle.clear();
            invalidatePlan();
        };
        IContentsListener inputListener = () -> {
            listener.onContentsChanged();
            onInputsChanged();
        };

        InventorySlotHelper builder = InventorySlotHelper.forSideWithConfig(this);
        int stackLimit = factoryStackLimit();
        moduleSlot = builder.addSlot(BasicInventorySlot.at(
                this::isSupportedModule, configurationListener, 25, 24, 1));
        conditionSlot = builder.addSlot(new BasicInventorySlot(1,
                (stack, automation) -> true,
                (stack, automation) -> isConditionModuleInstalled(),
                stack -> SimulationRecipeResolver.isCompatibleCondition(
                        moduleSlot.getStack(), stack),
                configurationListener, 25, 42) {
            @Override
            public InventoryContainerSlot createContainerSlot() {
                return new InventoryContainerSlot(this, 25, 42, ContainerSlotType.NORMAL,
                        null, null, this::setStackUnchecked) {
                    @Override
                    public boolean isActive() {
                        // Keep a populated slot reachable so the player can always
                        // remove its marker after changing the module.
                        return isConditionModuleInstalled() || !isEmpty();
                    }
                };
            }
        });

        for (int input = 0; input < INPUT_COUNT; input++) {
            int x = 51 + (input % 4) * 18;
            int y = 24 + (input / 4) * 18;
            inputSlots.add(builder.addSlot(new TieredInputInventorySlot(
                    stackLimit, inputListener, x, y)));
        }
        int outputX = supportsFluids() ? 246 : 154;
        for (int output = 0; output < OUTPUT_COUNT; output++) {
            outputSlots.add(builder.addSlot(new TieredOutputInventorySlot(
                    stackLimit, listener, outputX, 24 + output * 18)));
        }
        if (supportsFluids()) {
            fluidContainerSlot = builder.addSlot(new MultiTankFluidInventorySlot(
                    inputFluidTanks, outputFluidTanks, listener, 138, 60));
            fluidContainerSlot.setSlotOverlay(SlotOverlay.PLUS);
            fluidContainerOutputSlot = builder.addSlot(OutputInventorySlot.at(listener, 212, 60));
            fluidContainerOutputSlot.setSlotOverlay(SlotOverlay.MINUS);
        }
        energySlot = builder.addSlot(EnergyInventorySlot.fillOrConvert(
                energyContainer, this::getLevel, listener, 6, 80));
        return builder.build();
    }

    @Override
    protected boolean onUpdateServer() {
        boolean sendUpdatePacket = super.onUpdateServer();
        shaft.tick();
        energySlot.fillContainerOrConvert();
        if (supportsFluids()) {
            fluidContainerSlot.handleContainer(fluidContainerOutputSlot);
        }

        Level level = getLevel();
        if (level == null) {
            shaft.setDemand(0);
            runningLaneCount = 0;
            energyStarved = false;
            stressStarved = false;
            stressStarveCause = StressStarveCause.NONE;
            setActive(false);
            return sendUpdatePacket;
        }

        refreshGroup(level);
        if (!canFunction()) {
            ownDemandForGroup = 0;
            updateGroupDemandAndReport();
            runningLaneCount = 0;
            energyStarved = false;
            stressStarved = false;
            stressStarveCause = StressStarveCause.NONE;
            setActive(false);
            return sendUpdatePacket;
        }

        ensureLaneCount();
        long recipeEpoch = SimulationRecipeResolver.cacheEpoch();
        if (observedRecipeEpoch != recipeEpoch) {
            observedRecipeEpoch = recipeEpoch;
            lookupThrottle.clear();
            lookupThrottle.deferUntil(level.getGameTime()
                    + Math.floorMod(getBlockPos().hashCode(), 5));
            invalidatePlan();
        }

        boolean needsReservation = planDirty || hasEmptyLane() && schedulingNeeded;
        InputReservation reservation = null;
        if (needsReservation) {
            reservation = createInputReservation();
            validateLaneReservations(reservation);
            planDirty = false;
        }

        boolean waitedForLookup = false;
        if (hasEmptyLane() && schedulingNeeded) {
            if (lookupThrottle.shouldWait(level.getGameTime())) {
                waitedForLookup = true;
                if (lookupThrottle.isExplicitWait(level.getGameTime())) {
                    SimulationRecipeResolver.recordReloadDeferral();
                } else {
                    SimulationRecipeResolver.recordDebounceDeferral();
                }
            } else {
                if (reservation == null) {
                    reservation = createInputReservation();
                    validateLaneReservations(reservation);
                }
                fillEmptyLanes(level, reservation);
                lookupThrottle.resolved();
                schedulingNeeded = false;
            }
        }

        syncedStressDemand = requiredStressSu();
        boolean hasWork = lanes.stream().anyMatch(lane -> lane.plan != null);
        ownDemandForGroup = hasWork ? syncedStressDemand : 0L;
        updateGroupDemandAndReport();
        syncedStressSupply = shaft.supplySu();
        syncedStressRpm = (int) Math.round(Math.abs(shaft.groupSpeed()));
        boolean didWork = hasWork && processLanes();
        if (!hasWork) {
            stressStarved = false;
            stressStarveCause = StressStarveCause.NONE;
            energyStarved = false;
            resetEnergyUsage();
        }
        updateClientLaneState();
        setActive(didWork);
        if (didWork || activeLaneCount > 0 || waitedForLookup) {
            markForSave();
        }
        return sendUpdatePacket;
    }

    /**
     * 每 {@link #GROUP_RECOMPUTE_INTERVAL} tick 重建一次并联组，并选出锚点。
     * <p>锚点判据由 {@link StressSourceElection} 统一给出：只把"已接轴且已入网"的成员当候选，
     * 因此只有真正能向网络计费的机器才会成为锚点。锚点变化会立刻重传播两边的轴，
     * 让旧锚点释放需求、新锚点接管整组计费。</p>
     */
    private void refreshGroup(Level level) {
        if (!parallel) {
            if (groupSize != 0 || groupAnchor != null) {
                groupMembers = List.of();
                groupSize = 0;
                SimulationChamberBlockEntity previousAnchor = groupAnchor;
                groupAnchor = null;
                rebindGroupAnchors(previousAnchor);
            }
            return;
        }
        if (groupRecomputeTimer > 0) {
            groupRecomputeTimer--;
            return;
        }
        groupRecomputeTimer = GROUP_RECOMPUTE_INTERVAL;
        groupMembers = ParallelStressGroup.collect(level, getBlockPos());
        groupSize = groupMembers.size();
        SimulationChamberBlockEntity previousAnchor = groupAnchor;
        groupAnchor = electGroupAnchor();
        if (previousAnchor != groupAnchor) {
            rebindGroupAnchors(previousAnchor);
        }
    }

    /** 选出组内锚点：候选是"本机已接轴并已入网"的成员，判据见 {@link StressSourceElection}。 */
    @Nullable
    private SimulationChamberBlockEntity electGroupAnchor() {
        List<StressSourceElection.Candidate> candidates = new ArrayList<>();
        List<SimulationChamberBlockEntity> owners = new ArrayList<>();
        for (SimulationChamberBlockEntity member : groupMembers) {
            StressSourceElection.Candidate candidate =
                    StressSourceElection.of(member.getBlockPos(), member.shaft);
            if (candidate != null) {
                candidates.add(candidate);
                owners.add(member);
            }
        }
        return StressSourceElection.elect(candidates)
                .map(winner -> owners.get(candidates.indexOf(winner)))
                .orElse(null);
    }

    /**
     * 锚点变化后重绑定成员：旧锚点清零自身需求，新锚点与其余成员指向新锚点。
     * <p>组内成员需求在各自 tick 中汇总，因此这里只负责改指向，不需要跨方块实体写需求。</p>
     */
    private void rebindGroupAnchors(@Nullable SimulationChamberBlockEntity previousAnchor) {
        if (previousAnchor != null && previousAnchor != this) {
            previousAnchor.shaft.setDemand(0);
        }
        MachineShaft anchorShaft = groupAnchor == null ? null : groupAnchor.shaft;
        for (SimulationChamberBlockEntity member : groupMembers) {
            member.shaft.setGroupAnchor(member == groupAnchor ? null : anchorShaft);
            if (member != groupAnchor) {
                member.shaft.setDemand(0);
            }
        }
        shaft.setGroupAnchor(groupAnchor == null || groupAnchor == this ? null : anchorShaft);
    }

    /**
     * 汇总组内需求并上报：开启并联时只有锚点向自己的 Create 网络报"整组需求"，
     * 非锚点报 0；未开启并联时按单机行为上报自身需求。
     */
    private void updateGroupDemandAndReport() {
        if (!parallel) {
            shaft.setGroupAnchor(null);
            groupSize = 0;
            groupDemand = ownDemandForGroup;
            shaft.setDemand(ownDemandForGroup);
            syncGroupState();
            return;
        }
        if (groupSize <= 0) {
            // 尚未走到组解析（或处于未加载帧）：保守地按单机上报，下一 tick 会修正。
            groupSize = 1;
        }
        long sum = 0;
        boolean anyNetwork = false;
        for (SimulationChamberBlockEntity member : groupMembers) {
            sum = saturatingAdd(sum, member.ownDemandForGroup);
            anyNetwork |= member.shaft.hasNetwork();
        }
        if (groupMembers.isEmpty()) {
            sum = ownDemandForGroup;
            anyNetwork = shaft.hasNetwork();
        }
        groupDemand = sum;
        boolean anchor = groupAnchor == this;
        shaft.reportInGroup(sum, anchor);
        syncGroupState();
    }

    /** 把组状态同步到客户端镜像字段。 */
    private void syncGroupState() {
        int size = parallel ? groupSize : 0;
        boolean hasNetwork = groupAnchor != null
                ? groupAnchor.shaft.hasNetwork()
                : shaft.hasNetwork();
        if (syncedGroupSize != size || syncedGroupDemand != groupDemand
                || syncedGroupHasNetwork != hasNetwork) {
            syncedGroupSize = size;
            syncedGroupDemand = groupDemand;
            syncedGroupHasNetwork = hasNetwork;
        }
    }

    private void ensureLaneCount() {
        int target = getParallelProcessCount();
        while (lanes.size() < target) {
            lanes.add(new LaneState());
            schedulingNeeded = true;
        }
        while (lanes.size() > target) {
            lanes.removeLast();
            planDirty = true;
            schedulingNeeded = true;
        }
    }

    private boolean hasEmptyLane() {
        for (LaneState lane : lanes) {
            if (lane.plan == null) {
                return true;
            }
        }
        return false;
    }

    private InputReservation createInputReservation() {
        IContentsListener ignored = () -> {
        };
        List<BasicInventorySlot> items = new ArrayList<>(inputSlots.size());
        for (IInventorySlot inputSlot : inputSlots) {
            BasicInventorySlot snapshot = BasicInventorySlot.at(ignored, 0, 0);
            snapshot.setStack(inputSlot.getStack().copy());
            items.add(snapshot);
        }
        List<IExtendedFluidTank> fluids = new ArrayList<>();
        if (supportsFluids()) {
            for (IExtendedFluidTank inputTank : inputFluidTanks) {
                BasicFluidTank snapshot = BasicFluidTank.input(
                        inputTank.getCapacity(), fluid -> true, ignored);
                snapshot.setStackUnchecked(inputTank.getFluid().copy());
                fluids.add(snapshot);
            }
        }
        return new InputReservation(items, fluids);
    }

    private void validateLaneReservations(InputReservation reservation) {
        boolean[] valid = FactoryLanePolicy.reserveInOrder(lanes,
                lane -> {
                    ExecutionPlan reserved = lane.completionPlan != null
                            ? lane.completionPlan : lane.plan;
                    return reserved == null || reservation.reserve(reserved);
                });
        for (int lane = 0; lane < lanes.size(); lane++) {
            if (!valid[lane]) {
                lanes.get(lane).clear();
            }
        }
    }

    private void fillEmptyLanes(Level level, InputReservation reservation) {
        if (isFanModuleInstalled() && lanes.stream()
                .anyMatch(lane -> lane.plan != null && lane.plan.isFanProcessing())) {
            // A fan lane is already one whole batch. Do not let factory-tier
            // parallel lanes claim a fifth output group in the same cycle.
            return;
        }
        RecipeRoundRobinState queuedRoundRobin = new RecipeRoundRobinState();
        queuedRoundRobin.restore(roundRobinState.snapshot());
        // Existing lanes have reserved their future turns, but those turns are
        // not committed to the persistent cursor until the operation actually
        // consumes input and inserts output. Include the reservations only in
        // this temporary scheduling view so newly filled lanes do not duplicate
        // an already queued equal-priority result.
        for (LaneState lane : lanes) {
            if (lane.plan != null) {
                ExecutionPlan reserved = lane.completionPlan != null
                        ? lane.completionPlan : lane.plan;
                reserved.advanceRoundRobin(queuedRoundRobin);
            }
        }
        for (LaneState lane : lanes) {
            if (lane.plan != null) {
                continue;
            }
            ExecutionPlan plan = null;
            if (lane.repeatEligible && lane.repeatPlan != null) {
                plan = lane.repeatPlan.repeat(level, reservation.items, reservation.fluids)
                        .orElse(null);
            }
            lane.repeatEligible = false;
            lane.repeatPlan = null;
            if (plan == null) {
                plan = SimulationRecipeResolver.resolve(
                        level, moduleSlot.getStack(), conditionSlot.getStack(),
                        reservation.items, reservation.fluids, supportsFluids(),
                        queuedRoundRobin).orElse(null);
            }
            if (plan == null || !reservation.reserve(plan)) {
                // Every later lane sees the same remaining pool, so another
                // full resolver pass cannot discover additional work.
                break;
            }
            lane.start(plan, adjustedDuration(plan), adjustedEnergy(plan));
            // Reserve the deterministic equal-priority result in the temporary
            // scheduling view. Later lanes therefore select the next result,
            // while the persistent cursor still waits for real completion.
            plan.advanceRoundRobin(queuedRoundRobin);
            if (plan.isFanProcessing()) {
                break;
            }
        }
    }

    private boolean processLanes() {
        Level level = getLevel();
        if (level == null) {
            return false;
        }
        // Create stress gate. While the network is missing, not turning, or
        // overstressed, lanes freeze with their progress intact: no inputs are
        // consumed and no energy is drawn. In a parallel group the gate and the
        // cause both follow the elected anchor, so every member stops for the
        // same reason.
        if (!shaft.canRun()) {
            for (LaneState lane : lanes) {
                if (lane.plan != null) {
                    lane.status = LaneStatus.STRESS_STARVED;
                }
            }
            energyContainer.setEnergyPerTick(adjustedIdleEnergyUsage());
            stressStarved = true;
            stressStarveCause = shaft.groupHasNetwork()
                    ? StressStarveCause.NO_ROTATION : StressStarveCause.NO_NETWORK;
            energyStarved = false;
            return false;
        }
        stressStarved = false;
        stressStarveCause = StressStarveCause.NONE;
        double workRate = shaft.workRate();
        OutputReservation outputReservation = new OutputReservation();
        List<LaneState> runnable = new ArrayList<>(lanes.size());
        long requestedEnergy = 0;
        long availableEnergy = energyContainer.getEnergy();
        boolean starved = false;
        for (int laneIndex = 0; laneIndex < lanes.size(); laneIndex++) {
            LaneState lane = lanes.get(laneIndex);
            if (lane.plan == null) {
                lane.status = LaneStatus.IDLE;
                continue;
            }
            // Allocate the shared energy pool in stable lane order, but do not
            // let one expensive lane prevent a later, cheaper independent lane
            // from using energy that is actually available.
            boolean hasEnergy = lane.energyPerTick <= availableEnergy;
            boolean finishing = lane.progress + (int) (lane.rotationCarry + workRate) >= lane.duration;
            ExecutionPlan executionPlan = lane.completionPlan != null
                    ? lane.completionPlan : lane.plan;
            if (hasEnergy && FanProcessingPolicy.shouldSnapshotAtCompletion(
                    lane.plan.isFanProcessing(), finishing,
                    lane.completionPlan != null)) {
                executionPlan = SimulationRecipeResolver.resolveFanCompletion(
                        level, moduleSlot.getStack(), conditionSlot.getStack(),
                        inputSlots, outputReservation.itemStacks(), supportsFluids(),
                        roundRobinState).orElse(null);
                if (executionPlan == null) {
                    lane.clear();
                    planDirty = true;
                    schedulingNeeded = true;
                    continue;
                }
                // Lock the completion snapshot. If outputs are blocked, the
                // same rolls and capacity-bounded input amount are retried.
                lane.completionPlan = executionPlan;
            }
            if (!hasEnergy) {
                requestedEnergy = saturatingAdd(requestedEnergy, lane.energyPerTick);
                lane.status = LaneStatus.ENERGY_STARVED;
                starved = true;
                continue;
            }
            if (FanProcessingPolicy.shouldReserveOutputsBeforeProgress(
                    lane.plan.isFanProcessing(), finishing)
                    && !outputReservation.reserve(
                    executionPlan.itemResults(), executionPlan.fluidResults())) {
                lane.progress = FanProcessingPolicy.progressAfterOutputBlock(
                        lane.plan.isFanProcessing(), lane.progress);
                lane.status = LaneStatus.OUTPUT_BLOCKED;
                continue;
            }
            requestedEnergy = saturatingAdd(requestedEnergy, lane.energyPerTick);
            lane.status = LaneStatus.RUNNING;
            runnable.add(lane);
            availableEnergy -= lane.energyPerTick;
        }
        energyContainer.setEnergyPerTick(requestedEnergy == 0
                ? adjustedIdleEnergyUsage() : requestedEnergy);

        boolean didWork = false;
        for (LaneState lane : runnable) {
            long energy = lane.energyPerTick;
            if (energyContainer.extract(energy, Action.SIMULATE,
                    AutomationType.INTERNAL) != energy) {
                lane.status = LaneStatus.ENERGY_STARVED;
                starved = true;
                continue;
            }
            energyContainer.extract(energy, Action.EXECUTE, AutomationType.INTERNAL);
            double work = lane.rotationCarry + workRate;
            int steps = (int) work;
            lane.rotationCarry = work - steps;
            lane.progress += steps;
            didWork = true;
            if (lane.progress < lane.duration) {
                continue;
            }
            ExecutionPlan completed = lane.completionPlan != null
                    ? lane.completionPlan : lane.plan;
            List<? extends IExtendedFluidTank> fluids = supportsFluids()
                    ? inputFluidTanks : List.of();
            if (!completed.stillValid(inputSlots, fluids)
                    || !canFit(completed.itemResults(), completed.fluidResults())) {
                lane.clear();
                planDirty = true;
                continue;
            }
            completed.consume(inputSlots, fluids);
            insertResults(completed.itemResults());
            insertFluidResults(completed.fluidResults());
            completed.advanceRoundRobin(roundRobinState);
            lane.complete(completed);
            planDirty = true;
            lookupThrottle.clear();
        }
        energyStarved = starved;
        return didWork;
    }

    private int adjustedDuration(ExecutionPlan plan) {
        return Math.max(1, MekanismUtils.getTicks(this, plan.duration()));
    }

    private long adjustedEnergy(ExecutionPlan plan) {
        return Math.max(1, MekanismUtils.getEnergyPerTick(this, plan.energyPerTick()));
    }

    private long adjustedIdleEnergyUsage() {
        return Math.max(1, MekanismUtils.getEnergyPerTick(this, BASE_ENERGY_USAGE));
    }

    private void updateClientLaneState() {
        activeLaneCount = 0;
        runningLaneCount = 0;
        LaneState display = null;
        double bestProgress = 0;
        for (LaneState lane : lanes) {
            if (lane.plan == null) {
                continue;
            }
            activeLaneCount++;
            if (lane.status == LaneStatus.RUNNING) {
                runningLaneCount++;
            }
            double scaled = lane.duration <= 0 ? 0 : lane.progress / (double) lane.duration;
            if (display == null || scaled > bestProgress) {
                display = lane;
                bestProgress = scaled;
            }
        }
        if (display == null) {
            progress = 0;
            duration = DEFAULT_DURATION;
            if (energyContainer.getEnergyPerTick() != adjustedIdleEnergyUsage()) {
                resetEnergyUsage();
            }
        } else {
            progress = display.progress;
            duration = display.duration;
        }
    }

    private static long saturatingAdd(long left, long right) {
        if (right > 0 && left > Long.MAX_VALUE - right) {
            return Long.MAX_VALUE;
        }
        return left + right;
    }

    private void insertResults(List<ItemStack> results) {
        for (ItemStack result : results) {
            ItemStack remainder = StackedOutputInsertion.insert(
                    outputSlots, result.copy(), ItemStack::isEmpty,
                    (slot, stack) -> ItemStack.isSameItemSameComponents(
                            slot.getStack(), stack),
                    slot -> slot.getStack().isEmpty(),
                    (slot, stack) -> slot.insertItem(
                            stack, Action.EXECUTE, AutomationType.INTERNAL));
            if (!remainder.isEmpty()) {
                throw new IllegalStateException(
                        "Output capacity changed after successful reservation");
            }
        }
    }

    private StackedOutputCapacity<OutputItemKey> outputCapacitySnapshot() {
        int stackLimit = factoryStackLimit();
        List<StackedOutputCapacity.Stack<OutputItemKey>> initial = outputSlots.stream()
                .map(slot -> describeOutput(slot.getStack(), stackLimit))
                .toList();
        return new StackedOutputCapacity<>(OUTPUT_COUNT, initial);
    }

    private static StackedOutputCapacity.Stack<OutputItemKey> describeOutput(
            ItemStack stack, int stackLimit) {
        if (stack.isEmpty()) {
            return StackedOutputCapacity.Stack.empty();
        }
        return new StackedOutputCapacity.Stack<>(new OutputItemKey(stack), stack.getCount(), stackLimit);
    }

    private boolean canFit(List<ItemStack> results, List<FluidStack> fluidResults) {
        StackedOutputCapacity<OutputItemKey> simulation = outputCapacitySnapshot();
        List<StackedOutputCapacity.Stack<OutputItemKey>> describedResults = results.stream()
                .map(result -> describeOutput(result, factoryStackLimit()))
                .toList();
        if (!simulation.tryReserve(describedResults)) {
            return false;
        }
        if (!supportsFluids()) {
            return fluidResults.isEmpty();
        }
        List<FluidStack> simulated = outputFluidTanks.stream()
                .map(tank -> tank.getFluid().copy()).collect(java.util.stream.Collectors.toCollection(ArrayList::new));
        for (FluidStack result : fluidResults) {
            int remaining = result.getAmount();
            for (int index = 0; index < simulated.size() && remaining > 0; index++) {
                FluidStack stored = simulated.get(index);
                if (!stored.isEmpty() && FluidStack.isSameFluidSameComponents(stored, result)) {
                    int accepted = Math.min(remaining,
                            outputFluidTanks.get(index).getCapacity() - stored.getAmount());
                    stored.grow(accepted);
                    remaining -= accepted;
                }
            }
            for (int index = 0; index < simulated.size() && remaining > 0; index++) {
                if (simulated.get(index).isEmpty()) {
                    int accepted = Math.min(remaining, outputFluidTanks.get(index).getCapacity());
                    simulated.set(index, result.copyWithAmount(accepted));
                    remaining -= accepted;
                }
            }
            if (remaining > 0) {
                return false;
            }
        }
        return true;
    }

    private void insertFluidResults(List<FluidStack> results) {
        if (!supportsFluids()) {
            return;
        }
        for (FluidStack result : results) {
            FluidStack remainder = result.copy();
            for (IExtendedFluidTank tank : outputFluidTanks) {
                remainder = tank.insert(remainder, Action.EXECUTE, AutomationType.INTERNAL);
                if (remainder.isEmpty()) {
                    break;
                }
            }
        }
    }

    private void invalidatePlan() {
        for (LaneState lane : lanes) {
            lane.clear();
        }
        planDirty = true;
        schedulingNeeded = true;
        progress = 0;
        duration = DEFAULT_DURATION;
        activeLaneCount = 0;
        runningLaneCount = 0;
        energyStarved = false;
        stressStarved = false;
        stressStarveCause = StressStarveCause.NONE;
        resetEnergyUsage();
        if (getLevel() != null) {
            markForSave();
        }
    }

    private void onInputsChanged() {
        planDirty = true;
        schedulingNeeded = true;
        for (LaneState lane : lanes) {
            lane.repeatPlan = null;
            lane.repeatEligible = false;
        }
        Level level = getLevel();
        if (level != null) {
            lookupThrottle.inputChanged(level.getGameTime());
        }
    }

    private void resetEnergyUsage() {
        energyContainer.setEnergyPerTick(adjustedIdleEnergyUsage());
    }

    public boolean isFanModuleInstalled() {
        return moduleSlot.getStack().is(AllBlocks.ENCASED_FAN.asItem());
    }

    public boolean isConditionModuleInstalled() {
        return isFanModuleInstalled()
                || CreateSifterCompat.isSifterModule(moduleSlot.getStack());
    }

    public BasicInventorySlot getModuleSlot() {
        return moduleSlot;
    }

    public BasicInventorySlot getConditionSlot() {
        return conditionSlot;
    }

    public List<InputInventorySlot> getInputSlots() {
        return List.copyOf(inputSlots);
    }

    public List<IExtendedFluidTank> getInputFluidTanks() {
        return supportsFluids() ? List.copyOf(inputFluidTanks) : List.of();
    }

    public List<IExtendedFluidTank> getOutputFluidTanks() {
        return supportsFluids() ? List.copyOf(outputFluidTanks) : List.of();
    }

    public boolean supportsFluids() {
        return getBlockHolder() == ModBlocks.FLUID_MEKANICAL_FACTORY;
    }

    private int factoryStackLimit() {
        MekanicalFactoryTier tier = Attribute.get(getBlockHolder(), MekanicalFactoryTier.class);
        return tier == null ? MekanicalFactoryTier.SIMULATION.stackLimit() : tier.stackLimit();
    }

    /**
     * Mekanism's bounding blocks forward automation to the controller. The fluid
     * factory deliberately exposes the same configured capabilities from every
     * part of its 3 x 2 x 3 footprint, matching other large Mekanism machines.
     */
    @Nullable
    @Override
    public <T> T getOffsetCapabilityIfEnabled(BlockCapability<T, net.minecraft.core.Direction> capability,
                                              net.minecraft.core.Direction side,
                                              net.minecraft.core.Vec3i offset) {
        Level level = getLevel();
        return level == null ? null : level.getCapability(capability, getBlockPos(), side);
    }

    public MachineEnergyContainer<SimulationChamberBlockEntity> getEnergyContainer() {
        return energyContainer;
    }

    public int getParallelProcessCount() {
        return processCountFor(Attribute.get(getBlockHolder(), MekanicalFactoryTier.class));
    }

    static int processCountFor(@Nullable MekanicalFactoryTier tier) {
        return FactoryLanePolicy.processCount(tier == null ? 0 : tier.parallelProcessCount());
    }

    public int getActiveLaneCount() {
        return activeLaneCount;
    }

    public int getRunningLaneCount() {
        return runningLaneCount;
    }

    public boolean isOutputBlocked() {
        return lanes.stream().anyMatch(lane -> lane.status == LaneStatus.OUTPUT_BLOCKED);
    }

    public double getScaledProgress() {
        return duration <= 0 ? 0 : progress / (double) duration;
    }

    public boolean isEnergyStarved() {
        return energyStarved;
    }

    public boolean isStressStarved() {
        return stressStarved;
    }

    /** 应力不足的成因（客户端据此给出针对性提示）；无不足时为 {@link StressStarveCause#NONE}。 */
    public StressStarveCause stressStarveCause() {
        return stressStarveCause;
    }

    /** 并联开关当前状态。 */
    public boolean isStressParallel() {
        return parallel;
    }

    /**
     * 设置并联开关。仅供服务端调用（网络包处理器校验距离与方块类型后写入）。
     * <p>开关变化会重建组关系，因此立刻清空组锚点并等待下一次组解析收敛。</p>
     */
    public void setStressParallel(boolean parallel) {
        if (this.parallel == parallel) {
            return;
        }
        this.parallel = parallel;
        groupAnchor = null;
        groupSize = parallel ? 1 : 0;
        groupRecomputeTimer = 0;
        shaft.setGroupAnchor(null);
        markForSave();
        if (getLevel() != null) {
            // 开关改变组的连通性：两侧成员必须重新解析。
            sendUpdatePacket();
        }
    }

    /** 客户端可读的并联组内成员数（未开启并联时为 0，开启但独自一台时为 1）。 */
    public int clientGroupSize() {
        return syncedGroupSize;
    }

    /** 客户端可读的"组内是否至少有一台成员接入传动网络"。 */
    public boolean clientGroupHasNetwork() {
        return syncedGroupHasNetwork;
    }

    /** 客户端可读的整组应力需求（非锚点成员也显示这个值）。 */
    public long clientGroupDemandSu() {
        return syncedGroupDemand;
    }

    /** Stress this machine currently needs, in Create SU. */
    public long requiredStressSu() {
        if (!MekanicalConfig.stressRequirementEnabled()) {
            return 0;
        }
        MekanicalFactoryTier tier = Attribute.get(getBlockHolder(), MekanicalFactoryTier.class);
        int speedUpgrades = getComponent().getUpgrades(Upgrade.SPEED);
        int energyUpgrades = getComponent().getUpgrades(Upgrade.ENERGY);
        return StressDemand.scaledSu(StressDemand.baseSuForTier(tier),
                speedUpgrades, energyUpgrades);
    }

    /** Client-side mirror of the reached stress capacity, for the GUI readout. */
    public long clientStressSupplySu() {
        return syncedStressSupply;
    }

    /** Client-side mirror of the machine stress demand, for the GUI readout. */
    public long clientStressDemandSu() {
        return syncedStressDemand;
    }

    /** Client-side mirror of the coupled network's rotation speed, for the GUI readout. */
    public int clientStressRpm() {
        return syncedStressRpm;
    }

    @Override
    public void addContainerTrackers(MekanismContainer container) {
        super.addContainerTrackers(container);
        container.track(SyncableInt.create(() -> progress, value -> progress = value));
        container.track(SyncableInt.create(() -> duration, value -> duration = value));
        container.track(SyncableInt.create(() -> activeLaneCount, value -> activeLaneCount = value));
        container.track(SyncableInt.create(() -> runningLaneCount, value -> runningLaneCount = value));
        container.track(SyncableBoolean.create(() -> energyStarved, value -> energyStarved = value));
        container.track(SyncableBoolean.create(() -> stressStarved, value -> stressStarved = value));
        container.track(SyncableLong.create(() -> syncedStressDemand, value -> syncedStressDemand = value));
        container.track(SyncableLong.create(() -> syncedStressSupply, value -> syncedStressSupply = value));
        container.track(SyncableInt.create(() -> syncedStressRpm, value -> syncedStressRpm = value));
        container.track(SyncableInt.create(() -> stressStarveCause.ordinal(),
                value -> stressStarveCause = StressStarveCause.byOrdinal(value)));
        container.track(SyncableBoolean.create(() -> parallel, value -> parallel = value));
        container.track(SyncableInt.create(() -> syncedGroupSize, value -> syncedGroupSize = value));
        container.track(SyncableLong.create(() -> syncedGroupDemand, value -> syncedGroupDemand = value));
        container.track(SyncableBoolean.create(() -> syncedGroupHasNetwork,
                value -> syncedGroupHasNetwork = value));
        container.track(SyncableLong.create(energyContainer::getEnergyPerTick,
                energyContainer::setEnergyPerTick));
    }

    @Override
    public void recalculateUpgrades(Upgrade upgrade) {
        super.recalculateUpgrades(upgrade);
        if (upgrade != Upgrade.SPEED && upgrade != Upgrade.ENERGY) {
            return;
        }
        for (LaneState lane : lanes) {
            if (lane.plan == null) {
                continue;
            }
            if (upgrade == Upgrade.SPEED) {
                int oldDuration = lane.duration;
                int newDuration = adjustedDuration(lane.plan);
                lane.progress = oldDuration <= 0 ? 0 : Math.min(newDuration - 1,
                        (int) Math.floor(lane.progress * (double) newDuration / oldDuration));
                lane.duration = newDuration;
            }
            lane.energyPerTick = adjustedEnergy(lane.plan);
        }
        updateClientLaneState();
    }

    @Override
    public MachineShaft shaft() {
        return shaft;
    }

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        shaft.setLevel(level);
    }

    @Override
    public void setBlockState(BlockState state) {
        shaft.updateBlockState(state);
        super.setBlockState(state);
    }

    @Override
    public void onChunkUnloaded() {
        shaft.onChunkUnloaded();
        super.onChunkUnloaded();
    }

    @Override
    public void setRemoved() {
        shaft.setRemoved();
        super.setRemoved();
    }

    @Override
    public void clearRemoved() {
        super.clearRemoved();
        shaft.clearRemoved();
    }

    @Override
    protected void onUpdateClient() {
        super.onUpdateClient();
        shaft.tick();
    }

    @Override
    public CompoundTag getReducedUpdateTag(HolderLookup.Provider provider) {
        CompoundTag tag = super.getReducedUpdateTag(provider);
        shaft.saveToMachine(tag, provider, true);
        tag.putBoolean(PARALLEL_TAG, parallel);
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider provider) {
        super.handleUpdateTag(tag, provider);
        parallel = tag.getBoolean(PARALLEL_TAG);
        shaft.loadFromMachine(tag, provider, true);
    }

    @Override
    public void saveAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.saveAdditional(tag, provider);
        tag.putInt("Progress", progress);
        tag.putInt("Duration", duration);
        tag.putBoolean(PARALLEL_TAG, parallel);
        RecipeRoundRobinNbt.write(tag, roundRobinState);
        shaft.saveToMachine(tag, provider, false);
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.loadAdditional(tag, provider);
        RecipeRoundRobinNbt.read(tag, roundRobinState);
        parallel = tag.getBoolean(PARALLEL_TAG);
        shaft.loadFromMachine(tag, provider, false);
        // Active plans are deliberately ephemeral. Re-resolve after a reload so a
        // datapack recipe change can never finish an old operation.
        progress = 0;
        duration = DEFAULT_DURATION;
        lanes.clear();
        activeLaneCount = 0;
        runningLaneCount = 0;
        energyStarved = false;
        groupRecomputeTimer = 0;
        groupMembers = List.of();
        groupSize = 0;
        groupDemand = 0;
        groupAnchor = null;
        shaft.setGroupAnchor(null);
        planDirty = true;
        schedulingNeeded = true;
        lookupThrottle.clear();
        resetEnergyUsage();
    }

    @NotNull
    @Override
    public MachineUpgradeData getUpgradeData(HolderLookup.Provider provider) {
        List<IInventorySlot> storedInputs = new ArrayList<>(INPUT_COUNT + (supportsFluids() ? 3 : 2));
        storedInputs.add(moduleSlot);
        storedInputs.add(conditionSlot);
        storedInputs.addAll(inputSlots);
        if (supportsFluids()) {
            storedInputs.add(fluidContainerSlot);
        }
        List<IInventorySlot> storedOutputs = new ArrayList<>(outputSlots);
        List<IExtendedFluidTank> storedFluids = new ArrayList<>();
        if (supportsFluids()) {
            storedOutputs.add(fluidContainerOutputSlot);
            storedFluids.addAll(inputFluidTanks);
            storedFluids.addAll(outputFluidTanks);
        }
        return new SimulationChamberUpgradeData(provider, redstone, getControlType(), energyContainer,
                new int[]{progress}, energySlot, storedInputs, storedOutputs, storedFluids, getComponents(),
                parallel);
    }

    @Override
    public void parseUpgradeData(HolderLookup.Provider provider, @NotNull IUpgradeData upgradeData) {
        if (!(upgradeData instanceof SimulationChamberUpgradeData data)
                || data.inputSlotData.size() != INPUT_COUNT + (supportsFluids() ? 3 : 2)
                || data.outputSlotData.size() != OUTPUT_COUNT + (supportsFluids() ? 1 : 0)
                || data.fluids.size() != (supportsFluids()
                ? INPUT_FLUID_TANK_COUNT + OUTPUT_FLUID_TANK_COUNT : 0)) {
            super.parseUpgradeData(provider, upgradeData);
            return;
        }
        restoreCommonUpgradeData(provider, data);
        parallel = data.parallel;
        groupRecomputeTimer = 0;
        groupMembers = List.of();
        groupSize = 0;
        groupDemand = 0;
        groupAnchor = null;
        shaft.setGroupAnchor(null);
        if (supportsFluids()) {
            fluidContainerSlot.deserializeNBT(provider, data.inputSlotData.get(INPUT_COUNT + 2));
            fluidContainerOutputSlot.deserializeNBT(provider, data.outputSlotData.get(OUTPUT_COUNT));
            List<IExtendedFluidTank> allFluidTanks = new ArrayList<>(inputFluidTanks);
            allFluidTanks.addAll(outputFluidTanks);
            for (int index = 0; index < allFluidTanks.size(); index++) {
                allFluidTanks.get(index).setStackUnchecked(data.fluids.get(index).copy());
            }
            Level level = getLevel();
            if (level != null && !level.isClientSide()) {
                level.playSound(null, getBlockPos(), MekanismSounds.HYDRAULIC.get(),
                        SoundSource.BLOCKS, 0.8F, 1.0F);
            }
        }
    }

    private void restoreCommonUpgradeData(HolderLookup.Provider provider, SimulationChamberUpgradeData data) {
        redstone = data.redstone;
        setControlType(data.controlType);
        energyContainer.setEnergy(data.storedEnergy);
        energySlot.deserializeNBT(provider, data.energySlotData);
        moduleSlot.deserializeNBT(provider, data.inputSlotData.get(0));
        conditionSlot.deserializeNBT(provider, data.inputSlotData.get(1));
        for (int index = 0; index < INPUT_COUNT; index++) {
            inputSlots.get(index).deserializeNBT(provider, data.inputSlotData.get(index + 2));
        }
        for (int index = 0; index < OUTPUT_COUNT; index++) {
            outputSlots.get(index).deserializeNBT(provider, data.outputSlotData.get(index));
        }
        for (ITileComponent component : getComponents()) {
            component.read(data.components, provider);
        }
        progress = 0;
        duration = DEFAULT_DURATION;
        lanes.clear();
        activeLaneCount = 0;
        runningLaneCount = 0;
        energyStarved = false;
        planDirty = true;
        schedulingNeeded = true;
        lookupThrottle.clear();
        resetEnergyUsage();
    }

    private record InputReservation(List<BasicInventorySlot> items,
                                    List<IExtendedFluidTank> fluids) {
        private boolean reserve(ExecutionPlan plan) {
            if (!plan.stillValid(items, fluids)) {
                return false;
            }
            plan.consume(items, fluids);
            return true;
        }
    }

    /**
     * Simulates all lanes that can finish during this tick. A failed lane does
     * not mutate the reservation, so a later lane producing a different item
     * can still finish instead of being stalled behind it.
     */
    private final class OutputReservation {
        private StackedOutputCapacity<OutputItemKey> items;
        private List<FluidStack> fluids;

        private OutputReservation() {
            items = outputCapacitySnapshot();
            fluids = supportsFluids() ? outputFluidTanks.stream()
                    .map(tank -> tank.getFluid().copy())
                    .collect(java.util.stream.Collectors.toCollection(ArrayList::new))
                    : List.of();
        }

        private boolean reserve(List<ItemStack> itemResults, List<FluidStack> fluidResults) {
            StackedOutputCapacity<OutputItemKey> itemCopy = items.copy();
            List<StackedOutputCapacity.Stack<OutputItemKey>> describedResults = itemResults.stream()
                    .map(result -> describeOutput(result, factoryStackLimit()))
                    .toList();
            if (!itemCopy.tryReserve(describedResults)) {
                return false;
            }
            if (!supportsFluids() && !fluidResults.isEmpty()) {
                return false;
            }
            List<FluidStack> fluidCopy = fluids.stream().map(FluidStack::copy)
                    .collect(java.util.stream.Collectors.toCollection(ArrayList::new));
            for (FluidStack result : fluidResults) {
                int remaining = result.getAmount();
                for (int index = 0; index < fluidCopy.size() && remaining > 0; index++) {
                    FluidStack stored = fluidCopy.get(index);
                    if (!stored.isEmpty() && FluidStack.isSameFluidSameComponents(stored, result)) {
                        int accepted = Math.min(remaining,
                                outputFluidTanks.get(index).getCapacity() - stored.getAmount());
                        stored.grow(accepted);
                        remaining -= accepted;
                    }
                }
                for (int index = 0; index < fluidCopy.size() && remaining > 0; index++) {
                    if (fluidCopy.get(index).isEmpty()) {
                        int accepted = Math.min(remaining,
                                outputFluidTanks.get(index).getCapacity());
                        fluidCopy.set(index, result.copyWithAmount(accepted));
                        remaining -= accepted;
                    }
                }
                if (remaining > 0) {
                    return false;
                }
            }
            items = itemCopy;
            fluids = fluidCopy;
            return true;
        }

        private List<ItemStack> itemStacks() {
            return items.snapshot().stream()
                    .map(stack -> stack.count() == 0 ? ItemStack.EMPTY
                            : stack.key().stack(stack.count()))
                    .toList();
        }
    }

    private static final class OutputItemKey {
        private final ItemStack exemplar;
        private final int hash;

        private OutputItemKey(ItemStack exemplar) {
            this.exemplar = exemplar.copyWithCount(1);
            hash = ItemStack.hashItemAndComponents(this.exemplar);
        }

        private ItemStack stack(int count) {
            return exemplar.copyWithCount(count);
        }

        @Override
        public boolean equals(Object other) {
            return this == other || other instanceof OutputItemKey key
                    && ItemStack.isSameItemSameComponents(exemplar, key.exemplar);
        }

        @Override
        public int hashCode() {
            return hash;
        }
    }

    private enum LaneStatus {
        IDLE,
        RUNNING,
        OUTPUT_BLOCKED,
        ENERGY_STARVED,
        STRESS_STARVED
    }

    private static final class LaneState {
        @Nullable
        private ExecutionPlan plan;
        @Nullable
        private ExecutionPlan repeatPlan;
        @Nullable
        private ExecutionPlan completionPlan;
        private boolean repeatEligible;
        private int progress;
        private double rotationCarry;
        private int duration = DEFAULT_DURATION;
        private long energyPerTick = BASE_ENERGY_USAGE;
        private LaneStatus status = LaneStatus.IDLE;

        private void start(ExecutionPlan plan, int duration, long energyPerTick) {
            this.plan = plan;
            this.completionPlan = null;
            this.progress = 0;
            this.rotationCarry = 0;
            this.duration = duration;
            this.energyPerTick = energyPerTick;
            this.status = LaneStatus.RUNNING;
        }

        private void complete(ExecutionPlan completed) {
            clearActive();
            repeatPlan = completed;
            repeatEligible = true;
        }

        private void clear() {
            clearActive();
            repeatPlan = null;
            repeatEligible = false;
        }

        private void clearActive() {
            plan = null;
            completionPlan = null;
            progress = 0;
            rotationCarry = 0;
            duration = DEFAULT_DURATION;
            energyPerTick = BASE_ENERGY_USAGE;
            status = LaneStatus.IDLE;
        }
    }

    private boolean isSupportedModule(ItemStack stack) {
        boolean common = stack.is(AllBlocks.DEPLOYER.asItem())
                || stack.is(AllBlocks.MECHANICAL_SAW.asItem())
                || stack.is(AllBlocks.MECHANICAL_PRESS.asItem())
                || stack.is(AllBlocks.MILLSTONE.asItem())
                || stack.is(AllBlocks.CRUSHING_WHEEL.asItem())
                || stack.is(AllBlocks.ENCASED_FAN.asItem())
                || stack.is(AllBlocks.MECHANICAL_CRAFTER.asItem());
        boolean builtIn = common || supportsFluids() && (stack.is(AllBlocks.MECHANICAL_MIXER.asItem())
                || stack.is(AllBlocks.SPOUT.asItem())
                || stack.is(AllBlocks.ITEM_DRAIN.asItem()));
        Level level = getLevel();
        return builtIn || level != null
                && SimulationRecipeResolver.isSupportedModule(level, stack, supportsFluids());
    }

}
