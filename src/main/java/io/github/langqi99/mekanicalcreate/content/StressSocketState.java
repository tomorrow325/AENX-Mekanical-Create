package io.github.langqi99.mekanicalcreate.content;

import java.util.List;
import mekanism.common.block.attribute.AttributeState;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

public final class StressSocketState implements AttributeState {
    @Override
    public BlockState copyStateData(BlockState source, BlockState target) {
        if (source.hasProperty(BlockMekanicalMachine.SOCKET)
                && target.hasProperty(BlockMekanicalMachine.SOCKET)) {
            return target.setValue(BlockMekanicalMachine.SOCKET,
                    source.getValue(BlockMekanicalMachine.SOCKET));
        }
        return target;
    }

    @Override
    public void fillBlockStateContainer(Block block, List<Property<?>> properties) {
        properties.add(BlockMekanicalMachine.SOCKET);
    }
}
