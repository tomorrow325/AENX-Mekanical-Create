package io.github.langqi99.mekanicalcreate.gametest;

import com.jerry.mekextras.common.registries.ExtraItems;
import com.simibubi.create.AllBlocks;
import io.github.langqi99.mekanicalcreate.content.BlockMekanicalMachine;
import io.github.langqi99.mekanicalcreate.content.SimulationChamberBlockEntity;
import io.github.langqi99.mekanicalcreate.content.StressSocket;
import io.github.langqi99.mekanicalcreate.registry.ModBlocks;
import java.util.List;
import mekanism.api.Upgrade;
import mekanism.common.registration.impl.BlockRegistryObject;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;

final class ExtraFactoryUpgradeGameTestBridge {
    private ExtraFactoryUpgradeGameTestBridge() {
    }

    static void run(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, ModBlocks.ULTIMATE_MEKANICAL_FACTORY.get().defaultBlockState()
                .setValue(BlockMekanicalMachine.SOCKET, StressSocket.LEFT));
        helper.runAfterDelay(2, () -> {
            SimulationChamberBlockEntity original = helper.getBlockEntity(pos);
            List<mekanism.api.inventory.IInventorySlot> slots = original.getInventorySlots(null);
            slots.get(0).setStack(AllBlocks.ENCASED_FAN.asStack());
            slots.get(1).setStack(new ItemStack(Items.WATER_BUCKET));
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
                    ExtraItems.ABSOLUTE_TIER_INSTALLER.asStack(),
                    ExtraItems.SUPREME_TIER_INSTALLER.asStack(),
                    ExtraItems.COSMIC_TIER_INSTALLER.asStack(),
                    ExtraItems.INFINITE_TIER_INSTALLER.asStack());
            List<BlockRegistryObject<?, ?>> expectedBlocks = List.of(
                    ModBlocks.ABSOLUTE_MEKANICAL_FACTORY,
                    ModBlocks.SUPREME_MEKANICAL_FACTORY,
                    ModBlocks.COSMIC_MEKANICAL_FACTORY,
                    ModBlocks.INFINITE_MEKANICAL_FACTORY);
            for (int tier = 0; tier < installers.size(); tier++) {
                ItemStack installer = installers.get(tier);
                player.setItemInHand(InteractionHand.MAIN_HAND, installer);
                BlockPos absolute = helper.absolutePos(pos);
                var hit = new BlockHitResult(absolute.getCenter(), Direction.UP, absolute, false);
                InteractionResult result = installer.useOn(new UseOnContext(helper.getLevel(), player,
                        InteractionHand.MAIN_HAND, installer, hit));
                helper.assertTrue(result.consumesAction(), "Extras tier installer did not apply");
                helper.assertTrue(helper.getBlockState(pos).is(expectedBlocks.get(tier).get()),
                        "Extras installer created the wrong factory tier");
                helper.assertTrue(helper.getBlockState(pos).getValue(BlockMekanicalMachine.SOCKET)
                                == StressSocket.LEFT,
                        "Extras installer lost the configured stress input face");

                SimulationChamberBlockEntity upgraded = helper.getBlockEntity(pos);
                List<mekanism.api.inventory.IInventorySlot> upgradedSlots = upgraded.getInventorySlots(null);
                helper.assertTrue(upgradedSlots.get(0).getStack().is(AllBlocks.ENCASED_FAN.asItem()),
                        "Extras installer lost the processing module");
                helper.assertTrue(upgradedSlots.get(1).getStack().is(Items.WATER_BUCKET),
                        "Extras installer lost the condition item");
                for (int input = 0; input < SimulationChamberBlockEntity.INPUT_COUNT; input++) {
                    ItemStack stack = upgradedSlots.get(input + 2).getStack();
                    helper.assertTrue(stack.is(Items.BARRIER) && stack.getCount() == input + 1,
                            "Extras installer lost input stack " + input);
                }
                for (int output = 0; output < SimulationChamberBlockEntity.OUTPUT_COUNT; output++) {
                    ItemStack stack = upgradedSlots.get(output + 18).getStack();
                    helper.assertTrue(stack.is(Items.STRUCTURE_VOID) && stack.getCount() == output + 11,
                            "Extras installer lost output stack " + output);
                }
                helper.assertValueEqual(upgraded.getEnergyContainer().getEnergy(), 12_345L,
                        "Extras installer lost stored energy");
                helper.assertValueEqual(upgraded.getComponent().getUpgrades(Upgrade.SPEED), 3,
                        "Extras installer lost speed upgrades");
                helper.assertValueEqual(upgraded.getComponent().getUpgrades(Upgrade.ENERGY), 2,
                        "Extras installer lost energy upgrades");
                helper.assertTrue(upgraded.isStressParallel(),
                        "Extras installer lost the parallel stress switch");
            }
            helper.succeed();
        });
    }
}
