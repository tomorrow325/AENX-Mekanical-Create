package io.github.langqi99.mekanicalcreate.gametest;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import io.github.langqi99.mekanicalcreate.MekanicalCreate;
import io.github.langqi99.mekanicalcreate.content.BlockMekanicalMachine;
import io.github.langqi99.mekanicalcreate.content.MachineShaftPlacement;
import io.github.langqi99.mekanicalcreate.content.MekanicalFactoryControllerBlockEntity;
import io.github.langqi99.mekanicalcreate.content.SimulationChamberBlockEntity;
import io.github.langqi99.mekanicalcreate.content.StressSocket;
import io.github.langqi99.mekanicalcreate.registry.ModBlocks;
import net.createmod.catnip.placement.PlacementHelpers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(MekanicalCreate.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DirectShaftGameTests {
    private DirectShaftGameTests() {
    }

    /** 严格单面：机器只在其 socket 面耦合，切换 socket 即切换耦合面，无直通。 */
    @GameTest(template = "empty", timeoutTicks = 120)
    public static void machineCouplesOnlyOnItsSocketFace(GameTestHelper helper) {
        BlockPos machinePos = new BlockPos(1, 1, 1);
        BlockPos motorPos = machinePos.east();
        BlockPos downstreamPos = machinePos.west();
        BlockState machineState = ModBlocks.SIMULATION_CHAMBER.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
        helper.setBlock(motorPos, motorFacing(Direction.WEST));
        helper.setBlock(machinePos, machineState);
        prepareMilling(helper.getBlockEntity(machinePos));

        helper.startSequence()
                .thenWaitUntil(() -> {
                    SimulationChamberBlockEntity machine = helper.getBlockEntity(machinePos);
                    helper.assertTrue(machine.getScaledProgress() > 0,
                            "The machine did not couple via its socket face");
                })
                .thenExecute(() -> helper.setBlock(downstreamPos, AllBlocks.SHAFT.getDefaultState()
                        .setValue(BlockStateProperties.AXIS, Direction.Axis.X)))
                .thenIdle(4)
                .thenExecute(() -> {
                    KineticBlockEntity downstream = helper.getBlockEntity(downstreamPos);
                    helper.assertTrue(downstream.getTheoreticalSpeed() == 0,
                            "The machine must not pass rotation through (strict single face)");
                })
                .thenExecute(() -> helper.setBlock(machinePos,
                        machineState.setValue(BlockMekanicalMachine.SOCKET, StressSocket.NONE)))
                .thenIdle(4)
                .thenExecute(() -> {
                    SimulationChamberBlockEntity machine = helper.getBlockEntity(machinePos);
                    helper.assertTrue(machine.isStressStarved(), "The machine kept running without a socket");
                })
                .thenExecute(() -> {
                    helper.setBlock(machinePos.below(), motorFacing(Direction.UP));
                    helper.setBlock(machinePos, machineState.setValue(BlockMekanicalMachine.SOCKET, StressSocket.BOTTOM));
                })
                .thenWaitUntil(() -> {
                    SimulationChamberBlockEntity machine = helper.getBlockEntity(machinePos);
                    helper.assertTrue(machine.shaft().canRun() && !machine.isStressStarved(),
                            "The machine did not pick up the bottom socket motor");
                })
                .thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void shaftPreviewMatchesPlacementAndRespectsTheSocket(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        BlockPos absolute = helper.absolutePos(pos);
        BlockState machine = ModBlocks.SIMULATION_CHAMBER.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST);
        helper.setBlock(pos, machine);
        helper.setBlock(pos.south(), AllBlocks.SHAFT.getDefaultState()
                .setValue(BlockStateProperties.AXIS, Direction.Axis.Z));

        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        ItemStack stack = AllBlocks.SHAFT.asStack();
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var placement = PlacementHelpers.getHelpersView().stream()
                .filter(h -> h instanceof MachineShaftPlacement && h.matchesItem(stack) && h.matchesState(machine))
                .findFirst().orElseThrow(() -> new IllegalStateException("Machine helper missing from Create's preview list"));
        BlockHitResult socket = hitFace(absolute, Direction.SOUTH);
        var preview = placement.getOffset(player, helper.getLevel(), machine, absolute, socket, stack);
        helper.assertTrue(preview.isSuccessful() && preview.hasGhostState()
                        && preview.getBlockPos().equals(absolute.south(2)),
                "The preview must extend the existing shaft on the clicked side");
        BlockState ghost = preview.getTransform().apply(preview.getGhostState());
        helper.assertTrue(AllBlocks.SHAFT.has(ghost) && ghost.getValue(BlockStateProperties.AXIS) == Direction.Axis.Z,
                "The preview shaft did not align with the machine");

        helper.useBlock(pos, player, socket);
        helper.assertTrue(helper.getBlockState(pos.south(2)) == ghost,
                "The actual placement did not match the preview");
        helper.setBlock(pos.south(3), Blocks.STONE);
        helper.assertTrue(!placement.getOffset(player, helper.getLevel(), machine, absolute, socket, stack).isSuccessful(),
                "A blocked socket must not suggest placement on the opposite side");
        helper.assertTrue(!placement.getOffset(player, helper.getLevel(), machine, absolute,
                hitFace(absolute, Direction.EAST), stack).isSuccessful(), "A face without a socket showed a preview");
        helper.succeed();
    }

    /** 过载与释放：容量减半 → 网络过载停机 → 需求释放后网络恢复。 */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void overstressedNetworkStopsTheMachineUntilDemandReleases(GameTestHelper helper) {
        BlockPos machinePos = new BlockPos(1, 1, 1);
        BlockPos motorPos = machinePos.east();
        helper.setBlock(motorPos, motorFacing(Direction.WEST));
        helper.setBlock(machinePos, ModBlocks.SIMULATION_CHAMBER.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
        prepareMilling(helper.getBlockEntity(machinePos));

        helper.startSequence()
                .thenWaitUntil(() -> {
                    SimulationChamberBlockEntity machine = helper.getBlockEntity(machinePos);
                    helper.assertTrue(machine.getScaledProgress() > 0,
                            "The coupled chamber did not start milling");
                })
                .thenExecute(() -> {
                    CreativeMotorBlockEntity motor = helper.getBlockEntity(motorPos);
                    helper.assertTrue(motor.hasNetwork(),
                            "motor hasNetwork=false; speed=" + motor.getSpeed()
                                    + " theoretical=" + motor.getTheoreticalSpeed());
                    helper.assertTrue(Math.abs(motor.getTheoreticalSpeed()) == 16,
                            "motor theoreticalSpeed=" + motor.getTheoreticalSpeed());
                })
                .thenExecute(() -> {
                    CreativeMotorBlockEntity motor = helper.getBlockEntity(motorPos);
                    // 16 RPM × 16 SU 容量 = 256 SU，恰好等于腔体的需求。
                    motor.getOrCreateNetwork().updateCapacityFor(motor, 16);
                })
                .thenWaitUntil(() -> {
                    CreativeMotorBlockEntity motor = helper.getBlockEntity(motorPos);
                    helper.assertTrue(!motor.isOverStressed() && motor.getSpeed() != 0,
                            "The network did not sustain one chamber");
                    helper.assertTrue(motor.getOrCreateNetwork().calculateStress() == 256,
                            "A 256 SU chamber must report 256 SU");
                    SimulationChamberBlockEntity machine = helper.getBlockEntity(machinePos);
                    helper.assertTrue(machine.getScaledProgress() > 0, "The coupled chamber did not mill");
                })
                .thenExecute(() -> {
                    CreativeMotorBlockEntity motor = helper.getBlockEntity(motorPos);
                    motor.getOrCreateNetwork().updateCapacityFor(motor, 8); // 128 SU：需求的一半
                })
                .thenWaitUntil(() -> {
                    CreativeMotorBlockEntity motor = helper.getBlockEntity(motorPos);
                    SimulationChamberBlockEntity machine = helper.getBlockEntity(machinePos);
                    helper.assertTrue(motor.isOverStressed() || motor.getSpeed() == 0,
                            "Halving capacity did not overload the network");
                    helper.assertTrue(machine.isStressStarved(), "The overstressed network did not stop the chamber");
                })
                .thenExecute(() -> {
                    SimulationChamberBlockEntity machine = helper.getBlockEntity(machinePos);
                    machine.getInputSlots().getFirst().setStack(ItemStack.EMPTY);
                })
                .thenWaitUntil(() -> {
                    CreativeMotorBlockEntity motor = helper.getBlockEntity(motorPos);
                    helper.assertTrue(!motor.isOverStressed() && motor.getSpeed() != 0,
                            "The network did not recover when the chamber went idle");
                    helper.assertTrue(motor.getOrCreateNetwork().calculateStress() == 0,
                            "An idle machine should release its entire demand");
                })
                .thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 120)
    public static void fluidFactoryReceivesPowerAtTheControllerFace(GameTestHelper helper) {
        BlockPos controllerPos = new BlockPos(1, 2, 1);
        BlockPos motorPos = controllerPos.north();
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(0, 1, 1), new BlockPos(2, 3, 3))) {
            if (!pos.equals(new BlockPos(1, 2, 2))) {
                helper.setBlock(pos, ModBlocks.MEKANICAL_FACTORY_CASING.get());
            }
        }
        helper.setBlock(new BlockPos(1, 2, 3), ModBlocks.MEKANICAL_FACTORY_PORT.get());
        helper.setBlock(controllerPos, ModBlocks.FLUID_MEKANICAL_FACTORY.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));

        MekanicalFactoryControllerBlockEntity controller = helper.getBlockEntity(controllerPos);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(controller.getMultiblock().isFormed(), "Factory did not form"))
                .thenExecute(() -> {
                    controller.getCatalystSlots().getFirst().setStack(AllBlocks.MILLSTONE.asStack());
                    controller.getInputSlots().getFirst().setStack(new ItemStack(Items.WHEAT, 16));
                    controller.getEnergyContainer().setEnergy(50_000);
                })
                .thenIdle(8)
                .thenExecute(() -> {
                    helper.assertTrue(controller.getScaledProgress() == 0
                                    && controller.getEnergyContainer().getEnergy() == 50_000,
                            "An unpowered fluid factory consumed work or energy");
                    helper.setBlock(motorPos, motorFacing(Direction.SOUTH));
                })
                .thenWaitUntil(() -> {
                    helper.assertTrue(controller.getScaledProgress() > 0, "Direct shaft did not power the fluid factory");
                    helper.assertTrue(controller.shaft().getOrCreateNetwork().calculateStress() == 6_912,
                            "The controller must report all 27 structure blocks' SU to Create");
                })
                .thenExecute(() -> helper.setBlock(motorPos, Blocks.AIR))
                .thenIdle(4)
                .thenExecute(() -> helper.assertTrue(!controller.getMultiblock().isActive()
                                && controller.shaft().getSpeed() == 0,
                        "The fluid factory kept working after losing its shaft"))
                .thenSucceed();
    }

    private static BlockHitResult hitFace(BlockPos pos, Direction face) {
        return new BlockHitResult(pos.getCenter().relative(face, 0.5), face, pos, false);
    }

    private static BlockState motorFacing(Direction direction) {
        return AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(BlockStateProperties.FACING, direction);
    }

    private static void prepareMilling(SimulationChamberBlockEntity machine) {
        machine.getModuleSlot().setStack(AllBlocks.MILLSTONE.asStack());
        machine.getInputSlots().getFirst().setStack(new ItemStack(Items.WHEAT, 16));
        machine.getEnergyContainer().setEnergy(50_000);
    }
}
