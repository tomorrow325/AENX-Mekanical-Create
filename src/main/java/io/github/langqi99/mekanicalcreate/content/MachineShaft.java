package io.github.langqi99.mekanicalcreate.content;

import com.simibubi.create.content.kinetics.KineticNetwork;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.utility.CreateLang;
import io.github.langqi99.mekanicalcreate.MekanicalConfig;
import mekanism.common.tile.base.TileEntityMekanism;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** A Create network member at the machine's position. The level stores and saves the Mekanism tile. */
public final class MachineShaft extends KineticBlockEntity {
    private static final String SHAFT_TAG = "MekanicalShaft";
    private static final String DEMAND_TAG = "Demand";
    private final TileEntityMekanism machine;
    private long demand;
    private boolean changingConnections;
    /**
     * 并联组内唯一的入网轴（非锚点成员指向锚点机的轴；锚点与单机为 null）。
     * 非锚点自身不向任何网络计费，运行状态与效率全部读这一根轴。
     */
    @Nullable
    private MachineShaft groupAnchor;

    public MachineShaft(TileEntityMekanism machine) {
        super(machine.getType(), machine.getBlockPos(), machine.getBlockState());
        this.machine = machine;
    }

    /** Used only at Create's kinetic lookups. Other callers still see the Mekanism tile. */
    public static BlockEntity resolve(BlockEntity blockEntity) {
        if (blockEntity instanceof KineticMachine machine) {
            MachineShaft shaft = machine.shaft();
            if (!shaft.isRemoved() && !shaft.changingConnections) {
                return shaft;
            }
        }
        return blockEntity;
    }

    public void updateBlockState(BlockState state) {
        BlockState previous = getBlockState();
        if (level != null && !level.isClientSide
                && previous.getBlock() instanceof KineticMachineBlock block
                && !java.util.Objects.equals(block.shaftFace(previous), block.shaftFace(state))) {
            changingConnections = true;
            try {
                detachKinetics();
                removeSource();
            } finally {
                changingConnections = false;
            }
            updateSpeed = true;
            sendData();
        }
        setBlockState(state);
    }

    @Override
    public void remove() {
        if (hasLevel()) {
            super.remove();
        }
    }

    @Override
    public void setChanged() {
        machine.markForSave();
    }

    @Override
    public float calculateStressApplied() {
        // Create stores impact per RPM. The machine's recipe demand is expressed in total SU.
        float rpm = Math.abs(getTheoreticalSpeed());
        lastStressApplied = rpm == 0 ? 0 : demand / rpm;
        return lastStressApplied;
    }

    @Override
    public void setSpeed(float speed) {
        float oldSpeed = getTheoreticalSpeed();
        super.setSpeed(speed);
        if (level != null && !level.isClientSide && hasNetwork() && Math.abs(speed) != Math.abs(oldSpeed)) {
            // Source propagation may be in progress. Let Create sync the network after it finishes.
            getOrCreateNetwork().members.replace(this, calculateStressApplied());
            networkDirty = true;
        }
    }

    public void setDemand(long demand) {
        if (this.demand == demand) {
            return;
        }
        this.demand = demand;
        if (hasNetwork()) {
            KineticNetwork network = getOrCreateNetwork();
            if (network.members.containsKey(this)) {
                network.updateStressFor(this, calculateStressApplied());
            }
        }
        notifyUpdate();
    }

    /**
     * 并联组模式下上报需求：只有锚点机把自己的轴挂进 Create 网络并报整组需求，
     * 非锚点机一律报 0，从而避免同一批负载被重复计费。
     */
    public void reportInGroup(long groupDemand, boolean anchor) {
        setDemand(anchor ? groupDemand : 0L);
    }

    /** 非锚点成员指向组内锚点机的轴；锚点或单机为 null。 */
    public void setGroupAnchor(@Nullable MachineShaft anchor) {
        if (groupAnchor == anchor) {
            return;
        }
        groupAnchor = anchor;
        notifyUpdate();
    }

    @Nullable
    public MachineShaft groupAnchor() {
        return groupAnchor;
    }

    /** 当前生效的轴：非锚点成员读锚点的轴，其余读自身。 */
    private MachineShaft effective() {
        return groupAnchor == null ? this : groupAnchor;
    }

    /** 当前应力需求（SU）。客户端经方块实体的更新标签同步。 */
    public long demand() {
        return demand;
    }

    public boolean canRun() {
        if (!MekanicalConfig.stressRequirementEnabled()) {
            return true;
        }
        MachineShaft source = effective();
        return source.hasNetwork() && source.getSpeed() != 0;
    }

    public long supplySu() {
        MachineShaft source = effective();
        return source.hasNetwork() ? (long) source.capacity : 0L;
    }

    public double workRate() {
        if (!MekanicalConfig.stressRequirementEnabled()) {
            return 1.0;
        }
        MachineShaft source = effective();
        double rate = StressDemand.speedFactor(source.getSpeed());
        return source.stress > 0 && source.capacity >= source.stress * 1.5D ? rate * 2.0 : rate;
    }

    /** 组内共享的工作转速（RPM），非锚点成员取锚点的网络转速。 */
    public float groupSpeed() {
        return effective().getSpeed();
    }

    /** 组内共享的工作转速绝对值，用于锚点选举与界面读数。 */
    public double groupRpm() {
        return Math.abs(effective().getTheoreticalSpeed());
    }

    /** 自身轴的转速绝对值（不看组锚点），锚点选举用。 */
    public double ownRpm() {
        return Math.abs(getTheoreticalSpeed());
    }

    /** 自身轴的网络容量（SU），锚点选举用。 */
    public long ownCapacitySu() {
        return hasNetwork() ? (long) capacity : 0L;
    }

    /** 组内共享的网络应力容量（SU），用于锚点选举与界面读数。 */
    public long networkCapacitySu() {
        MachineShaft source = effective();
        return source.hasNetwork() ? (long) source.capacity : 0L;
    }

    /** 组内共享的网络是否转动。 */
    public boolean groupHasRotation() {
        MachineShaft source = effective();
        return source.hasNetwork() && source.getSpeed() != 0;
    }

    /** 组内是否至少有一台成员接入了传动网络。 */
    public boolean groupHasNetwork() {
        return effective().hasNetwork();
    }

    @Override
    public boolean addToTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        if (super.addToTooltip(tooltip, isPlayerSneaking)) {
            return true;
        }
        if (demand <= 0 || getTheoreticalSpeed() != 0) {
            return false;
        }
        CreateLang.builder().add(Component.translatable("gui.aenx_mekanical_create.shaft.no_rotation", demand))
                .style(ChatFormatting.GOLD).forGoggles(tooltip);
        return true;
    }

    public void saveToMachine(CompoundTag tag, HolderLookup.Provider provider, boolean clientPacket) {
        CompoundTag shaftTag = new CompoundTag();
        write(shaftTag, provider, clientPacket);
        tag.put(SHAFT_TAG, shaftTag);
    }

    public void loadFromMachine(CompoundTag tag, HolderLookup.Provider provider, boolean clientPacket) {
        if (tag.contains(SHAFT_TAG)) {
            read(tag.getCompound(SHAFT_TAG), provider, clientPacket);
        }
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider provider, boolean clientPacket) {
        super.write(tag, provider, clientPacket);
        tag.putLong(DEMAND_TAG, demand);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider provider, boolean clientPacket) {
        demand = tag.getLong(DEMAND_TAG);
        super.read(tag, provider, clientPacket);
    }
}
