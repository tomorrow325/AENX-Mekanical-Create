package io.github.langqi99.aenx_mekanical_create.content;

import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.kinetics.fan.processing.AllFanProcessingTypes;
import com.simibubi.create.content.kinetics.fan.processing.FanProcessingType;
import com.simibubi.create.infrastructure.config.AllConfigs;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;

final class FanProcessingPolicy {
   static final int ITEMS_PER_TIME_STEP = 16;
   static final int OUTPUT_SLOT_COUNT = 4;

   private FanProcessingPolicy() {
   }

   static Optional<FanProcessingPolicy.Mode> modeFor(ItemStack var0) {
      if (var0.is(Items.WATER_BUCKET)) {
         return Optional.of(FanProcessingPolicy.Mode.SPLASHING);
      } else if (var0.is(Items.SOUL_CAMPFIRE)) {
         return Optional.of(FanProcessingPolicy.Mode.HAUNTING);
      } else if (var0.is(Items.CAMPFIRE)) {
         return Optional.of(FanProcessingPolicy.Mode.SMOKING);
      } else {
         return var0.is(Items.LAVA_BUCKET) ? Optional.of(FanProcessingPolicy.Mode.BLASTING) : Optional.empty();
      }
   }

   static Optional<FanProcessingPolicy.Mode> highestPriorityMode(List<ItemStack> var0) {
      return var0.stream().map(FanProcessingPolicy::modeFor).flatMap(Optional::stream).max(Comparator.comparingInt(var0x -> var0x.fanType().getPriority()));
   }

   static boolean isSupportedCondition(ItemStack var0) {
      return modeFor(var0).isPresent();
   }

   static int batchDuration(int var0) {
      int var1 = (Integer)AllConfigs.server().kinetics.fanProcessingTime.get();
      return batchDuration(var1, var0);
   }

   static int batchDuration(int var0, int var1) {
      int var2 = Math.max(1, (Math.max(1, var1) - 1) / 16 + 1);
      long var3 = Math.max(0L, (long)var0) * (long)var2 + 1L;
      return (int)Math.max(1L, Math.min(2147483647L, var3));
   }

   static int rotationIndex(long var0, int var2, int var3) {
      if (var3 <= 0) {
         throw new IllegalArgumentException("optionCount must be positive");
      } else {
         return Math.floorMod(var0 + (long)var2, var3);
      }
   }

   static boolean shouldSnapshotAtCompletion(boolean var0, boolean var1, boolean var2) {
      return var0 && var1 && !var2;
   }

   static boolean shouldReserveOutputsBeforeProgress(boolean var0, boolean var1) {
      return var0 || var1;
   }

   static int progressAfterOutputBlock(boolean var0, int var1) {
      return var0 ? 0 : var1;
   }

   static enum Mode {
      SPLASHING(Items.WATER_BUCKET, AllFanProcessingTypes.SPLASHING, List.of(AllRecipeTypes.SPLASHING.getType())),
      HAUNTING(Items.SOUL_CAMPFIRE, AllFanProcessingTypes.HAUNTING, List.of(AllRecipeTypes.HAUNTING.getType())),
      SMOKING(Items.CAMPFIRE, AllFanProcessingTypes.SMOKING, List.of(RecipeType.SMOKING)),
      BLASTING(Items.LAVA_BUCKET, AllFanProcessingTypes.BLASTING, List.of(RecipeType.SMELTING, RecipeType.BLASTING));

      private final Item conditionItem;
      private final FanProcessingType fanType;
      private final List<RecipeType<?>> recipeTypes;

      private Mode(Item nullxx, FanProcessingType nullxxx, List<RecipeType<?>> nullxxxx) {
         this.conditionItem = nullxx;
         this.fanType = nullxxx;
         this.recipeTypes = List.copyOf(nullxxxx);
      }

      ItemStack conditionStack() {
         return new ItemStack(this.conditionItem);
      }

      FanProcessingType fanType() {
         return this.fanType;
      }

      List<RecipeType<?>> recipeTypes() {
         return this.recipeTypes;
      }

      boolean allows(RecipeType<?> var1) {
         return this.recipeTypes.stream().anyMatch(var1x -> var1x == var1);
      }
   }
}
