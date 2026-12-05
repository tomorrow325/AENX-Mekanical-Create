package io.github.langqi99.mekanicalcreate.content;

import mekanism.common.block.attribute.Attribute;
import mekanism.common.block.prefab.BlockBasicMultiblock;
import mekanism.common.content.blocktype.BlockTypeTile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * 应力接口：可替代任意一块结构方块参与多方块成形，成形后是该结构唯一的应力输入路径。
 * <p>朝向（{@code FACING}，水平四向）决定贴轴面；外观用端口贴图以便与普通结构方块区分。</p>
 */
public final class BlockMekanicalStressInterface
        extends BlockBasicMultiblock<MekanicalStressInterfaceBlockEntity>
        implements KineticMachineBlock {

    public BlockMekanicalStressInterface(BlockTypeTile<MekanicalStressInterfaceBlockEntity> type) {
        super(type, properties -> properties.mapColor(MapColor.METAL));
    }

    @Override
    @Nullable
    public Direction shaftFace(BlockState state) {
        return Attribute.getFacing(state);
    }

    /** 结构方块一切换朝向即断开旧轴；接口不保留对面耦合。 */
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