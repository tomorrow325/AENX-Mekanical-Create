package io.github.langqi99.mekanicalcreate.gametest;

import io.github.langqi99.mekanicalcreate.MekanicalCreate;
import io.github.langqi99.mekanicalcreate.content.BlockMekanicalMachine;
import io.github.langqi99.mekanicalcreate.content.SimulationChamberBlockEntity;
import io.github.langqi99.mekanicalcreate.content.StressSocket;
import io.github.langqi99.mekanicalcreate.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** 应力输入面（SOCKET）的耦合语义：默认值、严格单面、切面重传播与脱离。 */
@GameTestHolder(MekanicalCreate.MOD_ID)
@PrefixGameTestTemplate(false)
public final class StressSocketGameTests {
    private StressSocketGameTests() {
    }

    private static BlockMekanicalMachine machineBlock(GameTestHelper helper, BlockPos pos) {
        return (BlockMekanicalMachine) helper.getBlockState(pos).getBlock();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void stressSocketDefaultsToRight(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, ModBlocks.SIMULATION_CHAMBER.get());
        helper.runAfterDelay(2, () -> {
            BlockState state = helper.getBlockState(pos);
            helper.assertTrue(state.getValue(BlockMekanicalMachine.SOCKET) == StressSocket.RIGHT,
                    "default socket should be RIGHT");
            BlockMekanicalMachine block = machineBlock(helper, pos);
            BlockPos absolute = helper.absolutePos(pos);
            helper.assertTrue(block.hasShaftTowards(helper.getLevel(), absolute, state, Direction.EAST),
                    "default socket couples the clockwise face");
            helper.assertTrue(!block.hasShaftTowards(helper.getLevel(), absolute, state, Direction.WEST),
                    "opposite face must not couple (strict single face)");
            helper.assertTrue(!block.hasShaftTowards(helper.getLevel(), absolute, state, Direction.UP),
                    "side faces must not couple");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void switchingSocketRepropagates(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, ModBlocks.SIMULATION_CHAMBER.get());
        helper.runAfterDelay(2, () -> {
            helper.setBlock(pos, helper.getBlockState(pos).setValue(BlockMekanicalMachine.SOCKET, StressSocket.LEFT));
            helper.runAfterDelay(2, () -> {
                helper.assertTrue(helper.getBlockEntity(pos) instanceof SimulationChamberBlockEntity,
                        "block entity must survive a socket switch");
                BlockState state = helper.getBlockState(pos);
                BlockMekanicalMachine block = machineBlock(helper, pos);
                helper.assertTrue(state.getValue(BlockMekanicalMachine.SOCKET) == StressSocket.LEFT,
                        "socket switch did not persist");
                helper.assertTrue(block.hasShaftTowards(helper.getLevel(), helper.absolutePos(pos), state, Direction.WEST),
                        "left face must couple after switching");
                helper.assertTrue(!block.hasShaftTowards(helper.getLevel(), helper.absolutePos(pos), state, Direction.EAST),
                        "right face must not couple after switching to left");
                helper.succeed();
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void noneSocketDetachesEverywhere(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, ModBlocks.SIMULATION_CHAMBER.get());
        helper.runAfterDelay(2, () -> {
            helper.setBlock(pos, helper.getBlockState(pos).setValue(BlockMekanicalMachine.SOCKET, StressSocket.NONE));
            helper.runAfterDelay(2, () -> {
                SimulationChamberBlockEntity machine = helper.getBlockEntity(pos);
                BlockState state = helper.getBlockState(pos);
                BlockMekanicalMachine block = machineBlock(helper, pos);
                helper.assertTrue(block.shaftFace(state) == null, "NONE socket must expose no shaft face");
                for (Direction side : Direction.values()) {
                    helper.assertTrue(!block.hasShaftTowards(helper.getLevel(), helper.absolutePos(pos), state, side),
                            "NONE socket must not couple " + side);
                }
                helper.assertTrue(!machine.shaft().canRun(),
                        "machine without a socket must not run (stress gate)");
                helper.assertTrue(!machine.isStressStarved(),
                        "no work means no shortage warning");
                helper.succeed();
            });
        });
    }
}
