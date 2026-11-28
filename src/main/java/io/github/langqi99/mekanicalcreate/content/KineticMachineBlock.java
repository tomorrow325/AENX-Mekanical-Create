package io.github.langqi99.mekanicalcreate.content;

import com.simibubi.create.content.kinetics.base.IRotate;
import mekanism.common.block.attribute.Attribute;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public interface KineticMachineBlock extends IRotate {
    /**
     * 应力输入面的绝对方向；机器未配置输入面（SOCKET=NONE）时为 null。
     * 默认实现返回朝向的顺时针面（多方块控制器等保持原有行为）。
     */
    @Nullable
    Direction shaftFace(BlockState state);

    /** 对面是否同时耦合。4 级通用动力工厂覆写为 false，实现严格单面。 */
    default boolean hasOppositeShaft() {
        return true;
    }

    @Override
    default Direction.Axis getRotationAxis(BlockState state) {
        Direction face = shaftFace(state);
        return face != null ? face.getAxis() : Attribute.getFacing(state).getAxis();
    }

    @Override
    default boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction side) {
        Direction face = shaftFace(state);
        if (face == null) {
            return false;
        }
        return side == face || hasOppositeShaft() && side == face.getOpposite();
    }
}
