package io.github.langqi99.mekanicalcreate.gametest;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import io.github.langqi99.mekanicalcreate.MekanicalCreate;
import io.github.langqi99.mekanicalcreate.content.BlockMekanicalMachine;
import io.github.langqi99.mekanicalcreate.content.MachineShaftPlacement;
import io.github.langqi99.mekanicalcreate.content.MekanicalFactoryControllerBlockEntity;
import io.github.langqi99.mekanicalcreate.content.BlockMekanicalFactoryPort;
import io.github.langqi99.mekanicalcreate.content.MekanicalFactoryPortMode;
import io.github.langqi99.mekanicalcreate.content.MekanicalStressInterfaceBlockEntity;
import io.github.langqi99.mekanicalcreate.content.SimulationChamberBlockEntity;
import io.github.langqi99.mekanicalcreate.content.StressSocket;
import io.github.langqi99.mekanicalcreate.registry.ModBlocks;
import net.createmod.catnip.placement.PlacementHelpers;
import mekanism.common.capabilities.Capabilities;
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
import net.neoforged.neoforge.energy.IEnergyStorage;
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

    /**
     * 控制器去轴化：结构成形后，控制器朝向面贴轴不会产生传动连接，
     * 贴轴预览也必须被拒绝；结构保持未供电、不加工。
     */
    @GameTest(template = "empty", timeoutTicks = 120)
    public static void controllerFaceRejectsShafts(GameTestHelper helper) {
        BlockPos controllerPos = new BlockPos(1, 2, 1);
        BlockPos motorPos = controllerPos.north();
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(0, 1, 1), new BlockPos(2, 3, 3))) {
            if (!pos.equals(new BlockPos(1, 2, 2))) {
                helper.setBlock(pos, ModBlocks.MEKANICAL_FACTORY_CASING.get());
            }
        }
        helper.setBlock(new BlockPos(1, 2, 3), ModBlocks.MEKANICAL_FACTORY_PORT.get());
        BlockState controllerState = ModBlocks.FLUID_MEKANICAL_FACTORY.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
        helper.setBlock(controllerPos, controllerState);

        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        ItemStack stack = AllBlocks.SHAFT.asStack();
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos absolute = helper.absolutePos(controllerPos);
        BlockHitResult northFace = hitFace(absolute, Direction.NORTH);
        // 控制器的朝向面曾是唯一的接轴面：现在既不预览，也不能放置。
        helper.assertTrue(!(controllerState.getBlock() instanceof io.github.langqi99.mekanicalcreate.content.KineticMachineBlock),
                "The controller must not implement KineticMachineBlock any more");
        boolean previewed = PlacementHelpers.getHelpersView().stream()
                .filter(h -> h.matchesItem(stack) && h.matchesState(controllerState))
                .anyMatch(h -> h.getOffset(player, helper.getLevel(), controllerState, absolute, northFace, stack)
                        .isSuccessful());
        helper.assertTrue(!previewed, "A controller face must not preview a shaft");

        helper.useBlock(controllerPos, player, northFace);
        helper.assertTrue(!AllBlocks.SHAFT.has(helper.getBlockState(motorPos)),
                "A shaft was placed on the controller face");

        helper.startSequence()
                .thenWaitUntil(() -> {
                    var controller = (MekanicalFactoryControllerBlockEntity) helper.getBlockEntity(controllerPos);
                    helper.assertTrue(controller.getMultiblock().isFormed(), "Factory did not form");
                })
                .thenExecute(() -> {
                    var controller = (MekanicalFactoryControllerBlockEntity) helper.getBlockEntity(controllerPos);
                    controller.getCatalystSlots().getFirst().setStack(AllBlocks.MILLSTONE.asStack());
                    controller.getInputSlots().getFirst().setStack(new ItemStack(Items.WHEAT, 16));
                    controller.getEnergyContainer().setEnergy(50_000);
                    // 即便朝控制器贴一台电机，也不应产生任何传动连接。
                    helper.setBlock(motorPos, motorFacing(Direction.SOUTH));
                })
                .thenIdle(20)
                .thenExecute(() -> {
                    var controller = (MekanicalFactoryControllerBlockEntity) helper.getBlockEntity(controllerPos);
                    helper.assertTrue(controller.getScaledProgress() == 0
                                    && controller.getEnergyContainer().getEnergy() == 50_000,
                            "The controller face must not power the structure");
                    helper.assertTrue(controller.getMultiblock().stressStarveCause()
                                    == io.github.langqi99.mekanicalcreate.content.StressStarveCause.NO_INTERFACE,
                            "A structure without a stress interface must report NO_INTERFACE");
                })
                .thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void fluidFactoryEnergyModePortAcceptsFe(GameTestHelper helper) {
        BlockPos controllerPos = new BlockPos(1, 2, 1);
        BlockPos interfacePos = new BlockPos(2, 2, 2);
        BlockPos portPos = new BlockPos(1, 2, 3);
        placeFluidFactoryShell(helper, controllerPos, interfacePos);
        helper.setBlock(portPos, ModBlocks.MEKANICAL_FACTORY_PORT.get().defaultBlockState()
                .setValue(BlockMekanicalFactoryPort.MODE, MekanicalFactoryPortMode.ENERGY));
        helper.setBlock(interfacePos, ModBlocks.MEKANICAL_FACTORY_STRESS_INTERFACE.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        helper.setBlock(controllerPos, ModBlocks.FLUID_MEKANICAL_FACTORY.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));

        MekanicalFactoryControllerBlockEntity controller = helper.getBlockEntity(controllerPos);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(controller.getMultiblock().isFormed(),
                        "Factory with an energy-mode port did not form"))
                .thenExecute(() -> {
                    BlockPos absolutePort = helper.absolutePos(portPos);
                    IEnergyStorage energy = null;
                    for (Direction side : Direction.values()) {
                        energy = helper.getLevel().getCapability(
                                Capabilities.ENERGY.block(), absolutePort, side);
                        if (energy != null) {
                            break;
                        }
                    }
                    helper.assertTrue(energy != null,
                            "the energy-mode factory port must expose the Forge energy capability");
                    long energyBefore = controller.getEnergyContainer().getEnergy();
                    helper.assertValueEqual(energyBefore, 0L,
                            "a freshly formed factory must start with an empty FE buffer");
                    int accepted = energy.receiveEnergy(50_000, false);
                    helper.assertTrue(accepted > 0,
                            "the energy-mode factory port must accept FE from an external cable");
                    helper.assertTrue(controller.getEnergyContainer().getEnergy() > energyBefore,
                            "FE inserted through the port must increase the multiblock energy buffer");
                })
                .thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void fluidFactoryCannotProgressWithoutFe(GameTestHelper helper) {
        BlockPos controllerPos = new BlockPos(1, 2, 1);
        BlockPos interfacePos = new BlockPos(2, 2, 2);
        BlockPos motorPos = interfacePos.east();
        placeFluidFactoryShell(helper, controllerPos, interfacePos);
        helper.setBlock(interfacePos, ModBlocks.MEKANICAL_FACTORY_STRESS_INTERFACE.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        helper.setBlock(controllerPos, ModBlocks.FLUID_MEKANICAL_FACTORY.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));

        MekanicalFactoryControllerBlockEntity controller = helper.getBlockEntity(controllerPos);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(controller.getMultiblock().isFormed(),
                        "Factory with a stress interface did not form"))
                .thenExecute(() -> {
                    controller.getCatalystSlots().getFirst().setStack(AllBlocks.MILLSTONE.asStack());
                    controller.getInputSlots().getFirst().setStack(new ItemStack(Items.WHEAT, 16));
                    helper.setBlock(motorPos, motorFacing(Direction.WEST));
                })
                .thenWaitUntil(() -> helper.assertTrue(controller.getStressRpm() > 0,
                        "the test requires a rotating stress network"))
                .thenIdle(20)
                .thenExecute(() -> {
                    helper.assertTrue(controller.isEnergyStarved(),
                            "a valid recipe with no FE must report energy starvation");
                    helper.assertTrue(controller.getScaledProgress() == 0
                                    && controller.getInputSlots().getFirst().getCount() == 16
                                    && controller.getEnergyContainer().getEnergy() == 0,
                            "the factory must not progress, consume input, or use phantom energy");
                })
                .thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void fluidFactoryWithoutNetworkReportsStressCause(GameTestHelper helper) {
        BlockPos controllerPos = new BlockPos(1, 2, 1);
        BlockPos interfacePos = new BlockPos(2, 2, 2);
        placeFluidFactoryShell(helper, controllerPos, interfacePos);
        helper.setBlock(interfacePos, ModBlocks.MEKANICAL_FACTORY_STRESS_INTERFACE.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        helper.setBlock(controllerPos, ModBlocks.FLUID_MEKANICAL_FACTORY.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));

        MekanicalFactoryControllerBlockEntity controller = helper.getBlockEntity(controllerPos);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(controller.getMultiblock().isFormed(),
                        "Factory with an unpowered stress interface did not form"))
                .thenExecute(() -> {
                    controller.getCatalystSlots().getFirst().setStack(AllBlocks.MILLSTONE.asStack());
                    controller.getInputSlots().getFirst().setStack(new ItemStack(Items.WHEAT, 16));
                    controller.getEnergyContainer().setEnergy(50_000);
                })
                .thenWaitUntil(() -> helper.assertTrue(controller.stressStarveCause()
                                == io.github.langqi99.mekanicalcreate.content.StressStarveCause.NO_NETWORK,
                        "an uncoupled stress interface must report NO_NETWORK"))
                .thenExecute(() -> {
                    helper.assertTrue(controller.getScaledProgress() == 0
                                    && controller.getEnergyContainer().getEnergy() == 50_000,
                            "an uncoupled interface must not consume energy or progress");
                    helper.assertTrue(controller.getStressDemandSu() == 6_912
                                    && controller.getStressCapacitySu() == 0
                                    && controller.getStressRpm() == 0,
                            "unpowered multiblock readouts must retain demand and zero capacity/rpm");
                })
                .thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 140)
    public static void fluidFactoryReportsStoppedNetworkStressCause(GameTestHelper helper) {
        BlockPos controllerPos = new BlockPos(1, 2, 1);
        BlockPos interfacePos = new BlockPos(2, 2, 2);
        BlockPos motorPos = interfacePos.east();
        placeFluidFactoryShell(helper, controllerPos, interfacePos);
        helper.setBlock(interfacePos, ModBlocks.MEKANICAL_FACTORY_STRESS_INTERFACE.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        helper.setBlock(controllerPos, ModBlocks.FLUID_MEKANICAL_FACTORY.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));

        MekanicalFactoryControllerBlockEntity controller = helper.getBlockEntity(controllerPos);
        long[] energyBeforeStop = {0};
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(controller.getMultiblock().isFormed(),
                        "Factory with a stress interface did not form"))
                .thenExecute(() -> {
                    controller.getCatalystSlots().getFirst().setStack(AllBlocks.MILLSTONE.asStack());
                    controller.getInputSlots().getFirst().setStack(new ItemStack(Items.WHEAT, 16));
                    controller.getEnergyContainer().setEnergy(50_000);
                    helper.setBlock(motorPos, motorFacing(Direction.WEST));
                })
                .thenWaitUntil(() -> helper.assertTrue(controller.getStressRpm() > 0,
                        "the stress interface did not couple to the motor"))
                .thenExecute(() -> {
                    CreativeMotorBlockEntity motor = helper.getBlockEntity(motorPos);
                    motor.getOrCreateNetwork().updateCapacityFor(motor, 0);
                    energyBeforeStop[0] = controller.getEnergyContainer().getEnergy();
                })
                .thenWaitUntil(() -> helper.assertTrue(controller.stressStarveCause()
                                == io.github.langqi99.mekanicalcreate.content.StressStarveCause.NO_ROTATION,
                        "an overstressed stopped network must report NO_ROTATION"))
                .thenExecute(() -> helper.assertTrue(controller.getEnergyContainer().getEnergy()
                                == energyBeforeStop[0],
                        "a stopped network must freeze work without drawing FE"))
                .thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 180)
    public static void multiblockElectsOnlyTheFastestStressInterface(GameTestHelper helper) {
        BlockPos controllerPos = new BlockPos(0, 2, 2);
        BlockPos portPos = new BlockPos(2, 2, 2);
        BlockPos northInterfacePos = new BlockPos(1, 2, 1);
        BlockPos southInterfacePos = new BlockPos(1, 2, 3);
        BlockPos slowMotorPos = new BlockPos(1, 2, 0);
        BlockPos fastMotorPos = new BlockPos(1, 2, 4);
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(0, 1, 1), new BlockPos(2, 3, 3))) {
            if (!pos.equals(new BlockPos(1, 2, 2)) && !pos.equals(controllerPos)
                    && !pos.equals(portPos) && !pos.equals(northInterfacePos)
                    && !pos.equals(southInterfacePos)) {
                helper.setBlock(pos, ModBlocks.MEKANICAL_FACTORY_CASING.get());
            }
        }
        helper.setBlock(portPos, ModBlocks.MEKANICAL_FACTORY_PORT.get());
        helper.setBlock(northInterfacePos, ModBlocks.MEKANICAL_FACTORY_STRESS_INTERFACE.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
        helper.setBlock(southInterfacePos, ModBlocks.MEKANICAL_FACTORY_STRESS_INTERFACE.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
        helper.setBlock(controllerPos, ModBlocks.FLUID_MEKANICAL_FACTORY.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));

        MekanicalFactoryControllerBlockEntity controller = helper.getBlockEntity(controllerPos);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(controller.getMultiblock().isFormed(),
                        "Factory with two stress interfaces did not form"))
                .thenExecute(() -> {
                    controller.getCatalystSlots().getFirst().setStack(AllBlocks.MILLSTONE.asStack());
                    controller.getInputSlots().getFirst().setStack(new ItemStack(Items.WHEAT, 16));
                    controller.getEnergyContainer().setEnergy(50_000);
                    helper.setBlock(slowMotorPos, motorFacing(Direction.SOUTH));
                    helper.setBlock(fastMotorPos, motorFacing(Direction.NORTH));
                })
                .thenWaitUntil(() -> {
                    CreativeMotorBlockEntity slowMotor = helper.getBlockEntity(slowMotorPos);
                    CreativeMotorBlockEntity fastMotor = helper.getBlockEntity(fastMotorPos);
                    helper.assertTrue(slowMotor.hasNetwork() && fastMotor.hasNetwork(),
                            "both stress interface motors must form independent kinetic networks");
                })
                .thenExecute(() -> {
                    CreativeMotorBlockEntity slowMotor = helper.getBlockEntity(slowMotorPos);
                    CreativeMotorBlockEntity fastMotor = helper.getBlockEntity(fastMotorPos);
                    slowMotor.generatedSpeed.setValue(16);
                    fastMotor.generatedSpeed.setValue(64);
                    slowMotor.getOrCreateNetwork().updateCapacityFor(slowMotor, 1_024);
                    fastMotor.getOrCreateNetwork().updateCapacityFor(fastMotor, 1_024);
                })
                .thenWaitUntil(() -> {
                    MekanicalStressInterfaceBlockEntity northInterface = helper.getBlockEntity(northInterfacePos);
                    MekanicalStressInterfaceBlockEntity southInterface = helper.getBlockEntity(southInterfacePos);
                    CreativeMotorBlockEntity slowMotor = helper.getBlockEntity(slowMotorPos);
                    helper.assertTrue(controller.getScaledProgress() > 0,
                            "the factory did not process from the selected interface network");
                    helper.assertTrue(helper.absolutePos(southInterfacePos)
                                    .equals(controller.getMultiblock().getElectedStressInterface()),
                            "the 64 RPM interface must be elected over the 16 RPM interface");
                    helper.assertTrue(fastMotorNetworkStress(fastMotorPos, helper) == 6_912,
                            "the elected interface network must carry one 6912 SU demand");
                    helper.assertTrue(northInterface.shaft().demand() == 0
                                    && southInterface.shaft().demand() == 6_912,
                            "only the elected stress interface may report structure demand");
                    helper.assertTrue(slowMotor.getOrCreateNetwork().calculateStress() == 0,
                            "the losing interface network must not be charged");
                })
                .thenSucceed();
    }

    private static float fastMotorNetworkStress(BlockPos pos, GameTestHelper helper) {
        return helper.<CreativeMotorBlockEntity>getBlockEntity(pos).getOrCreateNetwork().calculateStress();
    }

    private static void placeFluidFactoryShell(GameTestHelper helper, BlockPos controllerPos,
                                               BlockPos stressInterfacePos) {
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(0, 1, 1), new BlockPos(2, 3, 3))) {
            if (!pos.equals(new BlockPos(1, 2, 2)) && !pos.equals(controllerPos)
                    && !pos.equals(stressInterfacePos)) {
                helper.setBlock(pos, ModBlocks.MEKANICAL_FACTORY_CASING.get());
            }
        }
        helper.setBlock(new BlockPos(1, 2, 3), ModBlocks.MEKANICAL_FACTORY_PORT.get());
    }

    @GameTest(template = "empty", timeoutTicks = 160)
    public static void fluidFactoryReceivesPowerThroughStressInterface(GameTestHelper helper) {
        BlockPos controllerPos = new BlockPos(1, 2, 1);
        BlockPos interfacePos = new BlockPos(2, 2, 2);
        BlockPos motorPos = interfacePos.east();
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(0, 1, 1), new BlockPos(2, 3, 3))) {
            if (!pos.equals(new BlockPos(1, 2, 2))) {
                helper.setBlock(pos, ModBlocks.MEKANICAL_FACTORY_CASING.get());
            }
        }
        helper.setBlock(new BlockPos(1, 2, 3), ModBlocks.MEKANICAL_FACTORY_PORT.get());
        helper.setBlock(interfacePos, ModBlocks.MEKANICAL_FACTORY_STRESS_INTERFACE.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        helper.setBlock(controllerPos, ModBlocks.FLUID_MEKANICAL_FACTORY.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));

        MekanicalFactoryControllerBlockEntity controller = helper.getBlockEntity(controllerPos);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(controller.getMultiblock().isFormed(),
                        "Factory with a stress interface did not form"))
                .thenExecute(() -> {
                    controller.getCatalystSlots().getFirst().setStack(AllBlocks.MILLSTONE.asStack());
                    controller.getInputSlots().getFirst().setStack(new ItemStack(Items.WHEAT, 16));
                    controller.getEnergyContainer().setEnergy(50_000);
                    helper.setBlock(motorPos, motorFacing(Direction.WEST));
                })
                .thenWaitUntil(() -> {
                    helper.assertTrue(controller.getMultiblock().isActive()
                                    || controller.getScaledProgress() > 0,
                            "The stress interface did not power the fluid factory");
                    helper.assertTrue(controller.getMultiblock().hasStressInterface(),
                            "The formed multiblock did not retain its stress interface position");
                    helper.assertTrue(controller.getMultiblock().requiredStressSu() == 6_912,
                            "A 3x3x3 structure must bill 6912 SU with an interface installed");
                    MekanicalStressInterfaceBlockEntity stressInterface = helper.getBlockEntity(interfacePos);
                    helper.assertTrue(stressInterface.shaft().getOrCreateNetwork().calculateStress() == 6_912,
                            "Only the stress interface must report the full structure demand");
                })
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
