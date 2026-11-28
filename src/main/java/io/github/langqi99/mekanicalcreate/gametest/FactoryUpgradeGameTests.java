package io.github.langqi99.aenx_mekanical_create.gametest;

import com.simibubi.create.AllBlocks;
import io.github.langqi99.aenx_mekanical_create.content.SimulationChamberBlockEntity;
import io.github.langqi99.aenx_mekanical_create.registry.ModBlocks;
import java.util.List;
import mekanism.api.Upgrade;
import mekanism.api.inventory.IInventorySlot;
import mekanism.common.registration.impl.BlockRegistryObject;
import mekanism.common.registries.MekanismItems;
import mekanism.common.upgrade.MachineUpgradeData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("aenx_mekanical_create")
@PrefixGameTestTemplate(false)
public final class FactoryUpgradeGameTests {
   private FactoryUpgradeGameTests() {
   }

   @GameTest(
      template = "empty",
      timeoutTicks = 80
   )
   public static void tierInstallersPreserveEveryMachineInventory(GameTestHelper var0) {
      BlockPos var1 = new BlockPos(1, 1, 1);
      var0.setBlock(var1, (Block)ModBlocks.SIMULATION_CHAMBER.get());
      var0.runAfterDelay(
         2L,
         () -> {
            SimulationChamberBlockEntity var2 = (SimulationChamberBlockEntity)var0.getBlockEntity(var1);
            List var3 = var2.getInventorySlots(null);
            ((IInventorySlot)var3.get(0)).setStack(AllBlocks.ENCASED_FAN.asStack());
            ((IInventorySlot)var3.get(1)).setStack(new ItemStack(Items.WATER_BUCKET, 1));

            for (int var4 = 0; var4 < 16; var4++) {
               ((IInventorySlot)var3.get(var4 + 2)).setStack(new ItemStack(Items.BARRIER, var4 + 1));
            }

            for (int var17 = 0; var17 < 4; var17++) {
               ((IInventorySlot)var3.get(var17 + 18)).setStack(new ItemStack(Items.STRUCTURE_VOID, var17 + 11));
            }

            var2.getEnergyContainer().setEnergy(12345L);
            var2.getComponent().addUpgrades(Upgrade.SPEED, 3);
            var2.getComponent().addUpgrades(Upgrade.ENERGY, 2);
            Player var18 = var0.makeMockPlayer(GameType.CREATIVE);
            var18.setShiftKeyDown(true);
            var18.setPos(var0.absolutePos(var1).getCenter());
            List var5 = List.of(
               MekanismItems.BASIC_TIER_INSTALLER.asStack(),
               MekanismItems.ADVANCED_TIER_INSTALLER.asStack(),
               MekanismItems.ELITE_TIER_INSTALLER.asStack(),
               MekanismItems.ULTIMATE_TIER_INSTALLER.asStack()
            );
            List var6 = List.of(
               ModBlocks.BASIC_MEKANICAL_FACTORY, ModBlocks.ADVANCED_MEKANICAL_FACTORY, ModBlocks.ELITE_MEKANICAL_FACTORY, ModBlocks.ULTIMATE_MEKANICAL_FACTORY
            );

            for (int var7 = 0; var7 < var5.size(); var7++) {
               ItemStack var8 = (ItemStack)var5.get(var7);
               var18.setItemInHand(InteractionHand.MAIN_HAND, var8);
               BlockPos var9 = var0.absolutePos(var1);
               BlockHitResult var10 = new BlockHitResult(var9.getCenter(), Direction.UP, var9, false);
               InteractionResult var11 = var8.useOn(new UseOnContext(var0.getLevel(), var18, InteractionHand.MAIN_HAND, var8, var10));
               var0.assertTrue(var11.consumesAction(), "factory installer did not apply");
               Block var12 = (Block)((BlockRegistryObject)var6.get(var7)).get();
               var0.assertTrue(var0.getBlockState(var1).is(var12), "factory installer created the wrong factory tier");
               SimulationChamberBlockEntity var13 = (SimulationChamberBlockEntity)var0.getBlockEntity(var1);
               List var14 = var13.getInventorySlots(null);
               var0.assertTrue(((IInventorySlot)var14.get(0)).getStack().is(AllBlocks.ENCASED_FAN.asItem()), "factory installer lost the processing module");
               var0.assertTrue(((IInventorySlot)var14.get(1)).getStack().is(Items.WATER_BUCKET), "factory installer lost the condition item");

               for (int var15 = 0; var15 < 16; var15++) {
                  ItemStack var16 = ((IInventorySlot)var14.get(var15 + 2)).getStack();
                  var0.assertTrue(var16.is(Items.BARRIER) && var16.getCount() == var15 + 1, "factory installer lost input stack " + var15);
               }

               for (int var19 = 0; var19 < 4; var19++) {
                  ItemStack var20 = ((IInventorySlot)var14.get(var19 + 18)).getStack();
                  var0.assertTrue(var20.is(Items.STRUCTURE_VOID) && var20.getCount() == var19 + 11, "factory installer lost output stack " + var19);
               }

               var0.assertValueEqual(var13.getEnergyContainer().getEnergy(), 12345L, "factory installer lost stored energy");
               var0.assertValueEqual(var13.getComponent().getUpgrades(Upgrade.SPEED), 3, "factory installer lost installed upgrades");
               var0.assertValueEqual(var13.getComponent().getUpgrades(Upgrade.ENERGY), 2, "factory installer lost installed energy upgrades");
            }

            var0.succeed();
         }
      );
   }

   @GameTest(
      template = "empty",
      timeoutTicks = 40
   )
   public static void upgradeSnapshotDoesNotDependOnRemovedMachineSlots(GameTestHelper var0) {
      BlockPos var1 = new BlockPos(1, 1, 1);
      var0.setBlock(var1, (Block)ModBlocks.SIMULATION_CHAMBER.get());
      var0.runAfterDelay(
         2L,
         () -> {
            SimulationChamberBlockEntity var2 = (SimulationChamberBlockEntity)var0.getBlockEntity(var1);
            List var3 = var2.getInventorySlots(null);
            ((IInventorySlot)var3.get(0)).setStack(AllBlocks.MILLSTONE.asStack());
            ((IInventorySlot)var3.get(2)).setStack(new ItemStack(Items.DIAMOND, 23));
            ((IInventorySlot)var3.get(18)).setStack(new ItemStack(Items.EMERALD, 17));
            var2.getEnergyContainer().setEnergy(54321L);
            MachineUpgradeData var4 = var2.getUpgradeData(var0.getLevel().registryAccess());

            for (IInventorySlot var6 : var3) {
               var6.setStack(ItemStack.EMPTY);
            }

            var2.getEnergyContainer().setEnergy(0L);
            var0.setBlock(var1, (Block)ModBlocks.BASIC_MEKANICAL_FACTORY.get());
            SimulationChamberBlockEntity var7 = (SimulationChamberBlockEntity)var0.getBlockEntity(var1);
            var7.parseUpgradeData(var0.getLevel().registryAccess(), var4);
            List var8 = var7.getInventorySlots(null);
            var0.assertTrue(
               ((IInventorySlot)var8.get(0)).getStack().is(AllBlocks.MILLSTONE.asItem()), "upgrade snapshot retained a live reference to the old module slot"
            );
            var0.assertTrue(
               ((IInventorySlot)var8.get(2)).getStack().is(Items.DIAMOND) && ((IInventorySlot)var8.get(2)).getStack().getCount() == 23,
               "upgrade snapshot retained a live reference to the old input slot"
            );
            var0.assertTrue(
               ((IInventorySlot)var8.get(18)).getStack().is(Items.EMERALD) && ((IInventorySlot)var8.get(18)).getStack().getCount() == 17,
               "upgrade snapshot retained a live reference to the old output slot"
            );
            var0.assertValueEqual(var7.getEnergyContainer().getEnergy(), 54321L, "upgrade snapshot retained a live reference to the old energy container");
            var0.succeed();
         }
      );
   }
}
