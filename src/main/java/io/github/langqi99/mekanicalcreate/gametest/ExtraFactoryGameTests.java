package io.github.langqi99.mekanicalcreate.gametest;

import io.github.langqi99.mekanicalcreate.MekanicalCreate;
import io.github.langqi99.mekanicalcreate.content.SimulationChamberBlockEntity;
import io.github.langqi99.mekanicalcreate.registry.ModBlockEntities;
import io.github.langqi99.mekanicalcreate.registry.ModBlocks;
import java.util.List;
import mekanism.common.registration.impl.BlockRegistryObject;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(MekanicalCreate.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ExtraFactoryGameTests {
    private ExtraFactoryGameTests() {
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void optionalFactoryBlocksAreConditionallyRegistered(GameTestHelper helper) {
        if (!ModBlocks.EXTRAS_LOADED) {
            helper.succeed();
            return;
        }

        List<BlockRegistryObject<?, ?>> factories = List.of(
                ModBlocks.ABSOLUTE_MEKANICAL_FACTORY,
                ModBlocks.SUPREME_MEKANICAL_FACTORY,
                ModBlocks.COSMIC_MEKANICAL_FACTORY,
                ModBlocks.INFINITE_MEKANICAL_FACTORY);
        for (BlockRegistryObject<?, ?> factory : factories) {
            helper.assertTrue(factory != null && !factory.get().asItem().getDefaultInstance().isEmpty(),
                    "an Extras factory block or item was not registered");
        }
        helper.assertTrue(ModBlockEntities.ABSOLUTE_MEKANICAL_FACTORY != null
                        && ModBlockEntities.SUPREME_MEKANICAL_FACTORY != null
                        && ModBlockEntities.COSMIC_MEKANICAL_FACTORY != null
                        && ModBlockEntities.INFINITE_MEKANICAL_FACTORY != null,
                "an Extras factory block entity type was not registered");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void extraTierInstallersPreserveMachineContents(GameTestHelper helper) {
        if (!ModBlocks.EXTRAS_LOADED) {
            helper.succeed();
            return;
        }
        ExtraFactoryUpgradeGameTestBridge.run(helper);
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void continuousTierUpgradesDoNotAccumulateLoss(GameTestHelper helper) {
        if (!ModBlocks.EXTRAS_LOADED) {
            helper.succeed();
            return;
        }
        ExtraFactoryUpgradeGameTestBridge.run(helper);
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void optionalFactoryBlocksOpenSharedSimulationMenu(GameTestHelper helper) {
        if (!ModBlocks.EXTRAS_LOADED) {
            helper.succeed();
            return;
        }

        List<BlockRegistryObject<?, ?>> factories = List.of(
                ModBlocks.ABSOLUTE_MEKANICAL_FACTORY,
                ModBlocks.SUPREME_MEKANICAL_FACTORY,
                ModBlocks.COSMIC_MEKANICAL_FACTORY,
                ModBlocks.INFINITE_MEKANICAL_FACTORY);
        BlockPos pos = new BlockPos(1, 1, 1);
        for (BlockRegistryObject<?, ?> factory : factories) {
            helper.setBlock(pos, factory.get());
            helper.assertTrue(helper.getBlockEntity(pos) instanceof SimulationChamberBlockEntity,
                    "Extras factory did not create the simulation chamber block entity");
            SimulationChamberBlockEntity machine = helper.getBlockEntity(pos);
            var player = helper.makeMockPlayer(GameType.SURVIVAL);
            InteractionResult result = machine.openGui(player);
            helper.assertTrue(result.consumesAction(),
                    "Extras factory did not open the shared simulation chamber menu");
            player.closeContainer();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void optionalFactoryBlocksDropTheirOwnItems(GameTestHelper helper) {
        if (!ModBlocks.EXTRAS_LOADED) {
            helper.succeed();
            return;
        }

        List<BlockRegistryObject<?, ?>> factories = List.of(
                ModBlocks.ABSOLUTE_MEKANICAL_FACTORY,
                ModBlocks.SUPREME_MEKANICAL_FACTORY,
                ModBlocks.COSMIC_MEKANICAL_FACTORY,
                ModBlocks.INFINITE_MEKANICAL_FACTORY);
        BlockPos pos = new BlockPos(1, 1, 1);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
        for (BlockRegistryObject<?, ?> factory : factories) {
            helper.setBlock(pos, factory.get());
            helper.getLevel().destroyBlock(helper.absolutePos(pos), true, player);
            helper.assertBlockNotPresent(factory.get(), pos);
            helper.assertItemEntityPresent(factory.asItem(), pos, 3);
        }
        helper.succeed();
    }
}
