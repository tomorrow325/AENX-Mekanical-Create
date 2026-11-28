package io.github.langqi99.mekanicalcreate.content;

import mekanism.common.block.attribute.Attribute;
import mekanism.common.block.prefab.BlockTile;
import mekanism.common.content.blocktype.BlockTypeTile;
import mekanism.common.tile.base.TileEntityMekanism;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

import java.util.function.UnaryOperator;

public class BlockMekanicalMachine<TILE extends TileEntityMekanism, TYPE extends BlockTypeTile<TILE>>
        extends BlockTile<TILE, TYPE> implements KineticMachineBlock {

    /** 应力输入面（相对正面），正面锁定；NONE 表示未耦合任何面。 */
    public static final EnumProperty<StressSocket> SOCKET = EnumProperty.create("socket", StressSocket.class);

    public BlockMekanicalMachine(TYPE type, UnaryOperator<BlockBehaviour.Properties> properties) {
        super(type, properties);
        registerDefaultState(defaultBlockState().setValue(SOCKET, StressSocket.DEFAULT));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(SOCKET);
    }

    @Nullable
    @Override
    public Direction shaftFace(BlockState state) {
        return state.getValue(SOCKET).absolute(Attribute.getFacing(state));
    }

    /** 严格单面：4 级通用动力工厂不再与对面耦合。 */
    @Override
    public boolean hasOppositeShaft() {
        return false;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                               Player player, InteractionHand hand, BlockHitResult hit) {
        ItemInteractionResult placement = MachineShaftPlacement.tryPlace(stack, state, level, pos, player, hand, hit);
        return placement != null ? placement : super.useItemOn(stack, state, level, pos, player, hand, hit);
    }
}
