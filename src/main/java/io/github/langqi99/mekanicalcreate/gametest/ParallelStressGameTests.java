package io.github.langqi99.mekanicalcreate.gametest;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import io.github.langqi99.mekanicalcreate.MekanicalCreate;
import io.github.langqi99.mekanicalcreate.content.BlockMekanicalMachine;
import io.github.langqi99.mekanicalcreate.content.MekanicalStressInterfaceBlockEntity;
import io.github.langqi99.mekanicalcreate.content.ParallelStressGroup;
import io.github.langqi99.mekanicalcreate.content.SimulationChamberBlockEntity;
import io.github.langqi99.mekanicalcreate.content.StressSocket;
import io.github.langqi99.mekanicalcreate.content.StressSourceElection;
import io.github.langqi99.mekanicalcreate.registry.ModBlocks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(MekanicalCreate.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ParallelStressGameTests {
    private ParallelStressGameTests() {
    }

    @GameTest(template = "empty", timeoutTicks = 160)
    public static void parallelGroupElectsAndTransfersItsAnchor(GameTestHelper helper) {
        BlockPos leftPos = new BlockPos(1, 1, 1);
        BlockPos rightPos = leftPos.east();
        BlockPos leftMotorPos = leftPos.west();
        BlockPos rightMotorPos = rightPos.east();
        var leftState = ModBlocks.SIMULATION_CHAMBER.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)
                .setValue(BlockMekanicalMachine.SOCKET, StressSocket.LEFT);
        var rightState = ModBlocks.SIMULATION_CHAMBER.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)
                .setValue(BlockMekanicalMachine.SOCKET, StressSocket.RIGHT);
        helper.setBlock(leftPos, leftState);
        helper.setBlock(rightPos, rightState);
        helper.setBlock(leftMotorPos, AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.EAST));
        helper.setBlock(rightMotorPos, AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.WEST));

        SimulationChamberBlockEntity left = helper.getBlockEntity(leftPos);
        SimulationChamberBlockEntity right = helper.getBlockEntity(rightPos);
        left.setStressParallel(true);
        right.setStressParallel(true);
        prepareMilling(left);
        prepareMilling(right);
        CreativeMotorBlockEntity leftMotor = helper.getBlockEntity(leftMotorPos);
        CreativeMotorBlockEntity rightMotor = helper.getBlockEntity(rightMotorPos);
        leftMotor.generatedSpeed.setValue(16);
        rightMotor.generatedSpeed.setValue(64);

        helper.startSequence()
                .thenWaitUntil(() -> {
                    helper.assertTrue(left.getScaledProgress() > 0 && right.getScaledProgress() > 0,
                            "both parallel machines must process from the faster member's network");
                    helper.assertTrue(right.shaft().groupAnchor() == left.shaft()
                                    || left.shaft().groupAnchor() == right.shaft(),
                            "all group members must share one elected anchor");
                    helper.assertTrue(Math.abs(right.shaft().groupSpeed()) == 64
                                || Math.abs(left.shaft().groupSpeed()) == 64,
                            "the 64 RPM member must win: leftOwn=" + left.shaft().ownRpm()
                                    + ", rightOwn=" + right.shaft().ownRpm()
                                    + ", leftGroup=" + left.shaft().groupSpeed()
                                    + ", rightGroup=" + right.shaft().groupSpeed()
                                    + ", rightMotorGenerated=" + rightMotor.getGeneratedSpeed());
                    helper.assertTrue(rightMotor.getOrCreateNetwork().calculateStress() == 512,
                            "the elected network must report both 256 SU machine demands exactly once");
                })
                .thenExecute(() -> helper.setBlock(rightMotorPos, net.minecraft.world.level.block.Blocks.AIR))
                .thenWaitUntil(() -> {
                    helper.assertTrue(left.shaft().groupAnchor() == null
                                    && right.shaft().groupAnchor() == left.shaft(),
                            "the remaining network member must take over as anchor");
                    helper.assertTrue(leftMotor.getOrCreateNetwork().calculateStress() == 512,
                            "anchor transfer must not duplicate or drop group demand");
                    helper.assertTrue(left.getScaledProgress() > 0 && right.getScaledProgress() > 0,
                            "both members must keep processing after anchor transfer");
                })
                .thenExecute(() -> leftMotor.getOrCreateNetwork().updateCapacityFor(leftMotor, 0))
                .thenWaitUntil(() -> {
                    helper.assertTrue(left.isStressStarved() && right.isStressStarved(),
                            "all parallel members must stop when the anchor network stops");
                    helper.assertTrue(left.stressStarveCause() == right.stressStarveCause()
                                    && left.stressStarveCause()
                                    == io.github.langqi99.mekanicalcreate.content.StressStarveCause.NO_ROTATION,
                            "all parallel members must display the same starvation cause");
                })
                .thenSucceed();
    }

    private static void prepareMilling(SimulationChamberBlockEntity machine) {
        machine.getModuleSlot().setStack(AllBlocks.MILLSTONE.asStack());
        machine.getInputSlots().getFirst().setStack(new net.minecraft.world.item.ItemStack(
                net.minecraft.world.item.Items.WHEAT, 16));
        machine.getEnergyContainer().setEnergy(50_000);
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void stressInterfaceCouplesOnFacingSide(GameTestHelper helper) {
        BlockPos interfacePos = new BlockPos(2, 1, 2);
        BlockPos motorPos = interfacePos.north();
        helper.setBlock(motorPos, AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.SOUTH));
        helper.setBlock(interfacePos, ModBlocks.MEKANICAL_FACTORY_STRESS_INTERFACE.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
        helper.runAfterDelay(10, () -> {
            MekanicalStressInterfaceBlockEntity stressInterface = helper.getBlockEntity(interfacePos);
            helper.assertTrue(stressInterface.shaft().hasNetwork()
                            && stressInterface.shaft().canRun(),
                    "the stress interface must couple to a rotating shaft on its facing side");
            var block = ModBlocks.MEKANICAL_FACTORY_STRESS_INTERFACE.get();
            var state = helper.getBlockState(interfacePos);
            BlockPos absolute = helper.absolutePos(interfacePos);
            helper.assertTrue(block.hasShaftTowards(helper.getLevel(), absolute, state, Direction.NORTH),
                    "the interface facing side must accept a shaft");
            helper.assertTrue(!block.hasShaftTowards(helper.getLevel(), absolute, state, Direction.SOUTH),
                    "the interface opposite side must not accept a shaft");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void stressSourceElectionUsesSpeedCapacityAndCoordinates(GameTestHelper helper) {
        StressSourceElection.Candidate slow = new StressSourceElection.Candidate(
                new BlockPos(1, 1, 1), 32, 16_384);
        StressSourceElection.Candidate fast = new StressSourceElection.Candidate(
                new BlockPos(2, 1, 1), -64, 256);
        helper.assertTrue(StressSourceElection.elect(List.of(slow, fast)).orElseThrow() == fast,
                "absolute rpm must be the first election key");

        StressSourceElection.Candidate small = new StressSourceElection.Candidate(
                new BlockPos(1, 1, 1), 32, 256);
        StressSourceElection.Candidate large = new StressSourceElection.Candidate(
                new BlockPos(2, 1, 1), -32, 1_024);
        helper.assertTrue(StressSourceElection.elect(List.of(small, large)).orElseThrow() == large,
                "network capacity must break equal-speed ties");

        StressSourceElection.Candidate later = new StressSourceElection.Candidate(
                new BlockPos(3, 1, 1), 64, 1_024);
        StressSourceElection.Candidate earlier = new StressSourceElection.Candidate(
                new BlockPos(1, 1, 1), -64, 1_024);
        helper.assertTrue(StressSourceElection.elect(List.of(later, earlier)).orElseThrow() == earlier
                        && StressSourceElection.elect(List.of(earlier, later)).orElseThrow() == earlier,
                "coordinates must provide a stable final tie-break");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void parallelGroupStopsAtDisabledMember(GameTestHelper helper) {
        BlockPos leftPos = new BlockPos(1, 1, 1);
        BlockPos middlePos = leftPos.east();
        BlockPos rightPos = middlePos.east();
        helper.setBlock(leftPos, ModBlocks.SIMULATION_CHAMBER.get());
        helper.setBlock(middlePos, ModBlocks.SIMULATION_CHAMBER.get());
        helper.setBlock(rightPos, ModBlocks.SIMULATION_CHAMBER.get());

        helper.runAfterDelay(2, () -> {
            SimulationChamberBlockEntity left = helper.getBlockEntity(leftPos);
            SimulationChamberBlockEntity middle = helper.getBlockEntity(middlePos);
            SimulationChamberBlockEntity right = helper.getBlockEntity(rightPos);
            left.setStressParallel(true);
            middle.setStressParallel(true);
            right.setStressParallel(true);
            helper.assertValueEqual(ParallelStressGroup.collect(helper.getLevel(),
                    helper.absolutePos(leftPos)).size(), 3,
                    "three adjacent enabled machines must form one group");

            middle.setStressParallel(false);
            List<SimulationChamberBlockEntity> leftGroup = ParallelStressGroup.collect(helper.getLevel(),
                    helper.absolutePos(leftPos));
            List<SimulationChamberBlockEntity> rightGroup = ParallelStressGroup.collect(helper.getLevel(),
                    helper.absolutePos(rightPos));
            helper.assertValueEqual(leftGroup.size(), 1,
                    "disabling the middle machine must disconnect the left member");
            helper.assertValueEqual(rightGroup.size(), 1,
                    "disabling the middle machine must disconnect the right member");
            helper.assertTrue(leftGroup.getFirst() == left && rightGroup.getFirst() == right,
                    "each side must remain a separate one-machine group");
            helper.assertTrue(!middle.isStressParallel(), "the disabled member must remain disabled");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void parallelSwitchPersistsInMachineNbt(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, ModBlocks.SIMULATION_CHAMBER.get());
        helper.runAfterDelay(2, () -> {
            SimulationChamberBlockEntity machine = helper.getBlockEntity(pos);
            machine.setStressParallel(true);
            var tag = new net.minecraft.nbt.CompoundTag();
            machine.saveAdditional(tag, helper.getLevel().registryAccess());
            machine.setStressParallel(false);
            machine.loadAdditional(tag, helper.getLevel().registryAccess());
            helper.assertTrue(machine.isStressParallel(),
                    "the parallel switch must be restored from block entity NBT");
            helper.succeed();
        });
    }
}