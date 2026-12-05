package io.github.langqi99.mekanicalcreate.content;

import io.github.langqi99.mekanicalcreate.registry.ModBlocks;
import java.util.List;
import mekanism.api.energy.IEnergyContainer;
import mekanism.api.fluid.IExtendedFluidTank;
import mekanism.api.inventory.IInventorySlot;
import mekanism.common.inventory.slot.InputInventorySlot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** 应力接口的方块实体：持有自己的轴，只负责把整结构需求报给这台轴所在的网络。 */
public final class MekanicalStressInterfaceBlockEntity extends MekanicalFactoryBlockEntity implements KineticMachine {
    private final MachineShaft shaft = new MachineShaft(this);

    public MekanicalStressInterfaceBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.MEKANICAL_FACTORY_STRESS_INTERFACE, pos, state);
        delaySupplier = NO_DELAY;
    }

    public IEnergyContainer getEnergyContainer() {
        return getMultiblock().getEnergyContainer();
    }

    public List<InputInventorySlot> getInputSlots() {
        return getMultiblock().getInputSlots();
    }

    public List<IInventorySlot> getCatalystSlots() {
        return getMultiblock().getCatalystSlots();
    }

    public List<IInventorySlot> getOutputSlots() {
        return getMultiblock().getOutputSlotsForPort();
    }

    public List<IExtendedFluidTank> getInputFluidTanks() {
        return getMultiblock().getInputFluidTanks();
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
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider provider) {
        super.handleUpdateTag(tag, provider);
        shaft.loadFromMachine(tag, provider, true);
    }

    @Override
    protected boolean onUpdateServer() {
        shaft.tick();
        boolean needsPacket = super.onUpdateServer();
        if (!getMultiblock().isFormed()) {
            shaft.setDemand(0);
        }
        return needsPacket;
    }

    @Override
    public void saveAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.saveAdditional(tag, provider);
        shaft.saveToMachine(tag, provider, false);
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.loadAdditional(tag, provider);
        shaft.loadFromMachine(tag, provider, false);
    }
}