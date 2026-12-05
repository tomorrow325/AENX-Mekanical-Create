package io.github.langqi99.mekanicalcreate.content;

import mekanism.common.block.prefab.BlockBasicMultiblock;
import mekanism.common.content.blocktype.BlockTypeTile;
import net.minecraft.world.level.material.MapColor;

/**
 * 多方块流体通用动力工厂的控制器。
 * <p>控制器不再作为 Create 传动网络成员：结构只能经 {@link BlockMekanicalStressInterface} 取能，
 * 因此这里刻意不实现 {@link KineticMachineBlock}，任一朝向面都不提供轴座。</p>
 */
public final class BlockMekanicalFactoryController
        extends BlockBasicMultiblock<MekanicalFactoryControllerBlockEntity> {

    public BlockMekanicalFactoryController(BlockTypeTile<MekanicalFactoryControllerBlockEntity> type) {
        super(type, properties -> properties.mapColor(MapColor.METAL));
    }
}