package io.github.langqi99.mekanicalcreate.gametest;

import com.simibubi.create.AllBlocks;
import io.github.langqi99.mekanicalcreate.MekanicalCreate;
import io.github.langqi99.mekanicalcreate.content.BlockMekanicalMachine;
import io.github.langqi99.mekanicalcreate.content.TieredInputInventorySlot;
import io.github.langqi99.mekanicalcreate.content.SimulationChamberBlockEntity;
import io.github.langqi99.mekanicalcreate.content.StressSocket;
import io.github.langqi99.mekanicalcreate.registry.ModBlocks;
import java.util.List;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.Upgrade;
import mekanism.common.registration.impl.BlockRegistryObject;
import mekanism.common.registries.MekanismItems;
import mekanism.common.upgrade.IUpgradeData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(MekanicalCreate.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FactoryUpgradeGameTests {
    private FactoryUpgradeGameTests() {
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void tierInstallersPreserveEveryMachineInventory(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, ModBlocks.SIMULATION_CHAMBER.get().defaultBlockState()
                .setValue(BlockMekanicalMachine.SOCKET, StressSocket.LEFT));
        helper.runAfterDelay(2, () -> {
            SimulationChamberBlockEntity original = helper.getBlockEntity(pos);
            List<mekanism.api.inventory.IInventorySlot> slots = original.getInventorySlots(null);
            slots.get(0).setStack(AllBlocks.ENCASED_FAN.asStack());
            slots.get(1).setStack(new ItemStack(Items.WATER_BUCKET, 1));
            for (int input = 0; input < SimulationChamberBlockEntity.INPUT_COUNT; input++) {
                slots.get(input + 2).setStack(new ItemStack(Items.BARRIER, input + 1));
            }
            for (int output = 0; output < SimulationChamberBlockEntity.OUTPUT_COUNT; output++) {
                slots.get(output + 18).setStack(new ItemStack(Items.STRUCTURE_VOID, output + 11));
            }
            original.getEnergyContainer().setEnergy(12_345);
            original.setStressParallel(true);
            original.getComponent().addUpgrades(Upgrade.SPEED, 3);
            original.getComponent().addUpgrades(Upgrade.ENERGY, 2);

            var player = helper.makeMockPlayer(GameType.CREATIVE);
            player.setShiftKeyDown(true);
            player.setPos(helper.absolutePos(pos).getCenter());
            List<ItemStack> installers = List.of(
                    MekanismItems.BASIC_TIER_INSTALLER.asStack(),
                    MekanismItems.ADVANCED_TIER_INSTALLER.asStack(),
                    MekanismItems.ELITE_TIER_INSTALLER.asStack(),
                    MekanismItems.ULTIMATE_TIER_INSTALLER.asStack());
            List<BlockRegistryObject<?, ?>> expectedBlocks = List.of(
                    ModBlocks.BASIC_MEKANICAL_FACTORY,
                    ModBlocks.ADVANCED_MEKANICAL_FACTORY,
                    ModBlocks.ELITE_MEKANICAL_FACTORY,
                    ModBlocks.ULTIMATE_MEKANICAL_FACTORY);
            for (int tier = 0; tier < installers.size(); tier++) {
                ItemStack installer = installers.get(tier);
                player.setItemInHand(InteractionHand.MAIN_HAND, installer);
                BlockPos absolute = helper.absolutePos(pos);
                var hit = new BlockHitResult(absolute.getCenter(), Direction.UP, absolute, false);
                InteractionResult result = installer.useOn(new UseOnContext(helper.getLevel(), player,
                        InteractionHand.MAIN_HAND, installer, hit));
                helper.assertTrue(result.consumesAction(), "factory installer did not apply");
                Block expectedBlock = expectedBlocks.get(tier).get();
                helper.assertTrue(helper.getBlockState(pos).is(expectedBlock),
                        "factory installer created the wrong factory tier");
                helper.assertTrue(helper.getBlockState(pos).getValue(BlockMekanicalMachine.SOCKET)
                                == StressSocket.LEFT,
                        "factory installer lost the configured stress input face");

                SimulationChamberBlockEntity upgraded = helper.getBlockEntity(pos);
                List<mekanism.api.inventory.IInventorySlot> upgradedSlots = upgraded.getInventorySlots(null);
                helper.assertTrue(upgradedSlots.get(0).getStack().is(AllBlocks.ENCASED_FAN.asItem()),
                        "factory installer lost the processing module");
                helper.assertTrue(upgradedSlots.get(1).getStack().is(Items.WATER_BUCKET),
                        "factory installer lost the condition item");
                for (int input = 0; input < SimulationChamberBlockEntity.INPUT_COUNT; input++) {
                    ItemStack stack = upgradedSlots.get(input + 2).getStack();
                    helper.assertTrue(stack.is(Items.BARRIER) && stack.getCount() == input + 1,
                            "factory installer lost input stack " + input);
                }
                for (int output = 0; output < SimulationChamberBlockEntity.OUTPUT_COUNT; output++) {
                    ItemStack stack = upgradedSlots.get(output + 18).getStack();
                    helper.assertTrue(stack.is(Items.STRUCTURE_VOID) && stack.getCount() == output + 11,
                            "factory installer lost output stack " + output);
                }
                helper.assertValueEqual(upgraded.getEnergyContainer().getEnergy(), 12_345L,
                        "factory installer lost stored energy");
                helper.assertValueEqual(upgraded.getComponent().getUpgrades(Upgrade.SPEED), 3,
                        "factory installer lost installed upgrades");
                helper.assertValueEqual(upgraded.getComponent().getUpgrades(Upgrade.ENERGY), 2,
                        "factory installer lost installed energy upgrades");
                helper.assertTrue(upgraded.isStressParallel(),
                        "factory installer lost the parallel stress switch");
            }
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void noneSocketSurvivesTierUpgrade(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, ModBlocks.BASIC_MEKANICAL_FACTORY.get().defaultBlockState()
                .setValue(BlockMekanicalMachine.SOCKET, StressSocket.NONE));
        helper.runAfterDelay(2, () -> {
            var player = helper.makeMockPlayer(GameType.CREATIVE);
            player.setShiftKeyDown(true);
            player.setPos(helper.absolutePos(pos).getCenter());
            ItemStack installer = MekanismItems.ADVANCED_TIER_INSTALLER.asStack();
            player.setItemInHand(InteractionHand.MAIN_HAND, installer);
            BlockPos absolute = helper.absolutePos(pos);
            var hit = new BlockHitResult(absolute.getCenter(), Direction.UP, absolute, false);
            InteractionResult result = installer.useOn(new UseOnContext(helper.getLevel(), player,
                    InteractionHand.MAIN_HAND, installer, hit));
            helper.assertTrue(result.consumesAction(), "advanced installer did not apply");

            var state = helper.getBlockState(pos);
            helper.assertTrue(state.is(ModBlocks.ADVANCED_MEKANICAL_FACTORY.get()),
                    "installer created the wrong factory tier");
            helper.assertTrue(state.getValue(BlockMekanicalMachine.SOCKET) == StressSocket.NONE,
                    "tier installer changed the NONE stress socket");
            BlockMekanicalMachine block = (BlockMekanicalMachine) state.getBlock();
            helper.assertTrue(block.shaftFace(state) == null, "NONE socket must expose no shaft face");
            for (Direction side : Direction.values()) {
                helper.assertTrue(!block.hasShaftTowards(helper.getLevel(), absolute, state, side),
                        "NONE socket must not couple " + side);
            }
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void tieredSlotsRespectStackLimits(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, ModBlocks.ULTIMATE_MEKANICAL_FACTORY.get());
        helper.runAfterDelay(2, () -> {
            SimulationChamberBlockEntity machine = helper.getBlockEntity(pos);
            List<mekanism.api.inventory.IInventorySlot> slots = machine.getInventorySlots(null);
            var input = slots.get(2);
            ItemStack inputRemainder = input.insertItem(new ItemStack(Items.BARRIER, 300),
                    Action.EXECUTE, AutomationType.MANUAL);
            helper.assertTrue(input.getStack().getCount() == 256,
                    "ultimate input slot should cap at 256");
            helper.assertTrue(inputRemainder.getCount() == 44,
                    "input remainder should contain the uncapped items");

            var output = slots.get(18);
            ItemStack manualRemainder = output.insertItem(new ItemStack(Items.STRUCTURE_VOID, 3),
                    Action.EXECUTE, AutomationType.MANUAL);
            helper.assertTrue(manualRemainder.getCount() == 3 && output.getStack().isEmpty(),
                    "output slot must reject manual insertion");
            ItemStack internalRemainder = output.insertItem(new ItemStack(Items.STRUCTURE_VOID, 256),
                    Action.EXECUTE, AutomationType.INTERNAL);
            helper.assertTrue(internalRemainder.isEmpty() && output.getStack().getCount() == 256,
                    "output slot must accept internal insertion up to the tier limit");
            ItemStack extracted = output.extractItem(64, Action.EXECUTE, AutomationType.EXTERNAL);
            helper.assertTrue(extracted.getCount() == 64 && output.getStack().getCount() == 192,
                    "output slot must allow automation to extract items");

            var basicInput = new TieredInputInventorySlot(64, () -> { }, 0, 0);
            ItemStack basicRemainder = basicInput.insertItem(new ItemStack(Items.BARRIER, 100),
                    Action.EXECUTE, AutomationType.MANUAL);
            helper.assertTrue(basicInput.getStack().getCount() == 64 && basicRemainder.getCount() == 36,
                    "basic input slot should cap at 64");

            var infiniteInput = new TieredInputInventorySlot(4_096, () -> { }, 0, 0);
            ItemStack infiniteRemainder = infiniteInput.insertItem(new ItemStack(Items.BARRIER, 5_000),
                    Action.EXECUTE, AutomationType.MANUAL);
            helper.assertTrue(infiniteInput.getStack().getCount() == 4_096
                            && infiniteRemainder.getCount() == 904,
                    "infinite input slot should cap at 4096");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void oversizedInputStackSurvivesNbtRoundTrip(GameTestHelper helper) {
        var slot = new TieredInputInventorySlot(512, () -> { }, 0, 0);
        slot.setStackUnchecked(new ItemStack(Items.BARRIER, 300));
        var serialized = slot.serializeNBT(helper.getLevel().registryAccess());
        var restored = new TieredInputInventorySlot(512, () -> { }, 0, 0);
        restored.deserializeNBT(helper.getLevel().registryAccess(), serialized);
        helper.assertTrue(restored.getStack().getCount() == 300,
                "oversized stack changed during slot NBT round trip");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void upgradeSnapshotDoesNotDependOnRemovedMachineSlots(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, ModBlocks.SIMULATION_CHAMBER.get());
        helper.runAfterDelay(2, () -> {
            SimulationChamberBlockEntity original = helper.getBlockEntity(pos);
            List<mekanism.api.inventory.IInventorySlot> oldSlots = original.getInventorySlots(null);
            oldSlots.get(0).setStack(AllBlocks.MILLSTONE.asStack());
            oldSlots.get(2).setStack(new ItemStack(Items.DIAMOND, 23));
            oldSlots.get(18).setStack(new ItemStack(Items.EMERALD, 17));
            original.getEnergyContainer().setEnergy(54_321);
            original.setStressParallel(true);

            IUpgradeData snapshot = original.getUpgradeData(helper.getLevel().registryAccess());
            for (mekanism.api.inventory.IInventorySlot slot : oldSlots) {
                slot.setStack(ItemStack.EMPTY);
            }
            original.getEnergyContainer().setEnergy(0);

            helper.setBlock(pos, ModBlocks.BASIC_MEKANICAL_FACTORY.get());
            SimulationChamberBlockEntity upgraded = helper.getBlockEntity(pos);
            upgraded.parseUpgradeData(helper.getLevel().registryAccess(), snapshot);
            List<mekanism.api.inventory.IInventorySlot> restored = upgraded.getInventorySlots(null);

            helper.assertTrue(restored.get(0).getStack().is(AllBlocks.MILLSTONE.asItem()),
                    "upgrade snapshot retained a live reference to the old module slot");
            helper.assertTrue(restored.get(2).getStack().is(Items.DIAMOND)
                            && restored.get(2).getStack().getCount() == 23,
                    "upgrade snapshot retained a live reference to the old input slot");
            helper.assertTrue(restored.get(18).getStack().is(Items.EMERALD)
                            && restored.get(18).getStack().getCount() == 17,
                    "upgrade snapshot retained a live reference to the old output slot");
            helper.assertValueEqual(upgraded.getEnergyContainer().getEnergy(), 54_321L,
                    "upgrade snapshot retained a live reference to the old energy container");
            helper.assertTrue(upgraded.isStressParallel(),
                    "upgrade snapshot lost the parallel stress switch");
            helper.succeed();
        });
    }
}
