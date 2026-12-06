package io.github.langqi99.mekanicalcreate.gametest;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.kinetics.millstone.MillingRecipe;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import io.github.langqi99.mekanicalcreate.MekanicalCreate;
import io.github.langqi99.mekanicalcreate.content.SimulationChamberBlockEntity;
import io.github.langqi99.mekanicalcreate.registry.ModBlocks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(MekanicalCreate.MOD_ID)
@PrefixGameTestTemplate(false)
public final class OutputReservationGameTests {
    private OutputReservationGameTests() {
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void outputStackAbove64StillAllowsProcessing(GameTestHelper helper) {
        ProcessingCase processing = findProcessingCase(helper);
        BlockPos pos = new BlockPos(1, 1, 1);
        prepareMachine(helper, pos, processing, 1);
        SimulationChamberBlockEntity machine = helper.getBlockEntity(pos);
        machine.getInventorySlots(null).get(18)
                .setStack(processing.output.copyWithCount(200));
        CreativeMotorBlockEntity motor = helper.getBlockEntity(pos.east());

        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(motor.hasNetwork(),
                        "the creative motor did not join the machine network"))
                .thenExecute(() -> motor.getOrCreateNetwork().updateCapacityFor(motor, 256))
                .thenWaitUntil(() -> {
                    ItemStack output = machine.getInventorySlots(null).get(18).getStack();
                    helper.assertTrue(output.getCount() > 200,
                            "the machine did not merge output into the existing oversized stack; output="
                                    + output.getCount() + ", input="
                                    + machine.getInputSlots().getFirst().getCount()
                                    + ", active=" + machine.getActiveLaneCount()
                                    + ", running=" + machine.getRunningLaneCount()
                                    + ", stressStarved=" + machine.isStressStarved()
                                    + ", cause=" + machine.stressStarveCause()
                                    + ", rpm=" + machine.clientStressRpm()
                                    + ", supply=" + machine.clientStressSupplySu()
                                    + ", demand=" + machine.clientStressDemandSu());
                    helper.assertTrue(machine.getInputSlots().getFirst().isEmpty(),
                            "the machine did not consume the reserved input");
                    helper.assertTrue(!machine.isOutputBlocked(),
                            "the machine reported a false output block");
                })
                .thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void fullOutputsBlockWithoutConsumingInput(GameTestHelper helper) {
        ProcessingCase processing = findProcessingCase(helper);
        BlockPos pos = new BlockPos(1, 1, 1);
        prepareMachine(helper, pos, processing, 1);
        SimulationChamberBlockEntity machine = helper.getBlockEntity(pos);
        List<net.minecraft.world.item.ItemStack> outputs = List.of(
                processing.output.copyWithCount(256),
                new ItemStack(Items.BARRIER, 256),
                new ItemStack(Items.STONE, 256),
                new ItemStack(Items.DIAMOND, 256));
        List<mekanism.api.inventory.IInventorySlot> slots = machine.getInventorySlots(null);
        for (int index = 0; index < outputs.size(); index++) {
            slots.get(18 + index).setStack(outputs.get(index));
        }
        CreativeMotorBlockEntity motor = helper.getBlockEntity(pos.east());

        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(motor.hasNetwork(),
                        "the creative motor did not join the machine network"))
                .thenExecute(() -> motor.getOrCreateNetwork().updateCapacityFor(motor, 256))
                .thenWaitUntil(() -> helper.assertTrue(machine.isOutputBlocked(),
                        "the full output inventory did not block the lane; input="
                                + machine.getInputSlots().getFirst().getCount()
                                + ", active=" + machine.getActiveLaneCount()
                                + ", running=" + machine.getRunningLaneCount()
                                + ", stressStarved=" + machine.isStressStarved()
                                + ", cause=" + machine.stressStarveCause()
                                + ", rpm=" + machine.clientStressRpm()
                                + ", supply=" + machine.clientStressSupplySu()
                                + ", demand=" + machine.clientStressDemandSu()))
                .thenExecute(() -> {
                    helper.assertValueEqual(machine.getInputSlots().getFirst().getCount(), 1,
                            "output blocking consumed the input");
                    helper.assertTrue(machine.getActiveLaneCount() > 0,
                            "the blocked processing lane was discarded");
                })
                .thenSucceed();
    }

    private static void prepareMachine(GameTestHelper helper, BlockPos pos,
                                       ProcessingCase processing, int inputCount) {
        BlockPos motorPos = pos.east();
        helper.setBlock(motorPos, AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.WEST));
        BlockState state = ModBlocks.ULTIMATE_MEKANICAL_FACTORY.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
        helper.setBlock(pos, state);
        SimulationChamberBlockEntity machine = helper.getBlockEntity(pos);
        machine.getModuleSlot().setStack(AllBlocks.MILLSTONE.asStack());
        machine.getInputSlots().getFirst().setStack(processing.input.copyWithCount(inputCount));
        machine.getEnergyContainer().setEnergy(50_000);
    }

    private static ProcessingCase findProcessingCase(GameTestHelper helper) {
        List<MillingRecipe> recipes = helper.getLevel().getRecipeManager()
                .getAllRecipesFor(AllRecipeTypes.MILLING.getType()).stream()
                .map(holder -> holder.value())
                .filter(MillingRecipe.class::isInstance)
                .map(MillingRecipe.class::cast)
                .toList();
        for (MillingRecipe recipe : recipes) {
            if (recipe.getIngredients().size() != 1 || recipe.getRollableResults().size() != 1
                    || recipe.getRollableResults().getFirst().getChance() < 1.0F) {
                continue;
            }
            ItemStack[] choices = recipe.getIngredients().getFirst().getItems();
            if (choices.length == 0) {
                continue;
            }
            ItemStack input = choices[0].copyWithCount(1);
            long matchingRecipes = recipes.stream()
                    .filter(candidate -> candidate.getIngredients().size() == 1
                            && candidate.getIngredients().getFirst().test(input))
                    .count();
            if (matchingRecipes == 1) {
                ItemStack output = recipe.getRollableResults().getFirst().getStack();
                if (!output.isEmpty()) {
                    return new ProcessingCase(input, output);
                }
            }
        }
        throw new IllegalStateException("No unique guaranteed milling recipe is available for GameTest");
    }

    private record ProcessingCase(ItemStack input, ItemStack output) {
    }
}
