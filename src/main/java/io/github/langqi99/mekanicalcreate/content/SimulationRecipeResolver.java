package io.github.langqi99.aenx_mekanical_create.content;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.kinetics.deployer.DeployerApplicationRecipe;
import com.simibubi.create.content.kinetics.deployer.ManualApplicationRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe;
import com.simibubi.create.content.processing.sequenced.SequencedRecipe;
import com.simibubi.create.foundation.recipe.RecipeApplier;
import io.github.langqi99.aenx_mekanical_create.MekanicalConfig;
import io.github.langqi99.aenx_mekanical_create.MekanicalCreate;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.LongAdder;
import java.util.function.BiFunction;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.fluid.IExtendedFluidTank;
import mekanism.api.inventory.IInventorySlot;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmokingRecipe;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;
import org.jetbrains.annotations.Nullable;

public final class SimulationRecipeResolver {
   private static final int DEFAULT_DURATION = 100;
   private static final int MAX_NATIVE_CHARGING_DURATION = 1000000;
   private static final int RESOLUTION_CACHE_SIZE = 1024;
   private static final Map<RecipeManager, Map<SimulationRecipeResolver.CandidateCacheKey, SimulationRecipeResolver.CandidateCatalog>> CANDIDATE_CACHE = new WeakHashMap<>();
   private static final Map<RecipeManager, BoundedLruCache<SimulationRecipeResolver.ResolutionCacheKey, SimulationRecipeResolver.CachedResolution>> RESOLUTION_CACHE = new WeakHashMap<>();
   private static final SimulationRecipeResolver.ResolverDiagnostics DIAGNOSTICS = new SimulationRecipeResolver.ResolverDiagnostics();
   private static long cacheEpoch;

   private SimulationRecipeResolver() {
   }

   public static synchronized void clearCache() {
      CANDIDATE_CACHE.clear();
      RESOLUTION_CACHE.clear();
      CreateSifterCompat.clearCache();
      cacheEpoch++;
   }

   static synchronized long cacheEpoch() {
      return cacheEpoch;
   }

   public static void prewarm(Level var0) {
      for (ItemStack var3 : List.of(
         AllBlocks.DEPLOYER.asStack(),
         AllBlocks.MECHANICAL_PRESS.asStack(),
         AllBlocks.MECHANICAL_SAW.asStack(),
         AllBlocks.MILLSTONE.asStack(),
         AllBlocks.CRUSHING_WHEEL.asStack(),
         AllBlocks.MECHANICAL_CRAFTER.asStack()
      )) {
         prewarmCatalog(var0, var3, ItemStack.EMPTY, false);
         prewarmCatalog(var0, var3, ItemStack.EMPTY, true);
      }

      for (ItemStack var10 : List.of(
         new ItemStack(Items.WATER_BUCKET), new ItemStack(Items.SOUL_CAMPFIRE), new ItemStack(Items.CAMPFIRE), new ItemStack(Items.LAVA_BUCKET)
      )) {
         prewarmCatalog(var0, AllBlocks.ENCASED_FAN.asStack(), var10, false);
         prewarmCatalog(var0, AllBlocks.ENCASED_FAN.asStack(), var10, true);
      }

      for (ItemStack var11 : List.of(AllBlocks.MECHANICAL_MIXER.asStack(), AllBlocks.SPOUT.asStack(), AllBlocks.ITEM_DRAIN.asStack())) {
         prewarmCatalog(var0, var11, ItemStack.EMPTY, true);
      }

      for (ItemStack var12 : CreateSifterCompat.sifterModules()) {
         for (ItemStack var5 : CreateSifterCompat.meshes(var0)) {
            prewarmCatalog(var0, var12, var5, false);
            prewarmCatalog(var0, var12, var5, true);
         }
      }

      for (CreateFamilyRecipeDiscovery.DynamicModuleProfile var13 : CreateFamilyRecipeDiscovery.profiles(var0)) {
         if (!CreateSifterCompat.isSifterModule(var13.module())) {
            if (var13.supports(false)) {
               prewarmCatalog(var0, var13.module(), ItemStack.EMPTY, false);
            }

            if (var13.supports(true)) {
               prewarmCatalog(var0, var13.module(), ItemStack.EMPTY, true);
            }
         }
      }
   }

   private static void prewarmCatalog(Level var0, ItemStack var1, ItemStack var2, boolean var3) {
      try {
         candidateCatalog(var0, var1, var2, var3);
      } catch (RuntimeException | LinkageError var5) {
         MekanicalCreate.LOGGER.warn("Could not prewarm recipe catalog for {}", BuiltInRegistries.ITEM.getKey(var1.getItem()), var5);
      }
   }

   public static SimulationRecipeResolver.DiagnosticsSnapshot diagnostics() {
      return DIAGNOSTICS.snapshot();
   }

   public static void resetDiagnostics() {
      DIAGNOSTICS.reset();
   }

   static void recordDebounceDeferral() {
      DIAGNOSTICS.debounceDeferrals.increment();
   }

   static void recordReloadDeferral() {
      DIAGNOSTICS.reloadDeferrals.increment();
   }

   static Optional<SimulationRecipeResolver.ExecutionPlan> resolve(
      Level var0,
      ItemStack var1,
      ItemStack var2,
      List<? extends IInventorySlot> var3,
      List<? extends IExtendedFluidTank> var4,
      boolean var5,
      RecipeRoundRobinState var6
   ) {
      if (!var1.isEmpty() && isSupportedModule(var0, var1, var5)) {
         List var7 = var3.stream().map(IInventorySlot::getStack).toList();
         if (var1.is(AllBlocks.ENCASED_FAN.asItem())) {
            return FanProcessingPolicy.modeFor(var2).flatMap(var4x -> resolveFanBatch(var0, var7, var4x, var5, var6));
         } else {
            ArrayList var8 = new ArrayList<>(candidateCatalog(var0, var1, var2, var5).candidatesFor(var7));
            addNativeItemChargingCandidates(var8, var0, var1, var7);
            List var9 = var2.isEmpty() ? List.of(var1) : List.of(var1, var2);
            return resolve(
               var0, var3, var4, var7, var8, new SimulationRecipeResolver.ResolverContext(SimulationRecipeResolver.ItemPoolKey.create(var9), var5), var6
            );
         }
      } else {
         return Optional.empty();
      }
   }

   static Optional<SimulationRecipeResolver.ExecutionPlan> resolveFanCompletion(
      Level var0, ItemStack var1, ItemStack var2, List<? extends IInventorySlot> var3, List<ItemStack> var4, boolean var5, RecipeRoundRobinState var6
   ) {
      if (!var1.is(AllBlocks.ENCASED_FAN.asItem())) {
         return Optional.empty();
      } else {
         List var7 = var3.stream().map(IInventorySlot::getStack).toList();
         return FanProcessingPolicy.modeFor(var2).flatMap(var5x -> resolveFanBatch(var0, var7, var5x, var5, var6, var4));
      }
   }

   static Optional<SimulationRecipeResolver.ExecutionPlan> resolve(
      Level var0,
      List<? extends IInventorySlot> var1,
      List<? extends IInventorySlot> var2,
      List<? extends IExtendedFluidTank> var3,
      boolean var4,
      RecipeRoundRobinState var5
   ) {
      List var6 = distinctStacks(var1.stream().<ItemStack>map(IInventorySlot::getStack).filter(var0x -> !var0x.isEmpty()).toList());
      List var7 = var6.stream().filter(SimulationRecipeResolver::isSupportedCondition).toList();
      Optional var8 = var6.stream().anyMatch(var0x -> var0x.is(AllBlocks.ENCASED_FAN.asItem()))
         ? FanProcessingPolicy.highestPriorityMode(var7)
         : Optional.empty();
      ArrayList var9 = new ArrayList();
      List var10 = var2.stream().map(IInventorySlot::getStack).toList();
      if (var8.isPresent()) {
         Optional var11 = resolveFanBatch(var0, var10, (FanProcessingPolicy.Mode)var8.orElseThrow(), var4, var5);
         if (var11.isPresent()) {
            return var11;
         }
      }

      Iterator var15 = var6.iterator();

      while (true) {
         ItemStack var12;
         label49:
         while (true) {
            if (!var15.hasNext()) {
               return resolve(
                  var0, var2, var3, var10, var9, new SimulationRecipeResolver.ResolverContext(SimulationRecipeResolver.ItemPoolKey.create(var6), var4), var5
               );
            }

            var12 = (ItemStack)var15.next();
            if (isSupportedModule(var0, var12, var4)) {
               if (!var12.is(AllBlocks.ENCASED_FAN.asItem()) && !CreateSifterCompat.isSifterModule(var12)) {
                  var9.addAll(candidateCatalog(var0, var12, ItemStack.EMPTY, var4).candidatesFor(var10));
                  break;
               }

               if (!var12.is(AllBlocks.ENCASED_FAN.asItem())) {
                  Iterator var13 = var7.iterator();

                  while (true) {
                     if (!var13.hasNext()) {
                        break label49;
                     }

                     ItemStack var14 = (ItemStack)var13.next();
                     if (isCompatibleCondition(var12, var14)) {
                        var9.addAll(candidateCatalog(var0, var12, var14, var4).candidatesFor(var10));
                     }
                  }
               }
            }
         }

         addNativeItemChargingCandidates(var9, var0, var12, var10);
      }
   }

   static Optional<SimulationRecipeResolver.ExecutionPlan> resolveFanCompletion(
      Level var0, List<? extends IInventorySlot> var1, List<? extends IInventorySlot> var2, List<ItemStack> var3, boolean var4, RecipeRoundRobinState var5
   ) {
      List var6 = distinctStacks(var1.stream().<ItemStack>map(IInventorySlot::getStack).filter(var0x -> !var0x.isEmpty()).toList());
      if (var6.stream().noneMatch(var0x -> var0x.is(AllBlocks.ENCASED_FAN.asItem()))) {
         return Optional.empty();
      } else {
         List var7 = var6.stream().filter(SimulationRecipeResolver::isSupportedCondition).toList();
         List var8 = var2.stream().map(IInventorySlot::getStack).toList();
         return FanProcessingPolicy.highestPriorityMode(var7).flatMap(var5x -> resolveFanBatch(var0, var8, var5x, var4, var5, var3));
      }
   }

   private static Optional<SimulationRecipeResolver.ExecutionPlan> resolve(
      Level var0,
      List<? extends IInventorySlot> var1,
      List<? extends IExtendedFluidTank> var2,
      List<ItemStack> var3,
      List<SimulationRecipeResolver.Candidate> var4,
      SimulationRecipeResolver.ResolverContext var5,
      RecipeRoundRobinState var6
   ) {
      List var7 = var2.stream().map(var0x -> var0x.getFluid().copy()).toList();
      int var8 = var3.stream().mapToInt(ItemStack::getCount).sum();
      int var9 = var7.stream().mapToInt(FluidStack::getAmount).sum();
      SimulationRecipeResolver.ResolutionCacheKey var10 = new SimulationRecipeResolver.ResolutionCacheKey(
         var5, SimulationRecipeResolver.ItemPoolKey.create(var3), SimulationRecipeResolver.FluidPoolKey.create(var7)
      );
      SimulationRecipeResolver.CachedResolution var11 = getCachedResolution(var0.getRecipeManager(), var10);
      if (var11 != null) {
         DIAGNOSTICS.resolutionCacheHits.increment();
         if (var11.candidates.isEmpty()) {
            return Optional.empty();
         }

         List var12 = var11.candidates.stream().map(var4x -> match(var4x, var3, var7, var8, var9).orElse(null)).filter(Objects::nonNull).toList();
         if (var12.size() == var11.candidates.size()) {
            return Optional.of(createPlan(var0, selectMatch(var12, var6)));
         }

         removeCachedResolution(var0.getRecipeManager(), var10);
      }

      DIAGNOSTICS.resolutionCacheMisses.increment();
      DIAGNOSTICS.fullSearches.increment();
      long var18 = System.nanoTime();
      ArrayList var14 = new ArrayList();

      for (SimulationRecipeResolver.Candidate var16 : var4) {
         DIAGNOSTICS.candidatesConsidered.increment();
         if (!canPossiblyMatch(var16, var3, var7, var8, var9)) {
            DIAGNOSTICS.quickRejects.increment();
         } else {
            DIAGNOSTICS.exactChecks.increment();
            SimulationRecipeResolver.CandidateMatch var17 = match(var16, var3, var7, var8, var9).orElse(null);
            if (var17 != null) {
               var14.add(var17);
            }
         }
      }

      if (var14.isEmpty()) {
         putCachedResolution(var0.getRecipeManager(), var10, SimulationRecipeResolver.CachedResolution.NO_MATCH);
         DIAGNOSTICS.noMatches.increment();
         DIAGNOSTICS.recordSearchTime(System.nanoTime() - var18);
         return Optional.empty();
      } else {
         HighestPriorityRoundRobin.Selection var19 = selectMatch(var14, var6);
         List var20 = var14.stream()
            .filter(
               var1x -> SimulationRecipeResolver.CandidateMatch.PREFERENCE_ORDER.compare(var1x, (SimulationRecipeResolver.CandidateMatch)var19.value()) == 0
            )
            .map(SimulationRecipeResolver.CandidateMatch::candidate)
            .sorted(Comparator.comparing(var0x -> var0x.id.toString()))
            .toList();
         putCachedResolution(var0.getRecipeManager(), var10, new SimulationRecipeResolver.CachedResolution(var20));
         DIAGNOSTICS.recordSearchTime(System.nanoTime() - var18);
         return Optional.of(createPlan(var0, var19));
      }
   }

   private static HighestPriorityRoundRobin.Selection<SimulationRecipeResolver.CandidateMatch> selectMatch(
      List<SimulationRecipeResolver.CandidateMatch> var0, RecipeRoundRobinState var1
   ) {
      return HighestPriorityRoundRobin.select(var0, SimulationRecipeResolver.CandidateMatch.PREFERENCE_ORDER, var0x -> var0x.candidate.id.toString(), var1);
   }

   @Nullable
   private static synchronized SimulationRecipeResolver.CachedResolution getCachedResolution(
      RecipeManager var0, SimulationRecipeResolver.ResolutionCacheKey var1
   ) {
      BoundedLruCache var2 = RESOLUTION_CACHE.get(var0);
      return var2 == null ? null : (SimulationRecipeResolver.CachedResolution)var2.get(var1);
   }

   private static synchronized void putCachedResolution(
      RecipeManager var0, SimulationRecipeResolver.ResolutionCacheKey var1, SimulationRecipeResolver.CachedResolution var2
   ) {
      RESOLUTION_CACHE.computeIfAbsent(var0, var0x -> new BoundedLruCache<>(1024)).put(var1, var2);
   }

   private static synchronized void removeCachedResolution(RecipeManager var0, SimulationRecipeResolver.ResolutionCacheKey var1) {
      BoundedLruCache var2 = RESOLUTION_CACHE.get(var0);
      if (var2 != null) {
         var2.remove(var1);
      }
   }

   private static SimulationRecipeResolver.ExecutionPlan createPlan(
      Level var0, HighestPriorityRoundRobin.Selection<SimulationRecipeResolver.CandidateMatch> var1
   ) {
      SimulationRecipeResolver.CandidateMatch var2 = (SimulationRecipeResolver.CandidateMatch)var1.value();
      List var3 = var2.candidate.resultFactory.apply(var0, var2.match);
      return new SimulationRecipeResolver.ExecutionPlan(
         var2.candidate.id,
         var2.candidate.duration,
         var2.candidate.energyPerTick,
         var2.match.stackUses,
         var2.match.catalystUses,
         var2.match.fluidUses,
         var3,
         var2.candidate.fluidOutputs,
         var2.candidate,
         var1.group()
      );
   }

   private static Optional<SimulationRecipeResolver.ExecutionPlan> resolveFanBatch(
      Level var0, List<ItemStack> var1, FanProcessingPolicy.Mode var2, boolean var3, RecipeRoundRobinState var4
   ) {
      return resolveFanBatch(var0, var1, var2, var3, var4, List.of());
   }

   private static Optional<SimulationRecipeResolver.ExecutionPlan> resolveFanBatch(
      Level var0, List<ItemStack> var1, FanProcessingPolicy.Mode var2, boolean var3, RecipeRoundRobinState var4, List<ItemStack> var5
   ) {
      List var6 = candidateCatalog(var0, AllBlocks.ENCASED_FAN.asStack(), var2.conditionStack(), var3)
         .candidatesFor(var1)
         .stream()
         .filter(SimulationRecipeResolver.Candidate::isFanProcessing)
         .toList();
      if (var6.isEmpty()) {
         return Optional.empty();
      } else {
         ArrayList var7 = new ArrayList();
         ArrayList var8 = new ArrayList();
         ArrayList var9 = new ArrayList();
         HashMap var10 = new HashMap();
         SimulationRecipeResolver.Candidate var11 = null;
         int var12 = 1;
         long var13 = 1L;
         FanOutputCapacity var15 = new FanOutputCapacity(4, var5);

         for (int var16 = 0; var16 < var1.size(); var16++) {
            ItemStack var17 = (ItemStack)var1.get(var16);
            if (!var17.isEmpty()) {
               ArrayList var18 = new ArrayList();

               for (SimulationRecipeResolver.Candidate var20 : var6) {
                  if (var20.requirements.size() == 1
                     && var20.requirements.getFirst().consumed
                     && var20.requirements.getFirst().count == 1
                     && var20.requirements.getFirst().test(var17)) {
                     SimulationRecipeResolver.Match var21 = fanUnitMatch(var20, var16, var17);
                     var18.add(new SimulationRecipeResolver.CandidateMatch(var20, var21, var17.getCount()));
                  }
               }

               if (!var18.isEmpty()) {
                  var18.removeIf(var3x -> isSuppressedBulkBlastingRecipe(var0, var2, var17, var3x.candidate));
                  if (!var18.isEmpty()) {
                     HighestPriorityRoundRobin.Selection var30 = selectMatch(var18, var4);
                     List var31 = var18.stream()
                        .filter(
                           var1x -> SimulationRecipeResolver.CandidateMatch.PREFERENCE_ORDER
                                    .compare(var1x, (SimulationRecipeResolver.CandidateMatch)var30.value())
                                 == 0
                        )
                        .sorted(Comparator.comparing(var0x -> var0x.candidate.id.toString()))
                        .toList();
                     String var32 = var30.group();
                     int var22 = var32 == null ? 0 : var10.getOrDefault(var32, 0);
                     int var23 = 0;

                     while (var23 < var17.getCount()) {
                        SimulationRecipeResolver.Candidate var24;
                        if (var32 == null) {
                           var24 = ((SimulationRecipeResolver.CandidateMatch)var30.value()).candidate;
                        } else {
                           int var25 = FanProcessingPolicy.rotationIndex(var4.cursor(var32), var22 + var23, var31.size());
                           var24 = ((SimulationRecipeResolver.CandidateMatch)var31.get(var25)).candidate;
                        }

                        SimulationRecipeResolver.Match var33 = fanUnitMatch(var24, var16, var17);
                        StackedOutputCapacity.Admission var26 = var15.admit(fanPossibleResults(var24), () -> rollFanResults(var0, var24, var33), var11 != null);
                        if (var26.status() == StackedOutputCapacity.AdmissionStatus.STOPPED) {
                           break;
                        }

                        List var27 = (List)var26.value().orElseThrow();
                        if (var26.status() == StackedOutputCapacity.AdmissionStatus.BLOCKED) {
                           return Optional.of(new SimulationRecipeResolver.FanBlockedOperation(var16, var17.copyWithCount(1), var24, var27, var32).toPlan());
                        }

                        var23++;

                        for (ItemStack var29 : var27) {
                           addStacked(var8, var29.copy());
                        }

                        if (var32 != null) {
                           var9.add(var32);
                        }

                        if (var11 == null) {
                           var11 = var24;
                        }

                        var13 = Math.max(var13, var24.energyPerTick);
                     }

                     if (var23 > 0) {
                        var7.add(new SimulationRecipeResolver.StackUse(var16, var23, var17.copyWithCount(1)));
                        var12 = Math.max(var12, FanProcessingPolicy.batchDuration(var23));
                        if (var32 != null) {
                           var10.merge(var32, var23, Integer::sum);
                        }
                     }
                  }
               }
            }
         }

         return var11 == null
            ? Optional.empty()
            : Optional.of(new SimulationRecipeResolver.ExecutionPlan(var11.id, var12, var13, var7, List.of(), List.of(), var8, List.of(), var11, var9));
      }
   }

   private static List<ItemStack> fanPossibleResults(SimulationRecipeResolver.Candidate var0) {
      return var0.displayOutputs.stream().filter(var0x -> var0x.chance > 0.0F).map(var0x -> var0x.stack.copy()).toList();
   }

   private static List<ItemStack> rollFanResults(Level var0, SimulationRecipeResolver.Candidate var1, SimulationRecipeResolver.Match var2) {
      ArrayList var3 = new ArrayList();

      for (ItemStack var5 : var1.resultFactory.apply(var0, var2)) {
         if (!var5.isEmpty()) {
            addStacked(var3, var5.copy());
         }
      }

      return var3;
   }

   private static SimulationRecipeResolver.Match fanUnitMatch(SimulationRecipeResolver.Candidate var0, int var1, ItemStack var2) {
      SimulationRecipeResolver.Match var3 = new SimulationRecipeResolver.Match(
         List.of(new SimulationRecipeResolver.StackUse(var1, 1, var2.copyWithCount(1))), List.of(), List.of(var2.copyWithCount(1))
      );
      var3.candidate = var0;
      return var3;
   }

   private static boolean isSuppressedBulkBlastingRecipe(Level var0, FanProcessingPolicy.Mode var1, ItemStack var2, SimulationRecipeResolver.Candidate var3) {
      return var1 == FanProcessingPolicy.Mode.BLASTING && !var3.displayOutputs.isEmpty()
         ? var0.getRecipeManager()
            .getRecipeFor(RecipeType.SMOKING, new SingleRecipeInput(var2.copyWithCount(1)), var0)
            .filter(AllRecipeTypes.CAN_BE_AUTOMATED)
            .<SmokingRecipe>map(RecipeHolder::value)
            .map(var1x -> var1x.getResultItem(var0.registryAccess()))
            .filter(var0x -> !var0x.isEmpty())
            .map(var1x -> ItemStack.isSameItem(var1x, var3.displayOutputs.getFirst().stack))
            .orElse(false)
         : false;
   }

   private static boolean canPossiblyMatch(SimulationRecipeResolver.Candidate var0, List<ItemStack> var1, List<FluidStack> var2, int var3, int var4) {
      if (var3 >= var0.consumedPerRun() && var4 >= var0.fluidConsumedPerRun()) {
         for (SimulationRecipeResolver.Requirement var6 : var0.requirements) {
            int var7 = 0;

            for (ItemStack var9 : var1) {
               if (!var9.isEmpty() && var6.test(var9)) {
                  var7 += var6.consumed ? var9.getCount() : 1;
                  if (var7 >= var6.count) {
                     break;
                  }
               }
            }

            if (var7 < var6.count) {
               return false;
            }
         }

         for (SimulationRecipeResolver.FluidRequirement var11 : var0.fluidRequirements) {
            int var12 = 0;

            for (FluidStack var14 : var2) {
               if (!var14.isEmpty() && var11.ingredient.ingredient().test(var14)) {
                  var12 += var14.getAmount();
                  if (var12 >= var11.ingredient.amount()) {
                     break;
                  }
               }
            }

            if (var12 < var11.ingredient.amount()) {
               return false;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   private static List<ItemStack> distinctStacks(List<ItemStack> var0) {
      ArrayList var1 = new ArrayList();

      for (ItemStack var3 : var0) {
         if (var1.stream().noneMatch(var1x -> ItemStack.isSameItemSameComponents(var1x, var3))) {
            var1.add(var3.copyWithCount(1));
         }
      }

      return var1;
   }

   static boolean isSupportedModule(Level var0, ItemStack var1, boolean var2) {
      boolean var3 = var1.is(AllBlocks.DEPLOYER.asItem())
         || var1.is(AllBlocks.MECHANICAL_SAW.asItem())
         || var1.is(AllBlocks.MECHANICAL_PRESS.asItem())
         || var1.is(AllBlocks.MILLSTONE.asItem())
         || var1.is(AllBlocks.CRUSHING_WHEEL.asItem())
         || var1.is(AllBlocks.ENCASED_FAN.asItem())
         || var1.is(AllBlocks.MECHANICAL_CRAFTER.asItem());
      boolean var4 = var2 && (var1.is(AllBlocks.MECHANICAL_MIXER.asItem()) || var1.is(AllBlocks.SPOUT.asItem()) || var1.is(AllBlocks.ITEM_DRAIN.asItem()));
      return var3
         || var4
         || CreateSifterCompat.isSifterModule(var1)
         || CreateFamilyRecipeDiscovery.profile(var0, var1).filter(var1x -> var1x.supports(var2)).isPresent();
   }

   static boolean isSupportedCondition(ItemStack var0) {
      return FanProcessingPolicy.isSupportedCondition(var0) || CreateSifterCompat.isMesh(var0);
   }

   static boolean isCompatibleCondition(ItemStack var0, ItemStack var1) {
      if (var0.is(AllBlocks.ENCASED_FAN.asItem())) {
         return FanProcessingPolicy.isSupportedCondition(var1);
      } else {
         return CreateSifterCompat.isSifterModule(var0) ? CreateSifterCompat.isMesh(var1) : var1.isEmpty();
      }
   }

   public static List<SimulationRecipeResolver.DisplayRecipe> getDisplayRecipes(Level var0, boolean var1) {
      long var2 = System.nanoTime();
      long var4 = 0L;
      int var6 = 0;
      ArrayList var7 = new ArrayList();
      ArrayList var8 = new ArrayList<>(
         List.of(
            AllBlocks.DEPLOYER.asStack(),
            AllBlocks.MECHANICAL_PRESS.asStack(),
            AllBlocks.MECHANICAL_SAW.asStack(),
            AllBlocks.MILLSTONE.asStack(),
            AllBlocks.CRUSHING_WHEEL.asStack(),
            AllBlocks.MECHANICAL_CRAFTER.asStack()
         )
      );
      if (var1) {
         var8.add(AllBlocks.MECHANICAL_MIXER.asStack());
         var8.add(AllBlocks.SPOUT.asStack());
         var8.add(AllBlocks.ITEM_DRAIN.asStack());
      }

      for (ItemStack var10 : var8) {
         appendDisplayRecipes(var7, collectCandidates(var0, var10, ItemStack.EMPTY, var1), var10, ItemStack.EMPTY);
      }

      ItemStack var15 = AllBlocks.ENCASED_FAN.asStack();

      for (ItemStack var11 : List.of(
         new ItemStack(Items.WATER_BUCKET), new ItemStack(Items.SOUL_CAMPFIRE), new ItemStack(Items.CAMPFIRE), new ItemStack(Items.LAVA_BUCKET)
      )) {
         appendDisplayRecipes(var7, collectCandidates(var0, var15, var11, var1), var15, var11);
      }

      for (ItemStack var19 : CreateSifterCompat.sifterModules()) {
         for (ItemStack var13 : CreateSifterCompat.meshes(var0)) {
            appendDisplayRecipes(var7, collectCandidates(var0, var19, var13, var1), var19, var13);
         }
      }

      for (CreateFamilyRecipeDiscovery.DynamicModuleProfile var20 : CreateFamilyRecipeDiscovery.profiles(var0)) {
         if (CreateSifterCompat.isSifterModule(var20.module())) {
            for (ItemStack var24 : CreateSifterCompat.meshes(var0)) {
               appendDisplayRecipes(var7, collectCandidates(var0, var20.module(), var24, var1), var20.module(), var24);
            }
         } else if (var20.supports(var1)) {
            ArrayList var21 = new ArrayList<>(collectCandidates(var0, var20.module(), ItemStack.EMPTY, var1));
            if (var20.chargesItems() && MekanicalConfig.fullJeiRecipes()) {
               long var23 = System.nanoTime();
               addNativeItemChargingCandidates(
                  var21,
                  var0,
                  var20.module(),
                  BuiltInRegistries.ITEM.stream().map(var0x -> var0x.getDefaultInstance()).filter(var0x -> !var0x.isEmpty()).toList()
               );
               var4 += System.nanoTime() - var23;
               var6++;
            }

            appendDisplayRecipes(var7, var21, var20.module(), ItemStack.EMPTY);
         }
      }

      MekanicalCreate.LOGGER
         .info(
            "JEI display build ({}): {} displays in {} ms (item-charging {} ms over {} module(s), fullJeiRecipes={})",
            new Object[]{
               var1 ? "fluid" : "item", var7.size(), nanosToMillis(System.nanoTime() - var2), nanosToMillis(var4), var6, MekanicalConfig.fullJeiRecipes()
            }
         );
      return List.copyOf(var7);
   }

   private static long nanosToMillis(long var0) {
      return Math.max(0L, Math.round((double)var0 / 1000000.0));
   }

   public static List<ItemStack> chargingModules(Level var0) {
      ArrayList var1 = new ArrayList();
      LinkedHashSet var2 = new LinkedHashSet();

      for (CreateFamilyRecipeDiscovery.DynamicModuleProfile var4 : CreateFamilyRecipeDiscovery.profiles(var0)) {
         if (var4.chargesItems() && var2.add(var4.module().getItem())) {
            var1.add(var4.module().copyWithCount(1));
         }
      }

      return List.copyOf(var1);
   }

   private static void addNativeItemChargingCandidates(List<SimulationRecipeResolver.Candidate> var0, Level var1, ItemStack var2, List<ItemStack> var3) {
      Optional var4 = CreateFamilyRecipeDiscovery.profile(var1, var2);
      if (!var4.isEmpty() && ((CreateFamilyRecipeDiscovery.DynamicModuleProfile)var4.get()).chargesItems()) {
         long var5 = NativeRecipeEnergy.itemChargingRate(var2);

         for (ItemStack var8 : distinctStacks(var3.stream().filter(var0x -> !var0x.isEmpty()).toList())) {
            SimulationRecipeResolver.EnergyChargePlan var9 = energyChargePlan(var8, var5);
            if (var9 != null) {
               ResourceLocation var10 = BuiltInRegistries.ITEM.getKey(var8.getItem());
               String var11 = "native_item_charging_"
                  + ((CreateFamilyRecipeDiscovery.DynamicModuleProfile)var4.get()).moduleId().getNamespace()
                  + "_"
                  + ((CreateFamilyRecipeDiscovery.DynamicModuleProfile)var4.get()).moduleId().getPath().replace('/', '_');
               SimulationRecipeResolver.Requirement var12 = new SimulationRecipeResolver.Requirement(
                  Ingredient.of(new ItemLike[]{var8.getItem()}), 1, true, 0, var8.copyWithCount(1)
               );
               var0.add(
                  new SimulationRecipeResolver.Candidate(
                     derivedId(var10, var11),
                     "native_item_charging",
                     List.of(var12),
                     List.of(),
                     List.of(new SimulationRecipeResolver.DisplayOutput(var9.output(), 1.0F)),
                     List.of(),
                     0,
                     1,
                     1,
                     60,
                     var9.duration(),
                     (var1x, var2x) -> List.of(var9.output().copy()),
                     var9.energyPerTick()
                  )
               );
            }
         }
      }
   }

   @Nullable
   private static SimulationRecipeResolver.EnergyChargePlan energyChargePlan(ItemStack var0, long var1) {
      ItemStack var3 = var0.copyWithCount(1);
      IEnergyStorage var4 = (IEnergyStorage)var3.getCapability(EnergyStorage.ITEM);
      if (var4 != null && var4.canReceive()) {
         int var5 = var4.getEnergyStored();
         int var6 = var4.getMaxEnergyStored();
         if (var6 <= var5) {
            return null;
         } else {
            int var7 = (int)Math.min(2147483647L, Math.max(1L, var1));
            int var8 = var4.receiveEnergy(var7, true);
            if (var8 <= 0) {
               return null;
            } else {
               long var9 = (long)var6 - (long)var5;
               long var11 = 1L + (var9 - 1L) / (long)var8;
               if (var11 > 1000000L) {
                  return null;
               } else {
                  int var13 = (int)var11;
                  long var14 = 0L;

                  for (int var16 = 0; var16 < var13; var16++) {
                     int var17 = var4.receiveEnergy(var7, false);
                     if (var17 <= 0) {
                        break;
                     }

                     var14 += (long)var17;
                  }

                  if (var14 <= 0L) {
                     return null;
                  } else {
                     int var19 = (int)Math.min(2147483647L, 1L + (var14 - 1L) / (long)var8);
                     long var20 = 1L + (var14 - 1L) / (long)var19;
                     return new SimulationRecipeResolver.EnergyChargePlan(var3, var19, var20);
                  }
               }
            }
         }
      } else {
         return null;
      }
   }

   private static void appendDisplayRecipes(
      List<SimulationRecipeResolver.DisplayRecipe> var0, List<SimulationRecipeResolver.Candidate> var1, ItemStack var2, ItemStack var3
   ) {
      ResourceLocation var4 = BuiltInRegistries.ITEM.getKey(var2.getItem());
      String var5 = var4.getNamespace() + "_" + var4.getPath().replace('/', '_');
      if (!var3.isEmpty()) {
         ResourceLocation var6 = BuiltInRegistries.ITEM.getKey(var3.getItem());
         var5 = var5 + "_" + var6.getNamespace() + "_" + var6.getPath().replace('/', '_');
      }

      for (SimulationRecipeResolver.Candidate var7 : var1) {
         ResourceLocation var8 = ResourceLocation.fromNamespaceAndPath(var7.id.getNamespace(), var7.id.getPath() + "/" + var5);
         List var9 = mergeDisplayInputs(var7.requirements);
         String var10 = "jei.aenx_mekanical_create.process." + var7.process;
         var0.add(
            new SimulationRecipeResolver.DisplayRecipe(
               var8,
               Component.translatableWithFallback(var10, humanize(var7.process)),
               var2,
               var3,
               var9,
               var7.displayOutputs,
               var7.fluidRequirements.stream().map(SimulationRecipeResolver.FluidRequirement::ingredient).toList(),
               var7.displayFluidOutputs(),
               var7.sequenceSteps,
               var7.loops
            )
         );
      }
   }

   private static String humanize(String var0) {
      String[] var1 = var0.replace('/', '_').split("_");
      StringBuilder var2 = new StringBuilder();

      for (String var6 : var1) {
         if (!var6.isBlank() && !var6.equals("dynamic")) {
            if (!var2.isEmpty()) {
               var2.append(' ');
            }

            var2.append(Character.toUpperCase(var6.charAt(0))).append(var6.substring(1));
         }
      }

      return var2.toString();
   }

   private static List<SimulationRecipeResolver.DisplayInput> mergeDisplayInputs(List<SimulationRecipeResolver.Requirement> var0) {
      ArrayList var1 = new ArrayList();

      for (SimulationRecipeResolver.Requirement var3 : var0) {
         int var4 = -1;

         for (int var5 = 0; var5 < var1.size(); var5++) {
            SimulationRecipeResolver.DisplayInput var6 = (SimulationRecipeResolver.DisplayInput)var1.get(var5);
            if (var6.consumed == var3.consumed && sameIngredient(var6.ingredient, var3.ingredient)) {
               var4 = var5;
               break;
            }
         }

         if (var4 < 0) {
            var1.add(new SimulationRecipeResolver.DisplayInput(var3.ingredient, var3.count, var3.consumed));
         } else {
            SimulationRecipeResolver.DisplayInput var7 = (SimulationRecipeResolver.DisplayInput)var1.get(var4);
            int var8 = var3.consumed ? var7.count + var3.count : Math.max(var7.count, var3.count);
            var1.set(var4, new SimulationRecipeResolver.DisplayInput(var7.ingredient, var8, var7.consumed));
         }
      }

      return List.copyOf(var1);
   }

   private static boolean sameIngredient(Ingredient var0, Ingredient var1) {
      ItemStack[] var2 = var0.getItems();
      ItemStack[] var3 = var1.getItems();
      if (var2.length != var3.length) {
         return false;
      } else {
         boolean[] var4 = new boolean[var3.length];

         for (ItemStack var8 : var2) {
            boolean var9 = false;

            for (int var10 = 0; var10 < var3.length; var10++) {
               if (!var4[var10] && ItemStack.isSameItemSameComponents(var8, var3[var10])) {
                  var4[var10] = true;
                  var9 = true;
                  break;
               }
            }

            if (!var9) {
               return false;
            }
         }

         return true;
      }
   }

   private static List<SimulationRecipeResolver.Candidate> collectCandidates(Level var0, ItemStack var1, ItemStack var2, boolean var3) {
      return candidateCatalog(var0, var1, var2, var3).all();
   }

   private static SimulationRecipeResolver.CandidateCatalog candidateCatalog(Level var0, ItemStack var1, ItemStack var2, boolean var3) {
      RecipeManager var4 = var0.getRecipeManager();
      SimulationRecipeResolver.CandidateCacheKey var5 = new SimulationRecipeResolver.CandidateCacheKey(var1.getItem(), var2.getItem(), var3);
      synchronized (SimulationRecipeResolver.class) {
         Map var7 = CANDIDATE_CACHE.computeIfAbsent(var4, var0x -> new HashMap<>());
         return var7.computeIfAbsent(
            var5,
            var4x -> {
               DIAGNOSTICS.catalogBuilds.increment();
               return SimulationRecipeResolver.CandidateCatalog.create(
                  buildCandidates(var0, var1.copyWithCount(1), var2.copyWithCount(var2.isEmpty() ? 0 : 1), var3)
               );
            }
         );
      }
   }

   private static List<SimulationRecipeResolver.Candidate> buildCandidates(Level var0, ItemStack var1, ItemStack var2, boolean var3) {
      ArrayList var4 = new ArrayList();
      RecipeManager var5 = var0.getRecipeManager();
      if (var1.is(AllBlocks.DEPLOYER.asItem())) {
         RecipeType var6 = AllRecipeTypes.DEPLOYING.getType();
         addProcessing(var4, var5.getAllRecipesFor(var6), "deploying", 20, true);
         RecipeType var7 = AllRecipeTypes.ITEM_APPLICATION.getType();
         addProcessing(var4, var5.getAllRecipesFor(var7).stream().map(ManualApplicationRecipe::asDeploying).toList(), "deploying", 20, true);
      } else if (var1.is(AllBlocks.MECHANICAL_PRESS.asItem())) {
         RecipeType var8 = AllRecipeTypes.PRESSING.getType();
         addProcessing(var4, var5.getAllRecipesFor(var8), "pressing", 20, false);
         if (var3) {
            RecipeType var16 = AllRecipeTypes.COMPACTING.getType();
            addProcessing(var4, var5.getAllRecipesFor(var16), "compacting", 35, false);
         }
      } else if (var1.is(AllBlocks.MECHANICAL_SAW.asItem())) {
         RecipeType var9 = AllRecipeTypes.CUTTING.getType();
         addProcessing(var4, var5.getAllRecipesFor(var9), "cutting", 20, false);
      } else if (var1.is(AllBlocks.MILLSTONE.asItem())) {
         RecipeType var10 = AllRecipeTypes.MILLING.getType();
         addProcessing(var4, var5.getAllRecipesFor(var10), "milling", 10, false);
      } else if (var1.is(AllBlocks.CRUSHING_WHEEL.asItem())) {
         RecipeType var11 = AllRecipeTypes.CRUSHING.getType();
         addProcessing(var4, var5.getAllRecipesFor(var11), "crushing", 10, false);
      } else if (var1.is(AllBlocks.ENCASED_FAN.asItem())) {
         addFan(var4, var5, var2);
      } else if (CreateSifterCompat.isSifterModule(var1)) {
         addSifting(var4, var0, var1, var2);
      } else if (var1.is(AllBlocks.MECHANICAL_CRAFTER.asItem())) {
         addCrafting(var4, var5.getAllRecipesFor(RecipeType.CRAFTING), "crafting", 10, var0);
         RecipeType var12 = AllRecipeTypes.MECHANICAL_CRAFTING.getType();
         addCrafting(var4, var5.getAllRecipesFor(var12), "mechanical_crafting", 20, var0);
      } else if (var3 && var1.is(AllBlocks.MECHANICAL_MIXER.asItem())) {
         RecipeType var15 = AllRecipeTypes.MIXING.getType();
         addProcessing(var4, var5.getAllRecipesFor(var15), "mixing", 35, false);
      } else if (var3 && var1.is(AllBlocks.SPOUT.asItem())) {
         RecipeType var14 = AllRecipeTypes.FILLING.getType();
         addProcessing(var4, var5.getAllRecipesFor(var14), "filling", 35, false);
      } else if (var3 && var1.is(AllBlocks.ITEM_DRAIN.asItem())) {
         RecipeType var13 = AllRecipeTypes.EMPTYING.getType();
         addProcessing(var4, var5.getAllRecipesFor(var13), "emptying", 35, false);
      } else {
         CreateFamilyRecipeDiscovery.profile(var0, var1).ifPresent(var4x -> addDynamicProcessing(var4, var0, var5, var4x, var3));
      }

      addSequenced(var4, var0, var5, var1, var3);
      return var4.stream()
         .map(
            var1x -> (SimulationRecipeResolver.Candidate)(var1x.energyPerTick > 0L
                  ? var1x
                  : var1x.withEnergyPerTick(StressEnergyConverter.energyPerTick(var1, var1x.complexity)))
         )
         .toList();
   }

   private static void addSifting(List<SimulationRecipeResolver.Candidate> var0, Level var1, ItemStack var2, ItemStack var3) {
      if (CreateSifterCompat.isMesh(var3)) {
         boolean var4 = CreateSifterCompat.isBrassSifter(var2);

         for (CreateSifterCompat.SiftingRecipeData var6 : CreateSifterCompat.recipes(var1)) {
            if (!var6.waterlogged() && (!var6.requiresAdvancedSifter() || var4) && var3.is(var6.mesh().getItem())) {
               var0.add(
                  new SimulationRecipeResolver.Candidate(
                     derivedId(var6.id(), "sifting"),
                     "sifting",
                     List.of(new SimulationRecipeResolver.Requirement(var6.input(), 1, true, 0)),
                     displayOutputs(var6.outputs(), false),
                     0,
                     1,
                     1,
                     20,
                     var6.duration(),
                     (var1x, var2x) -> appendRemainders(rollOutputs(var6.outputs(), var1x.random), var2x)
                  )
               );
            }
         }
      }
   }

   private static List<ItemStack> rollOutputs(List<ProcessingOutput> var0, RandomSource var1) {
      ArrayList var2 = new ArrayList();

      for (ProcessingOutput var4 : var0) {
         ItemStack var5 = var4.rollOutput(var1);
         if (!var5.isEmpty()) {
            var2.add(var5);
         }
      }

      return List.copyOf(var2);
   }

   private static void addDynamicProcessing(
      List<SimulationRecipeResolver.Candidate> var0, Level var1, RecipeManager var2, CreateFamilyRecipeDiscovery.DynamicModuleProfile var3, boolean var4
   ) {
      for (CreateFamilyRecipeDiscovery.RecipeTypeBinding var6 : var3.bindings()) {
         for (RecipeHolder var8 : CreateFamilyRecipeDiscovery.allRecipesFor(var2, var6.type())) {
            if (AllRecipeTypes.CAN_BE_AUTOMATED.test(var8)) {
               Recipe var9 = var8.value();
               ProcessingRecipe var10 = var9 instanceof ProcessingRecipe var11 ? var11 : null;
               boolean var21 = var10 != null && (!var10.getFluidIngredients().isEmpty() || !var10.getFluidResults().isEmpty());
               if (!var21 || var4) {
                  ArrayList var12 = new ArrayList();

                  for (int var13 = 0; var13 < var9.getIngredients().size(); var13++) {
                     Ingredient var14 = (Ingredient)var9.getIngredients().get(var13);
                     if (!var14.isEmpty()) {
                        var12.add(new SimulationRecipeResolver.Requirement(var14, 1, true, var13));
                     }
                  }

                  List var22 = var10 == null ? List.of() : var10.getFluidIngredients().stream().map(SimulationRecipeResolver.FluidRequirement::new).toList();
                  if (!var12.isEmpty() || !var22.isEmpty()) {
                     List var23 = AddonRecipeIntrospection.itemOutputs(var9, var1);
                     List var15 = var10 == null ? List.of() : var10.getFluidResults().stream().map(FluidStack::copy).toList();
                     if (!var23.isEmpty() || !var15.isEmpty()) {
                        int var16 = var10 != null && var10.getProcessingDuration() > 0 ? Math.max(20, var10.getProcessingDuration()) : 100;
                        long var17 = 0L;
                        if (!var3.kinetic()) {
                           Optional var19 = NativeRecipeEnergy.profile(var9, var16);
                           if (var19.isEmpty()) {
                              continue;
                           }

                           var16 = ((NativeRecipeEnergy.EnergyProfile)var19.get()).duration();
                           var17 = ((NativeRecipeEnergy.EnergyProfile)var19.get()).energyPerTick();
                        }

                        String var24 = "dynamic_" + var6.id().getNamespace() + "_" + var6.id().getPath().replace('/', '_');
                        List var20 = var10 == null
                           ? var23.stream().map(var0x -> new SimulationRecipeResolver.DisplayOutput(var0x, 1.0F)).toList()
                           : displayOutputs(var10.getRollableResults(), false);
                        var0.add(
                           new SimulationRecipeResolver.Candidate(
                              derivedId(var8.id(), var24),
                              var24,
                              var12,
                              var22,
                              var20,
                              var15,
                              0,
                              1,
                              var12.size(),
                              50,
                              var16,
                              (var2x, var3x) -> appendRemainders(var10 == null ? var23 : var10.rollResults(var2x.random), var3x),
                              var17
                           )
                        );
                     }
                  }
               }
            }
         }
      }
   }

   private static <R extends ProcessingRecipe<?, ?>> void addProcessing(
      List<SimulationRecipeResolver.Candidate> var0, List<RecipeHolder<R>> var1, String var2, int var3, boolean var4
   ) {
      for (RecipeHolder var6 : var1) {
         if (AllRecipeTypes.CAN_BE_AUTOMATED.test(var6)) {
            ProcessingRecipe var7 = (ProcessingRecipe)var6.value();
            ArrayList var8 = new ArrayList();

            for (int var9 = 0; var9 < var7.getIngredients().size(); var9++) {
               Ingredient var10 = (Ingredient)var7.getIngredients().get(var9);
               if (!var10.isEmpty()) {
                  boolean var10000;
                  label44: {
                     if (var4 && var9 != 0 && var7 instanceof DeployerApplicationRecipe var12 && var12.shouldKeepHeldItem()) {
                        var10000 = false;
                        break label44;
                     }

                     var10000 = true;
                  }

                  boolean var11 = var10000;
                  var8.add(new SimulationRecipeResolver.Requirement(var10, 1, var11, var9));
               }
            }

            List var13 = var7.getFluidIngredients().stream().map(SimulationRecipeResolver.FluidRequirement::new).toList();
            if (!var8.isEmpty() || !var13.isEmpty()) {
               int var14 = var7.getProcessingDuration() > 0 ? Math.max(20, var7.getProcessingDuration()) : 100;
               var0.add(
                  new SimulationRecipeResolver.Candidate(
                     derivedId(var6.id(), var2),
                     var2,
                     var8,
                     var13,
                     displayOutputs(var7.getRollableResults(), false),
                     var7.getFluidResults().stream().<FluidStack>map(FluidStack::copy).toList(),
                     0,
                     1,
                     1,
                     var3,
                     var14,
                     (var1x, var2x) -> appendRemainders(var7.rollResults(var1x.random), var2x)
                  )
               );
            }
         }
      }
   }

   private static void addSequenced(List<SimulationRecipeResolver.Candidate> var0, Level var1, RecipeManager var2, ItemStack var3, boolean var4) {
      RecipeType var5 = AllRecipeTypes.SEQUENCED_ASSEMBLY.getType();

      for (RecipeHolder var7 : var2.getAllRecipesFor(var5)) {
         SequencedAssemblyRecipe var8 = (SequencedAssemblyRecipe)var7.value();
         if (!var8.getSequence().isEmpty() && !var8.resultPool.isEmpty()) {
            ArrayList var9 = new ArrayList();
            var9.add(new SimulationRecipeResolver.Requirement(var8.getIngredient(), 1, true, -1));
            boolean var10 = false;
            boolean var11 = true;
            long var12 = 0L;
            int var14 = Math.max(1, var8.getLoops());

            for (SequencedRecipe var16 : var8.getSequence()) {
               ProcessingRecipe var17 = var16.getRecipe();
               ItemStack var18 = sequenceModule(var1, var17).orElse(ItemStack.EMPTY);
               if (var18.isEmpty()) {
                  var11 = false;
                  break;
               }

               var10 |= ItemStack.isSameItemSameComponents(var3, var18);
               var12 = saturatedAdd(var12, sequenceStepEnergy(var1, var17, var18));
               boolean var19 = var17.getType() == AllRecipeTypes.DEPLOYING.getType();
               if (var19 && var17.getIngredients().size() < 2) {
                  var11 = false;
                  break;
               }

               for (int var20 = 1; var20 < var17.getIngredients().size(); var20++) {
                  Ingredient var21 = (Ingredient)var17.getIngredients().get(var20);
                  if (!var21.isEmpty()) {
                     boolean var10000;
                     label84: {
                        if (var19 && var17 instanceof DeployerApplicationRecipe var23 && var23.shouldKeepHeldItem()) {
                           var10000 = true;
                           break label84;
                        }

                        var10000 = false;
                     }

                     boolean var22 = var10000;
                     var9.add(new SimulationRecipeResolver.Requirement(var21, var22 ? 1 : var14, !var22, -1));
                  }
               }

               if (!var17.getFluidIngredients().isEmpty() && !var4) {
                  var11 = false;
                  break;
               }
            }

            if (var11 && var10) {
               ArrayList var24 = new ArrayList();

               for (SequencedRecipe var26 : var8.getSequence()) {
                  for (SizedFluidIngredient var28 : var26.getRecipe().getFluidIngredients()) {
                     var24.add(
                        new SimulationRecipeResolver.FluidRequirement(new SizedFluidIngredient(var28.ingredient(), Math.multiplyExact(var28.amount(), var14)))
                     );
                  }
               }

               var0.add(
                  new SimulationRecipeResolver.Candidate(
                     derivedId(var7.id(), "sequenced_assembly"),
                     "sequenced_assembly",
                     var9,
                     var24,
                     displayOutputs(var8.resultPool, true),
                     List.of(),
                     var8.getSequence().size(),
                     var14,
                     var8.getSequence().size() * var14,
                     100,
                     100,
                     (var1x, var2x) -> appendRemainders(List.of(rollWeighted(var8.resultPool, var1x.random)), var2x),
                     saturatedMultiply(var12, (long)var14)
                  )
               );
            }
         }
      }
   }

   private static long sequenceStepEnergy(Level var0, ProcessingRecipe<?, ?> var1, ItemStack var2) {
      Optional var3 = CreateFamilyRecipeDiscovery.profile(var0, var2);
      if (var3.isPresent() && !((CreateFamilyRecipeDiscovery.DynamicModuleProfile)var3.get()).kinetic()) {
         Optional var4 = NativeRecipeEnergy.profile(var1, 100);
         if (var4.isPresent()) {
            long var5 = saturatedMultiply(
               ((NativeRecipeEnergy.EnergyProfile)var4.get()).energyPerTick(), (long)((NativeRecipeEnergy.EnergyProfile)var4.get()).duration()
            );
            return Math.max(1L, saturatedAdd(var5, 99L) / 100L);
         }
      }

      return StressEnergyConverter.energyPerTick(var2, 1);
   }

   private static long saturatedAdd(long var0, long var2) {
      try {
         return Math.addExact(var0, var2);
      } catch (ArithmeticException var5) {
         return Long.MAX_VALUE;
      }
   }

   private static long saturatedMultiply(long var0, long var2) {
      try {
         return Math.multiplyExact(var0, var2);
      } catch (ArithmeticException var5) {
         return Long.MAX_VALUE;
      }
   }

   private static Optional<ItemStack> sequenceModule(Level var0, ProcessingRecipe<?, ?> var1) {
      RecipeType var2 = var1.getType();
      if (var2 == AllRecipeTypes.DEPLOYING.getType()) {
         return Optional.of(AllBlocks.DEPLOYER.asStack());
      } else if (var2 == AllRecipeTypes.PRESSING.getType()) {
         return Optional.of(AllBlocks.MECHANICAL_PRESS.asStack());
      } else if (var2 == AllRecipeTypes.CUTTING.getType()) {
         return Optional.of(AllBlocks.MECHANICAL_SAW.asStack());
      } else {
         return var2 == AllRecipeTypes.FILLING.getType()
            ? Optional.of(AllBlocks.SPOUT.asStack())
            : CreateFamilyRecipeDiscovery.profiles(var0)
               .stream()
               .filter(var1x -> var1x.bindings().stream().anyMatch(var1xx -> var1xx.type() == var2))
               .map(CreateFamilyRecipeDiscovery.DynamicModuleProfile::module)
               .findFirst();
      }
   }

   private static void addFan(List<SimulationRecipeResolver.Candidate> var0, RecipeManager var1, ItemStack var2) {
      FanProcessingPolicy.modeFor(var2).ifPresent(var2x -> {
         switch (var2x) {
            case SPLASHING:
               RecipeType var4 = AllRecipeTypes.SPLASHING.getType();
               addFanProcessing(var0, var1.getAllRecipesFor(var4), var2x, "fan_washing", 20);
               break;
            case HAUNTING:
               RecipeType var3 = AllRecipeTypes.HAUNTING.getType();
               addFanProcessing(var0, var1.getAllRecipesFor(var3), var2x, "fan_haunting", 20);
               break;
            case SMOKING:
               addFanCooking(var0, var1.getAllRecipesFor(RecipeType.SMOKING), var2x, "fan_smoking", 20);
               break;
            case BLASTING:
               addFanCooking(var0, var1.getAllRecipesFor(RecipeType.SMELTING), var2x, "fan_blasting", 30);
               addFanCooking(var0, var1.getAllRecipesFor(RecipeType.BLASTING), var2x, "fan_blasting", 20);
         }
      });
   }

   private static <R extends ProcessingRecipe<?, ?>> void addFanProcessing(
      List<SimulationRecipeResolver.Candidate> var0, List<RecipeHolder<R>> var1, FanProcessingPolicy.Mode var2, String var3, int var4
   ) {
      for (RecipeHolder var6 : var1) {
         if (var2.allows(((ProcessingRecipe)var6.value()).getType())
            && AllRecipeTypes.CAN_BE_AUTOMATED.test(var6)
            && !((ProcessingRecipe)var6.value()).getIngredients().isEmpty()) {
            var0.add(
               new SimulationRecipeResolver.Candidate(
                  derivedId(var6.id(), var3),
                  var3,
                  List.of(new SimulationRecipeResolver.Requirement((Ingredient)((ProcessingRecipe)var6.value()).getIngredients().getFirst(), 1, true, 0)),
                  displayOutputs(((ProcessingRecipe)var6.value()).getRollableResults(), false),
                  0,
                  1,
                  1,
                  var4,
                  FanProcessingPolicy.batchDuration(1),
                  (var1x, var2x) -> fanResults(var6.value(), var1x, var2x)
               )
            );
         }
      }
   }

   private static <R extends AbstractCookingRecipe> void addFanCooking(
      List<SimulationRecipeResolver.Candidate> var0, List<RecipeHolder<R>> var1, FanProcessingPolicy.Mode var2, String var3, int var4
   ) {
      for (RecipeHolder var6 : var1) {
         if (var2.allows(((AbstractCookingRecipe)var6.value()).getType())
            && AllRecipeTypes.CAN_BE_AUTOMATED.test(var6)
            && !((AbstractCookingRecipe)var6.value()).getIngredients().isEmpty()) {
            ItemStack var7 = ((AbstractCookingRecipe)var6.value()).getResultItem(RegistryAccess.EMPTY);
            var0.add(
               new SimulationRecipeResolver.Candidate(
                  derivedId(var6.id(), var3),
                  var3,
                  List.of(new SimulationRecipeResolver.Requirement((Ingredient)((AbstractCookingRecipe)var6.value()).getIngredients().getFirst(), 1, true, 0)),
                  var7.isEmpty() ? List.of() : List.of(new SimulationRecipeResolver.DisplayOutput(var7, 1.0F)),
                  0,
                  1,
                  1,
                  var4,
                  FanProcessingPolicy.batchDuration(1),
                  (var1x, var2x) -> fanResults(var6.value(), var1x, var2x)
               )
            );
         }
      }
   }

   private static List<ItemStack> fanResults(Recipe<?> var0, Level var1, SimulationRecipeResolver.Match var2) {
      ItemStack var3 = var2.firstAssignedStack();
      return RecipeApplier.applyRecipeOn(var1, var3.copy(), var0, false);
   }

   private static <R extends CraftingRecipe> void addCrafting(
      List<SimulationRecipeResolver.Candidate> var0, List<RecipeHolder<R>> var1, String var2, int var3, Level var4
   ) {
      for (RecipeHolder var6 : var1) {
         if (!AllRecipeTypes.shouldIgnoreInAutomation(var6)) {
            CraftingRecipe var7 = (CraftingRecipe)var6.value();
            NonNullList var8 = var7.getIngredients();
            ArrayList var9 = new ArrayList();

            for (int var10 = 0; var10 < var8.size(); var10++) {
               Ingredient var11 = (Ingredient)var8.get(var10);
               if (!var11.isEmpty()) {
                  var9.add(new SimulationRecipeResolver.Requirement(var11, 1, true, var10));
               }
            }

            if (!var9.isEmpty()) {
               ItemStack var12 = var7.getResultItem(var4.registryAccess());
               var0.add(
                  new SimulationRecipeResolver.Candidate(
                     derivedId(var6.id(), var2),
                     var2,
                     var9,
                     var12.isEmpty() ? List.of() : List.of(new SimulationRecipeResolver.DisplayOutput(var12, 1.0F)),
                     0,
                     1,
                     var9.size(),
                     var3,
                     100,
                     (var2x, var3x) -> craft(var7, var8.size(), var2x, var3x)
                  )
               );
            }
         }
      }
   }

   private static List<SimulationRecipeResolver.DisplayOutput> displayOutputs(List<ProcessingOutput> var0, boolean var1) {
      float var2 = var1 ? var0.stream().<Float>map(ProcessingOutput::getChance).reduce(0.0F, Float::sum) : 1.0F;
      ArrayList var3 = new ArrayList();

      for (ProcessingOutput var5 : var0) {
         ItemStack var6 = var5.getStack();
         if (!var6.isEmpty()) {
            float var7 = var1 && var2 > 0.0F ? var5.getChance() / var2 : var5.getChance();
            var3.add(new SimulationRecipeResolver.DisplayOutput(var6, var7));
         }
      }

      return List.copyOf(var3);
   }

   private static List<ItemStack> craft(CraftingRecipe var0, int var1, Level var2, SimulationRecipeResolver.Match var3) {
      int var4;
      int var5;
      if (var0 instanceof ShapedRecipe var6) {
         var4 = var6.getWidth();
         var5 = var6.getHeight();
      } else {
         var4 = Math.min(3, Math.max(1, var1));
         var5 = Math.max(1, (var1 + var4 - 1) / var4);
      }

      int var13 = Math.max(var1, var4 * var5);
      ArrayList var7 = new ArrayList(var13);

      for (int var8 = 0; var8 < var13; var8++) {
         var7.add(ItemStack.EMPTY);
      }

      for (int var14 = 0; var14 < var3.candidate.requirements.size(); var14++) {
         int var9 = var3.candidate.requirements.get(var14).craftPosition;
         if (var9 >= 0 && var9 < var7.size()) {
            var7.set(var9, var3.assignedByRequirement.get(var14).copyWithCount(1));
         }
      }

      CraftingInput var15 = CraftingInput.of(var4, var5, var7);
      ArrayList var16 = new ArrayList();
      ItemStack var10 = var0.assemble(var15, var2.registryAccess());
      if (!var10.isEmpty()) {
         var16.add(var10);
      }

      for (ItemStack var12 : var0.getRemainingItems(var15)) {
         if (!var12.isEmpty()) {
            addStacked(var16, var12.copy());
         }
      }

      return var16;
   }

   private static Optional<SimulationRecipeResolver.CandidateMatch> match(
      SimulationRecipeResolver.Candidate var0, List<ItemStack> var1, List<FluidStack> var2, int var3, int var4
   ) {
      SimulationRecipeResolver.Match var5 = allocate(var0, var1, 1);
      List var6 = allocateFluids(var0, var2, 1);
      if (var5 != null && var6 != null) {
         var5.fluidUses = var6;
         int var7 = 1;
         int var8 = var0.consumedPerRun();
         int var9 = var0.fluidConsumedPerRun();
         if (var8 > 0 || var9 > 0) {
            int var10 = Integer.MAX_VALUE;
            if (var8 > 0) {
               var10 = Math.min(var10, var3 / var8);
            }

            if (var9 > 0) {
               var10 = Math.min(var10, var4 / var9);
            }

            var10 = Math.max(1, var10);
            int var11 = 1;
            int var12 = var10;

            while (var11 <= var12) {
               int var13 = var11 + var12 >>> 1;
               if (allocate(var0, var1, var13) != null && allocateFluids(var0, var2, var13) != null) {
                  var7 = var13;
                  var11 = var13 + 1;
               } else {
                  var12 = var13 - 1;
               }
            }
         }

         var5.candidate = var0;
         return Optional.of(new SimulationRecipeResolver.CandidateMatch(var0, var5, var7));
      } else {
         return Optional.empty();
      }
   }

   @Nullable
   private static List<SimulationRecipeResolver.FluidUse> allocateFluids(SimulationRecipeResolver.Candidate var0, List<FluidStack> var1, int var2) {
      if (var0.fluidRequirements.isEmpty()) {
         return List.of();
      } else if (var0.metadata.directFluidAllocation) {
         DIAGNOSTICS.directFluidAllocations.increment();
         return allocateDisjointFluids(var0, var1, var2);
      } else {
         DIAGNOSTICS.fluidFlowAllocations.increment();
         int var3 = var1.size();
         int var4 = var0.fluidRequirements.size();
         byte var5 = 0;
         byte var6 = 1;
         int var7 = var6 + var3;
         int var8 = var7 + var4;
         SimulationRecipeResolver.FlowNetwork var9 = new SimulationRecipeResolver.FlowNetwork(var8 + 1);

         for (int var10 = 0; var10 < var3; var10++) {
            FluidStack var11 = (FluidStack)var1.get(var10);
            if (!var11.isEmpty()) {
               var9.addEdge(var5, var6 + var10, var11.getAmount());
            }
         }

         int var17 = 0;
         SimulationRecipeResolver.FlowEdge[][] var18 = new SimulationRecipeResolver.FlowEdge[var3][var4];

         for (int var12 = 0; var12 < var4; var12++) {
            SizedFluidIngredient var13 = var0.fluidRequirements.get(var12).ingredient;
            int var14 = Math.multiplyExact(var13.amount(), var2);
            var17 += var14;
            var9.addEdge(var7 + var12, var8, var14);

            for (int var15 = 0; var15 < var3; var15++) {
               FluidStack var16 = (FluidStack)var1.get(var15);
               if (!var16.isEmpty() && var13.ingredient().test(var16)) {
                  var18[var15][var12] = var9.addEdge(var6 + var15, var7 + var12, var16.getAmount());
               }
            }
         }

         if (var9.maxFlow(var5, var8) != var17) {
            return null;
         } else {
            int[] var19 = new int[var3];

            for (int var20 = 0; var20 < var3; var20++) {
               for (int var22 = 0; var22 < var4; var22++) {
                  SimulationRecipeResolver.FlowEdge var24 = var18[var20][var22];
                  if (var24 != null) {
                     var19[var20] += var24.originalCapacity - var24.capacity;
                  }
               }
            }

            ArrayList var21 = new ArrayList();

            for (int var23 = 0; var23 < var3; var23++) {
               if (var19[var23] > 0) {
                  var21.add(new SimulationRecipeResolver.FluidUse(var23, var19[var23], ((FluidStack)var1.get(var23)).copyWithAmount(1)));
               }
            }

            return List.copyOf(var21);
         }
      }
   }

   @Nullable
   private static List<SimulationRecipeResolver.FluidUse> allocateDisjointFluids(SimulationRecipeResolver.Candidate var0, List<FluidStack> var1, int var2) {
      DisjointRequirementAllocator.Allocation var3 = DisjointRequirementAllocator.allocate(
         var1,
         FluidStack::getAmount,
         var0.fluidRequirements.size(),
         var2x -> Math.multiplyExact(var0.fluidRequirements.get(var2x).ingredient.amount(), var2),
         (var1x, var2x) -> !var1x.isEmpty() && var0.fluidRequirements.get(var2x).ingredient.ingredient().test(var1x)
      );
      if (var3 == null) {
         return null;
      } else {
         int[] var4 = var3.usedBySlot();
         ArrayList var5 = new ArrayList();

         for (int var6 = 0; var6 < var4.length; var6++) {
            if (var4[var6] > 0) {
               var5.add(new SimulationRecipeResolver.FluidUse(var6, var4[var6], ((FluidStack)var1.get(var6)).copyWithAmount(1)));
            }
         }

         return List.copyOf(var5);
      }
   }

   @Nullable
   private static SimulationRecipeResolver.Match allocate(SimulationRecipeResolver.Candidate var0, List<ItemStack> var1, int var2) {
      ArrayList var3 = new ArrayList();

      for (int var4 = 0; var4 < var0.requirements.size(); var4++) {
         SimulationRecipeResolver.Requirement var5 = var0.requirements.get(var4);
         if (!var5.consumed) {
            int var6 = findMatchingSlot(var1, var5);
            if (var6 < 0) {
               return null;
            }

            var3.add(new SimulationRecipeResolver.CatalystUse(var6, ((ItemStack)var1.get(var6)).copyWithCount(1)));
         }
      }

      int[] var21 = var0.metadata.consumedRequirements;
      if (var0.metadata.directItemAllocation) {
         DIAGNOSTICS.directItemAllocations.increment();
         return allocateDisjoint(var0, var1, var2, var21, var3);
      } else {
         DIAGNOSTICS.itemFlowAllocations.increment();
         int var22 = var1.size();
         int var23 = var21.length;
         byte var7 = 0;
         byte var8 = 1;
         int var9 = var8 + var22;
         int var10 = var9 + var23;
         SimulationRecipeResolver.FlowNetwork var11 = new SimulationRecipeResolver.FlowNetwork(var10 + 1);

         for (int var12 = 0; var12 < var22; var12++) {
            ItemStack var13 = (ItemStack)var1.get(var12);
            if (!var13.isEmpty()) {
               var11.addEdge(var7, var8 + var12, var13.getCount());
            }
         }

         int var24 = 0;
         SimulationRecipeResolver.FlowEdge[][] var25 = new SimulationRecipeResolver.FlowEdge[var22][var23];

         for (int var14 = 0; var14 < var23; var14++) {
            SimulationRecipeResolver.Requirement var15 = var0.requirements.get(var21[var14]);
            int var16 = var15.count * var2;
            var24 += var16;
            var11.addEdge(var9 + var14, var10, var16);

            for (int var17 = 0; var17 < var22; var17++) {
               ItemStack var18 = (ItemStack)var1.get(var17);
               if (!var18.isEmpty() && var15.test(var18)) {
                  var25[var17][var14] = var11.addEdge(var8 + var17, var9 + var14, var18.getCount());
               }
            }
         }

         if (var11.maxFlow(var7, var10) != var24) {
            return null;
         } else {
            int[] var26 = new int[var22];
            ArrayList var27 = new ArrayList(var0.requirements.size());

            for (int var28 = 0; var28 < var0.requirements.size(); var28++) {
               var27.add(ItemStack.EMPTY);
            }

            for (int var29 = 0; var29 < var23; var29++) {
               int var31 = var21[var29];

               for (int var33 = 0; var33 < var22; var33++) {
                  SimulationRecipeResolver.FlowEdge var19 = var25[var33][var29];
                  if (var19 != null) {
                     int var20 = var19.originalCapacity - var19.capacity;
                     if (var20 > 0) {
                        var26[var33] += var20;
                        if (((ItemStack)var27.get(var31)).isEmpty()) {
                           var27.set(var31, ((ItemStack)var1.get(var33)).copyWithCount(1));
                        }
                     }
                  }
               }
            }

            assignCatalysts(var0, var3, var27);
            ArrayList var30 = new ArrayList();

            for (int var32 = 0; var32 < var26.length; var32++) {
               if (var26[var32] > 0) {
                  var30.add(new SimulationRecipeResolver.StackUse(var32, var26[var32], ((ItemStack)var1.get(var32)).copyWithCount(1)));
               }
            }

            return new SimulationRecipeResolver.Match(var30, var3, var27);
         }
      }
   }

   @Nullable
   private static SimulationRecipeResolver.Match allocateDisjoint(
      SimulationRecipeResolver.Candidate var0, List<ItemStack> var1, int var2, int[] var3, List<SimulationRecipeResolver.CatalystUse> var4
   ) {
      DisjointRequirementAllocator.Allocation var5 = DisjointRequirementAllocator.allocate(
         var1,
         ItemStack::getCount,
         var3.length,
         var3x -> Math.multiplyExact(var0.requirements.get(var3[var3x]).count, var2),
         (var2x, var3x) -> !var2x.isEmpty() && var0.requirements.get(var3[var3x]).test(var2x)
      );
      if (var5 == null) {
         return null;
      } else {
         int[] var6 = var5.usedBySlot();
         int[] var7 = var5.firstSlotByRequirement();
         ArrayList var8 = new ArrayList(var0.requirements.size());

         for (int var9 = 0; var9 < var0.requirements.size(); var9++) {
            var8.add(ItemStack.EMPTY);
         }

         ArrayList var12 = new ArrayList();

         for (int var10 = 0; var10 < var6.length; var10++) {
            if (var6[var10] > 0) {
               var12.add(new SimulationRecipeResolver.StackUse(var10, var6[var10], ((ItemStack)var1.get(var10)).copyWithCount(1)));
            }
         }

         for (int var13 = 0; var13 < var3.length; var13++) {
            int var11 = var7[var13];
            if (var11 >= 0) {
               var8.set(var3[var13], ((ItemStack)var1.get(var11)).copyWithCount(1));
            }
         }

         assignCatalysts(var0, var4, var8);
         return new SimulationRecipeResolver.Match(var12, var4, var8);
      }
   }

   private static void assignCatalysts(SimulationRecipeResolver.Candidate var0, List<SimulationRecipeResolver.CatalystUse> var1, List<ItemStack> var2) {
      for (SimulationRecipeResolver.CatalystUse var4 : var1) {
         for (int var5 = 0; var5 < var0.requirements.size(); var5++) {
            SimulationRecipeResolver.Requirement var6 = var0.requirements.get(var5);
            if (!var6.consumed && ((ItemStack)var2.get(var5)).isEmpty() && var6.test(var4.expected)) {
               var2.set(var5, var4.expected.copy());
               break;
            }
         }
      }
   }

   private static int findMatchingSlot(List<ItemStack> var0, SimulationRecipeResolver.Requirement var1) {
      for (int var2 = 0; var2 < var0.size(); var2++) {
         if (var1.test((ItemStack)var0.get(var2))) {
            return var2;
         }
      }

      return -1;
   }

   private static List<ItemStack> appendRemainders(List<ItemStack> var0, SimulationRecipeResolver.Match var1) {
      ArrayList var2 = new ArrayList();

      for (ItemStack var4 : var0) {
         if (!var4.isEmpty()) {
            addStacked(var2, var4.copy());
         }
      }

      for (SimulationRecipeResolver.StackUse var8 : var1.stackUses) {
         if (var8.expected.hasCraftingRemainingItem()) {
            ItemStack var5 = var8.expected.getCraftingRemainingItem();

            for (int var6 = 0; var6 < var8.count; var6++) {
               addStacked(var2, var5.copy());
            }
         }
      }

      return var2;
   }

   private static void addStacked(List<ItemStack> var0, ItemStack var1) {
      for (ItemStack var3 : var0) {
         if (ItemStack.isSameItemSameComponents(var3, var1) && var3.getCount() + var1.getCount() <= var3.getMaxStackSize()) {
            var3.grow(var1.getCount());
            return;
         }
      }

      var0.add(var1);
   }

   private static ItemStack rollWeighted(List<ProcessingOutput> var0, RandomSource var1) {
      float var2 = 0.0F;

      for (ProcessingOutput var4 : var0) {
         var2 += var4.getChance();
      }

      float var6 = var1.nextFloat() * var2;

      for (ProcessingOutput var5 : var0) {
         var6 -= var5.getChance();
         if (var6 < 0.0F) {
            return var5.getStack().copy();
         }
      }

      return ((ProcessingOutput)var0.getLast()).getStack().copy();
   }

   private static ResourceLocation derivedId(ResourceLocation var0, String var1) {
      return ResourceLocation.fromNamespaceAndPath(var0.getNamespace(), var0.getPath() + "/aenx_mekanical_create_" + var1);
   }

   private static record CachedResolution(List<SimulationRecipeResolver.Candidate> candidates) {
      private static final SimulationRecipeResolver.CachedResolution NO_MATCH = new SimulationRecipeResolver.CachedResolution(List.of());

      private CachedResolution(List<SimulationRecipeResolver.Candidate> candidates) {
         candidates = List.copyOf(candidates);
         this.candidates = candidates;
      }
   }

   private static record Candidate(
      ResourceLocation id,
      String process,
      List<SimulationRecipeResolver.Requirement> requirements,
      List<SimulationRecipeResolver.FluidRequirement> fluidRequirements,
      List<SimulationRecipeResolver.DisplayOutput> displayOutputs,
      List<FluidStack> fluidOutputs,
      int sequenceSteps,
      int loops,
      int complexity,
      int priority,
      int duration,
      SimulationRecipeResolver.ResultFactory resultFactory,
      long energyPerTick,
      SimulationRecipeResolver.CandidateMetadata metadata
   ) {
      private Candidate(
         ResourceLocation var1,
         String var2,
         List<SimulationRecipeResolver.Requirement> var3,
         List<SimulationRecipeResolver.FluidRequirement> var4,
         List<SimulationRecipeResolver.DisplayOutput> var5,
         List<FluidStack> var6,
         int var7,
         int var8,
         int var9,
         int var10,
         int var11,
         SimulationRecipeResolver.ResultFactory var12,
         long var13
      ) {
         this(var1, var2, var3, var4, var5, var6, var7, var8, var9, var10, var11, var12, var13, SimulationRecipeResolver.CandidateMetadata.compile(var3, var4));
      }

      private Candidate(
         ResourceLocation var1,
         String var2,
         List<SimulationRecipeResolver.Requirement> var3,
         List<SimulationRecipeResolver.FluidRequirement> var4,
         List<SimulationRecipeResolver.DisplayOutput> var5,
         List<FluidStack> var6,
         int var7,
         int var8,
         int var9,
         int var10,
         int var11,
         SimulationRecipeResolver.ResultFactory var12
      ) {
         this(var1, var2, var3, var4, var5, var6, var7, var8, var9, var10, var11, var12, 0L);
      }

      private Candidate(
         ResourceLocation var1,
         String var2,
         List<SimulationRecipeResolver.Requirement> var3,
         List<SimulationRecipeResolver.DisplayOutput> var4,
         int var5,
         int var6,
         int var7,
         int var8,
         int var9,
         SimulationRecipeResolver.ResultFactory var10
      ) {
         this(var1, var2, var3, List.of(), var4, List.of(), var5, var6, var7, var8, var9, var10, 0L);
      }

      private SimulationRecipeResolver.Candidate withEnergyPerTick(long var1) {
         return new SimulationRecipeResolver.Candidate(
            this.id,
            this.process,
            this.requirements,
            this.fluidRequirements,
            this.displayOutputs,
            this.fluidOutputs,
            this.sequenceSteps,
            this.loops,
            this.complexity,
            this.priority,
            this.duration,
            this.resultFactory,
            var1,
            this.metadata
         );
      }

      int consumedPerRun() {
         return this.metadata.consumedPerRun;
      }

      int fluidConsumedPerRun() {
         return this.metadata.fluidConsumedPerRun;
      }

      List<FluidStack> displayFluidOutputs() {
         return this.fluidOutputs;
      }

      boolean isFanProcessing() {
         return this.process.startsWith("fan_");
      }
   }

   private static record CandidateCacheKey(Item module, Item condition, boolean allowFluidProcessing) {
   }

   private static record CandidateCatalog(
      List<SimulationRecipeResolver.Candidate> all,
      Map<Item, List<SimulationRecipeResolver.Candidate>> byAnchorItem,
      List<SimulationRecipeResolver.Candidate> unindexed
   ) {
      private static SimulationRecipeResolver.CandidateCatalog create(List<SimulationRecipeResolver.Candidate> var0) {
         List var1 = List.copyOf(var0);
         IdentityHashMap var2 = new IdentityHashMap();
         ArrayList var3 = new ArrayList();

         for (SimulationRecipeResolver.Candidate var5 : var1) {
            Set var6 = var5.metadata.anchorItems;
            if (var6 != null && !var6.isEmpty()) {
               for (Item var8 : var6) {
                  var2.computeIfAbsent(var8, var0x -> new ArrayList<>()).add(var5);
               }
            } else {
               var3.add(var5);
            }
         }

         IdentityHashMap var9 = new IdentityHashMap();
         var2.forEach((var1x, var2x) -> var9.put(var1x, List.copyOf(var2x)));
         return new SimulationRecipeResolver.CandidateCatalog(var1, Collections.unmodifiableMap(var9), List.copyOf(var3));
      }

      private List<SimulationRecipeResolver.Candidate> candidatesFor(List<ItemStack> var1) {
         LinkedHashSet var2 = new LinkedHashSet<>(this.unindexed);
         Set var3 = Collections.newSetFromMap(new IdentityHashMap());

         for (ItemStack var5 : var1) {
            if (!var5.isEmpty() && var3.add(var5.getItem())) {
               List var6 = this.byAnchorItem.get(var5.getItem());
               if (var6 != null) {
                  var2.addAll(var6);
               }
            }
         }

         return List.copyOf(var2);
      }
   }

   private static record CandidateMatch(SimulationRecipeResolver.Candidate candidate, SimulationRecipeResolver.Match match, int maximumRuns) {
      private static final Comparator<SimulationRecipeResolver.CandidateMatch> PREFERENCE_ORDER = Comparator.<SimulationRecipeResolver.CandidateMatch>comparingInt(
            var0 -> var0.candidate.consumedPerRun()
         )
         .thenComparingInt(var0 -> var0.candidate.fluidConsumedPerRun())
         .thenComparingInt(var0 -> var0.candidate.complexity)
         .thenComparingInt(var0 -> var0.candidate.requirements.size())
         .thenComparingInt(SimulationRecipeResolver.CandidateMatch::maximumRuns)
         .thenComparingInt(var0 -> var0.candidate.priority);
   }

   private static record CandidateMetadata(
      int consumedPerRun,
      int fluidConsumedPerRun,
      int[] consumedRequirements,
      boolean directItemAllocation,
      boolean directFluidAllocation,
      Set<Item> anchorItems
   ) {
      private CandidateMetadata(
         int consumedPerRun,
         int fluidConsumedPerRun,
         int[] consumedRequirements,
         boolean directItemAllocation,
         boolean directFluidAllocation,
         Set<Item> anchorItems
      ) {
         consumedRequirements = (int[])consumedRequirements.clone();
         anchorItems = anchorItems == null ? null : Set.copyOf(anchorItems);
         this.consumedPerRun = consumedPerRun;
         this.fluidConsumedPerRun = fluidConsumedPerRun;
         this.consumedRequirements = consumedRequirements;
         this.directItemAllocation = directItemAllocation;
         this.directFluidAllocation = directFluidAllocation;
         this.anchorItems = anchorItems;
      }

      public int[] consumedRequirements() {
         return (int[])this.consumedRequirements.clone();
      }

      private static SimulationRecipeResolver.CandidateMetadata compile(
         List<SimulationRecipeResolver.Requirement> var0, List<SimulationRecipeResolver.FluidRequirement> var1
      ) {
         int var2 = 0;
         ArrayList var3 = new ArrayList();
         ArrayList var4 = new ArrayList();
         Set var5 = null;
         boolean var6 = true;

         for (int var7 = 0; var7 < var0.size(); var7++) {
            SimulationRecipeResolver.Requirement var8 = (SimulationRecipeResolver.Requirement)var0.get(var7);
            if (var8.consumed) {
               var2 = Math.addExact(var2, var8.count);
               var3.add(var7);
            }

            Set var9 = enumerableItems(var8);
            if (var9 != null && !var9.isEmpty()) {
               if (var5 == null || var9.size() < var5.size()) {
                  var5 = var9;
               }

               if (var8.consumed) {
                  SimulationRecipeResolver.CandidateMetadata.RequirementDomain var10 = new SimulationRecipeResolver.CandidateMetadata.RequirementDomain(
                     var8, var9
                  );

                  for (SimulationRecipeResolver.CandidateMetadata.RequirementDomain var12 : var4) {
                     if (!directlyCompatible(var12, var10)) {
                        var6 = false;
                        break;
                     }
                  }

                  var4.add(var10);
               }
            } else if (var8.consumed) {
               var6 = false;
            }
         }

         int var17 = 0;
         boolean var18 = true;
         ArrayList var19 = new ArrayList();

         for (SimulationRecipeResolver.FluidRequirement var22 : var1) {
            var17 = Math.addExact(var17, var22.ingredient.amount());
            if (!var22.ingredient.ingredient().isSimple()) {
               var18 = var1.size() == 1;
            } else {
               Set var23 = Collections.newSetFromMap(new IdentityHashMap());

               for (FluidStack var16 : var22.ingredient.ingredient().getStacks()) {
                  if (!var16.isEmpty()) {
                     var23.add(var16.getFluid());
                  }
               }

               if (var23.isEmpty()) {
                  var18 = false;
               } else {
                  Iterator var24 = var19.iterator();

                  while (true) {
                     if (var24.hasNext()) {
                        Set var25 = (Set)var24.next();
                        if (Collections.disjoint(var25, var23) || var25.equals(var23)) {
                           continue;
                        }

                        var18 = false;
                     }

                     var19.add(var23);
                     break;
                  }
               }
            }
         }

         int[] var21 = var3.stream().mapToInt(Integer::intValue).toArray();
         return new SimulationRecipeResolver.CandidateMetadata(var2, var17, var21, var6, var18, var5);
      }

      private static boolean directlyCompatible(
         SimulationRecipeResolver.CandidateMetadata.RequirementDomain var0, SimulationRecipeResolver.CandidateMetadata.RequirementDomain var1
      ) {
         if (Collections.disjoint(var0.items, var1.items)) {
            return true;
         } else {
            boolean var2 = !var0.requirement.exactStack.isEmpty();
            boolean var3 = !var1.requirement.exactStack.isEmpty();
            return var2 && var3 ? true : !var2 && !var3 && var0.items.equals(var1.items);
         }
      }

      @Nullable
      private static Set<Item> enumerableItems(SimulationRecipeResolver.Requirement var0) {
         Set var1 = Collections.newSetFromMap(new IdentityHashMap());
         if (!var0.exactStack.isEmpty()) {
            var1.add(var0.exactStack.getItem());
            return var1;
         } else if (var0.ingredient.isCustom()) {
            return null;
         } else {
            try {
               for (ItemStack var5 : var0.ingredient.getItems()) {
                  if (!var5.isEmpty()) {
                     var1.add(var5.getItem());
                  }
               }

               return var1;
            } catch (RuntimeException | LinkageError var6) {
               return null;
            }
         }
      }

      private static record RequirementDomain(SimulationRecipeResolver.Requirement requirement, Set<Item> items) {
      }
   }

   private static record CatalystUse(int slot, ItemStack expected) {
   }

   public static record DiagnosticsSnapshot(
      long catalogBuilds,
      long fullSearches,
      long resolutionCacheHits,
      long resolutionCacheMisses,
      long candidatesConsidered,
      long quickRejects,
      long exactChecks,
      long directItemAllocations,
      long itemFlowAllocations,
      long directFluidAllocations,
      long fluidFlowAllocations,
      long noMatches,
      long debounceDeferrals,
      long reloadDeferrals,
      long averageSearchMicros,
      long maxSearchMicros
   ) {
      public String compactSummary() {
         return "catalogs="
            + this.catalogBuilds
            + ", searches="
            + this.fullSearches
            + ", cache="
            + this.resolutionCacheHits
            + "/"
            + this.resolutionCacheMisses
            + ", candidates="
            + this.candidatesConsidered
            + ", rejected="
            + this.quickRejects
            + ", exact="
            + this.exactChecks
            + ", itemDirect/flow="
            + this.directItemAllocations
            + "/"
            + this.itemFlowAllocations
            + ", fluidDirect/flow="
            + this.directFluidAllocations
            + "/"
            + this.fluidFlowAllocations
            + ", noMatch="
            + this.noMatches
            + ", debounce/reload="
            + this.debounceDeferrals
            + "/"
            + this.reloadDeferrals
            + ", searchAvg/MaxUs="
            + this.averageSearchMicros
            + "/"
            + this.maxSearchMicros;
      }
   }

   public static record DisplayFluidInput(SizedFluidIngredient ingredient) {
   }

   public static record DisplayFluidOutput(FluidStack stack) {
      public DisplayFluidOutput(FluidStack stack) {
         stack = stack.copy();
         this.stack = stack;
      }
   }

   public static record DisplayInput(Ingredient ingredient, int count, boolean consumed) {
      public DisplayInput(Ingredient ingredient, int count, boolean consumed) {
         if (count < 1) {
            throw new IllegalArgumentException("Display input count must be positive");
         } else {
            this.ingredient = ingredient;
            this.count = count;
            this.consumed = consumed;
         }
      }
   }

   public static record DisplayOutput(ItemStack stack, float chance) {
      public DisplayOutput(ItemStack stack, float chance) {
         stack = stack.copy();
         this.stack = stack;
         this.chance = chance;
      }
   }

   public static record DisplayRecipe(
      ResourceLocation id,
      Component processName,
      ItemStack module,
      ItemStack condition,
      List<SimulationRecipeResolver.DisplayInput> inputs,
      List<SimulationRecipeResolver.DisplayOutput> outputs,
      List<SizedFluidIngredient> fluidInputs,
      List<FluidStack> fluidOutputs,
      int sequenceSteps,
      int loops
   ) {
      public DisplayRecipe(
         ResourceLocation id,
         Component processName,
         ItemStack module,
         ItemStack condition,
         List<SimulationRecipeResolver.DisplayInput> inputs,
         List<SimulationRecipeResolver.DisplayOutput> outputs,
         List<SizedFluidIngredient> fluidInputs,
         List<FluidStack> fluidOutputs,
         int sequenceSteps,
         int loops
      ) {
         module = module.copyWithCount(1);
         condition = condition.copyWithCount(1);
         inputs = List.copyOf(inputs);
         outputs = outputs.stream().map(var0 -> new SimulationRecipeResolver.DisplayOutput(var0.stack, var0.chance)).toList();
         fluidInputs = List.copyOf(fluidInputs);
         fluidOutputs = fluidOutputs.stream().map(FluidStack::copy).toList();
         this.id = id;
         this.processName = processName;
         this.module = module;
         this.condition = condition;
         this.inputs = inputs;
         this.outputs = outputs;
         this.fluidInputs = fluidInputs;
         this.fluidOutputs = fluidOutputs;
         this.sequenceSteps = sequenceSteps;
         this.loops = loops;
      }
   }

   private static record EnergyChargePlan(ItemStack output, int duration, long energyPerTick) {
      private EnergyChargePlan(ItemStack output, int duration, long energyPerTick) {
         output = output.copyWithCount(1);
         this.output = output;
         this.duration = duration;
         this.energyPerTick = energyPerTick;
      }
   }

   static final class ExecutionPlan {
      private final ResourceLocation id;
      private final int duration;
      private final long energyPerTick;
      private final List<SimulationRecipeResolver.StackUse> stackUses;
      private final List<SimulationRecipeResolver.CatalystUse> catalystUses;
      private final List<SimulationRecipeResolver.FluidUse> fluidUses;
      private final List<ItemStack> itemResults;
      private final List<FluidStack> fluidResults;
      private final SimulationRecipeResolver.Candidate candidate;
      private final List<String> rotationGroups;
      private final boolean repeatable;

      private ExecutionPlan(
         ResourceLocation var1,
         int var2,
         long var3,
         List<SimulationRecipeResolver.StackUse> var5,
         List<SimulationRecipeResolver.CatalystUse> var6,
         List<SimulationRecipeResolver.FluidUse> var7,
         List<ItemStack> var8,
         List<FluidStack> var9,
         SimulationRecipeResolver.Candidate var10,
         @Nullable String var11
      ) {
         this(var1, var2, var3, var5, var6, var7, var8, var9, var10, var11 == null ? List.of() : List.of(var11), true);
      }

      private ExecutionPlan(
         ResourceLocation var1,
         int var2,
         long var3,
         List<SimulationRecipeResolver.StackUse> var5,
         List<SimulationRecipeResolver.CatalystUse> var6,
         List<SimulationRecipeResolver.FluidUse> var7,
         List<ItemStack> var8,
         List<FluidStack> var9,
         SimulationRecipeResolver.Candidate var10,
         List<String> var11
      ) {
         this(var1, var2, var3, var5, var6, var7, var8, var9, var10, var11, false);
      }

      private ExecutionPlan(
         ResourceLocation var1,
         int var2,
         long var3,
         List<SimulationRecipeResolver.StackUse> var5,
         List<SimulationRecipeResolver.CatalystUse> var6,
         List<SimulationRecipeResolver.FluidUse> var7,
         List<ItemStack> var8,
         List<FluidStack> var9,
         SimulationRecipeResolver.Candidate var10,
         List<String> var11,
         boolean var12
      ) {
         this.id = var1;
         this.duration = var2;
         this.energyPerTick = var3;
         this.stackUses = List.copyOf(var5);
         this.catalystUses = List.copyOf(var6);
         this.fluidUses = List.copyOf(var7);
         this.itemResults = var8.stream().filter(var0 -> !var0.isEmpty()).<ItemStack>map(ItemStack::copy).toList();
         this.fluidResults = var9.stream().filter(var0 -> !var0.isEmpty()).<FluidStack>map(FluidStack::copy).toList();
         this.candidate = var10;
         this.rotationGroups = List.copyOf(var11);
         this.repeatable = var12;
      }

      ResourceLocation id() {
         return this.id;
      }

      int duration() {
         return this.duration;
      }

      long energyPerTick() {
         return this.energyPerTick;
      }

      List<ItemStack> itemResults() {
         return this.itemResults;
      }

      List<FluidStack> fluidResults() {
         return this.fluidResults;
      }

      Optional<SimulationRecipeResolver.ExecutionPlan> repeat(Level var1, List<? extends IInventorySlot> var2, List<? extends IExtendedFluidTank> var3) {
         if (this.repeatable && this.rotationGroups.isEmpty()) {
            List var4 = var2.stream().map(IInventorySlot::getStack).toList();
            List var5 = var3.stream().map(var0 -> var0.getFluid().copy()).toList();
            int var6 = var4.stream().mapToInt(ItemStack::getCount).sum();
            int var7 = var5.stream().mapToInt(FluidStack::getAmount).sum();
            if (!SimulationRecipeResolver.canPossiblyMatch(this.candidate, var4, var5, var6, var7)) {
               return Optional.empty();
            } else {
               SimulationRecipeResolver.CandidateMatch var8 = SimulationRecipeResolver.match(this.candidate, var4, var5, var6, var7).orElse(null);
               return var8 == null
                  ? Optional.empty()
                  : Optional.of(SimulationRecipeResolver.createPlan(var1, new HighestPriorityRoundRobin.Selection<>(var8, null, 1)));
            }
         } else {
            return Optional.empty();
         }
      }

      void advanceRoundRobin(RecipeRoundRobinState var1) {
         for (String var3 : this.rotationGroups) {
            var1.advance(var3);
         }
      }

      boolean stillValid(List<? extends IInventorySlot> var1, List<? extends IExtendedFluidTank> var2) {
         for (SimulationRecipeResolver.StackUse var4 : this.stackUses) {
            ItemStack var5 = ((IInventorySlot)var1.get(var4.slot)).getStack();
            if (var5.getCount() < var4.count || !ItemStack.isSameItemSameComponents(var5, var4.expected)) {
               return false;
            }
         }

         for (SimulationRecipeResolver.CatalystUse var8 : this.catalystUses) {
            ItemStack var10 = ((IInventorySlot)var1.get(var8.slot)).getStack();
            if (var10.isEmpty() || !ItemStack.isSameItemSameComponents(var10, var8.expected)) {
               return false;
            }
         }

         for (SimulationRecipeResolver.FluidUse var9 : this.fluidUses) {
            FluidStack var11 = ((IExtendedFluidTank)var2.get(var9.tank)).getFluid();
            if (var11.getAmount() < var9.amount || !FluidStack.isSameFluidSameComponents(var11, var9.expected)) {
               return false;
            }
         }

         return true;
      }

      boolean isFanProcessing() {
         return this.candidate.isFanProcessing();
      }

      void consume(List<? extends IInventorySlot> var1, List<? extends IExtendedFluidTank> var2) {
         for (SimulationRecipeResolver.StackUse var4 : this.stackUses) {
            ((IInventorySlot)var1.get(var4.slot)).extractItem(var4.count, Action.EXECUTE, AutomationType.INTERNAL);
         }

         for (SimulationRecipeResolver.FluidUse var6 : this.fluidUses) {
            ((IExtendedFluidTank)var2.get(var6.tank)).shrinkStack(var6.amount, Action.EXECUTE);
         }
      }
   }

   private static record FanBlockedOperation(
      int slot, ItemStack expected, SimulationRecipeResolver.Candidate candidate, List<ItemStack> itemResults, @Nullable String rotationGroup
   ) {
      private FanBlockedOperation(
         int slot, ItemStack expected, SimulationRecipeResolver.Candidate candidate, List<ItemStack> itemResults, @Nullable String rotationGroup
      ) {
         expected = expected.copyWithCount(1);
         itemResults = itemResults.stream().map(ItemStack::copy).toList();
         this.slot = slot;
         this.expected = expected;
         this.candidate = candidate;
         this.itemResults = itemResults;
         this.rotationGroup = rotationGroup;
      }

      private SimulationRecipeResolver.ExecutionPlan toPlan() {
         return new SimulationRecipeResolver.ExecutionPlan(
            this.candidate.id,
            FanProcessingPolicy.batchDuration(1),
            this.candidate.energyPerTick,
            List.of(new SimulationRecipeResolver.StackUse(this.slot, 1, this.expected)),
            List.of(),
            List.of(),
            this.itemResults,
            List.of(),
            this.candidate,
            this.rotationGroup == null ? List.of() : List.of(this.rotationGroup)
         );
      }
   }

   private static final class FlowEdge {
      private final int to;
      private final int reverse;
      private final int originalCapacity;
      private int capacity;

      private FlowEdge(int var1, int var2, int var3) {
         this.to = var1;
         this.reverse = var2;
         this.capacity = var3;
         this.originalCapacity = var3;
      }
   }

   private static final class FlowNetwork {
      private final List<List<SimulationRecipeResolver.FlowEdge>> graph;
      private int[] level;
      private int[] next;

      private FlowNetwork(int var1) {
         this.graph = new ArrayList<>(var1);

         for (int var2 = 0; var2 < var1; var2++) {
            this.graph.add(new ArrayList<>());
         }
      }

      private SimulationRecipeResolver.FlowEdge addEdge(int var1, int var2, int var3) {
         SimulationRecipeResolver.FlowEdge var4 = new SimulationRecipeResolver.FlowEdge(var2, this.graph.get(var2).size(), var3);
         SimulationRecipeResolver.FlowEdge var5 = new SimulationRecipeResolver.FlowEdge(var1, this.graph.get(var1).size(), 0);
         this.graph.get(var1).add(var4);
         this.graph.get(var2).add(var5);
         return var4;
      }

      private int maxFlow(int var1, int var2) {
         int var3 = 0;

         while (this.buildLevels(var1, var2)) {
            this.next = new int[this.graph.size()];

            int var4;
            while ((var4 = this.push(var1, var2, Integer.MAX_VALUE)) > 0) {
               var3 += var4;
            }
         }

         return var3;
      }

      private boolean buildLevels(int var1, int var2) {
         this.level = new int[this.graph.size()];
         Arrays.fill(this.level, -1);
         this.level[var1] = 0;
         ArrayDeque var3 = new ArrayDeque();
         var3.add(var1);

         while (!var3.isEmpty()) {
            int var4 = (Integer)var3.removeFirst();

            for (SimulationRecipeResolver.FlowEdge var6 : this.graph.get(var4)) {
               if (var6.capacity > 0 && this.level[var6.to] < 0) {
                  this.level[var6.to] = this.level[var4] + 1;
                  var3.addLast(var6.to);
               }
            }
         }

         return this.level[var2] >= 0;
      }

      private int push(int var1, int var2, int var3) {
         if (var1 == var2) {
            return var3;
         } else {
            for (List var4 = this.graph.get(var1); this.next[var1] < var4.size(); this.next[var1]++) {
               SimulationRecipeResolver.FlowEdge var5 = (SimulationRecipeResolver.FlowEdge)var4.get(this.next[var1]);
               if (var5.capacity > 0 && this.level[var5.to] == this.level[var1] + 1) {
                  int var6 = this.push(var5.to, var2, Math.min(var3, var5.capacity));
                  if (var6 > 0) {
                     var5.capacity -= var6;
                     this.graph.get(var5.to).get(var5.reverse).capacity += var6;
                     return var6;
                  }
               }
            }

            return 0;
         }
      }
   }

   private static final class FluidAmount {
      private final FluidStack stack;
      private int amount;

      private FluidAmount(FluidStack var1, int var2) {
         this.stack = var1;
         this.amount = var2;
      }
   }

   private static final class FluidPoolKey {
      private final List<SimulationRecipeResolver.FluidAmount> entries;
      private final int hash;

      private FluidPoolKey(List<SimulationRecipeResolver.FluidAmount> var1) {
         this.entries = List.copyOf(var1);
         int var2 = 0;

         for (SimulationRecipeResolver.FluidAmount var4 : var1) {
            var2 += 31 * FluidStack.hashFluidAndComponents(var4.stack) + var4.amount;
         }

         this.hash = var2;
      }

      private static SimulationRecipeResolver.FluidPoolKey create(List<FluidStack> var0) {
         ArrayList var1 = new ArrayList();

         for (FluidStack var3 : var0) {
            if (!var3.isEmpty()) {
               SimulationRecipeResolver.FluidAmount var4 = null;

               for (SimulationRecipeResolver.FluidAmount var6 : var1) {
                  if (FluidStack.isSameFluidSameComponents(var6.stack, var3)) {
                     var4 = var6;
                     break;
                  }
               }

               if (var4 == null) {
                  var1.add(new SimulationRecipeResolver.FluidAmount(var3.copyWithAmount(1), var3.getAmount()));
               } else {
                  var4.amount = Math.addExact(var4.amount, var3.getAmount());
               }
            }
         }

         return new SimulationRecipeResolver.FluidPoolKey(var1);
      }

      @Override
      public boolean equals(Object var1) {
         if (this == var1) {
            return true;
         } else {
            if (var1 instanceof SimulationRecipeResolver.FluidPoolKey var2 && this.entries.size() == var2.entries.size()) {
               for (SimulationRecipeResolver.FluidAmount var4 : this.entries) {
                  boolean var5 = false;

                  for (SimulationRecipeResolver.FluidAmount var7 : var2.entries) {
                     if (var4.amount == var7.amount && FluidStack.isSameFluidSameComponents(var4.stack, var7.stack)) {
                        var5 = true;
                        break;
                     }
                  }

                  if (!var5) {
                     return false;
                  }
               }

               return true;
            }

            return false;
         }
      }

      @Override
      public int hashCode() {
         return this.hash;
      }
   }

   private static record FluidRequirement(SizedFluidIngredient ingredient) {
   }

   private static record FluidUse(int tank, int amount, FluidStack expected) {
   }

   private static final class ItemAmount {
      private final ItemStack stack;
      private int amount;

      private ItemAmount(ItemStack var1, int var2) {
         this.stack = var1;
         this.amount = var2;
      }
   }

   private static final class ItemPoolKey {
      private final List<SimulationRecipeResolver.ItemAmount> entries;
      private final int hash;

      private ItemPoolKey(List<SimulationRecipeResolver.ItemAmount> var1) {
         this.entries = List.copyOf(var1);
         int var2 = 0;

         for (SimulationRecipeResolver.ItemAmount var4 : var1) {
            var2 += 31 * ItemStack.hashItemAndComponents(var4.stack) + var4.amount;
         }

         this.hash = var2;
      }

      private static SimulationRecipeResolver.ItemPoolKey create(List<ItemStack> var0) {
         ArrayList var1 = new ArrayList();

         for (ItemStack var3 : var0) {
            if (!var3.isEmpty()) {
               SimulationRecipeResolver.ItemAmount var4 = null;

               for (SimulationRecipeResolver.ItemAmount var6 : var1) {
                  if (ItemStack.isSameItemSameComponents(var6.stack, var3)) {
                     var4 = var6;
                     break;
                  }
               }

               if (var4 == null) {
                  var1.add(new SimulationRecipeResolver.ItemAmount(var3.copyWithCount(1), var3.getCount()));
               } else {
                  var4.amount = Math.addExact(var4.amount, var3.getCount());
               }
            }
         }

         return new SimulationRecipeResolver.ItemPoolKey(var1);
      }

      @Override
      public boolean equals(Object var1) {
         if (this == var1) {
            return true;
         } else {
            if (var1 instanceof SimulationRecipeResolver.ItemPoolKey var2 && this.entries.size() == var2.entries.size()) {
               for (SimulationRecipeResolver.ItemAmount var4 : this.entries) {
                  boolean var5 = false;

                  for (SimulationRecipeResolver.ItemAmount var7 : var2.entries) {
                     if (var4.amount == var7.amount && ItemStack.isSameItemSameComponents(var4.stack, var7.stack)) {
                        var5 = true;
                        break;
                     }
                  }

                  if (!var5) {
                     return false;
                  }
               }

               return true;
            }

            return false;
         }
      }

      @Override
      public int hashCode() {
         return this.hash;
      }
   }

   private static final class Match {
      private final List<SimulationRecipeResolver.StackUse> stackUses;
      private final List<SimulationRecipeResolver.CatalystUse> catalystUses;
      private final List<ItemStack> assignedByRequirement;
      private List<SimulationRecipeResolver.FluidUse> fluidUses = List.of();
      private SimulationRecipeResolver.Candidate candidate;

      private Match(List<SimulationRecipeResolver.StackUse> var1, List<SimulationRecipeResolver.CatalystUse> var2, List<ItemStack> var3) {
         this.stackUses = var1;
         this.catalystUses = var2;
         this.assignedByRequirement = var3;
      }

      private ItemStack firstAssignedStack() {
         return this.assignedByRequirement.stream().filter(var0 -> !var0.isEmpty()).findFirst().orElse(ItemStack.EMPTY);
      }
   }

   private static record Requirement(Ingredient ingredient, int count, boolean consumed, int craftPosition, ItemStack exactStack) {
      private Requirement(Ingredient var1, int var2, boolean var3, int var4) {
         this(var1, var2, var3, var4, ItemStack.EMPTY);
      }

      private Requirement(Ingredient ingredient, int count, boolean consumed, int craftPosition, ItemStack exactStack) {
         exactStack = exactStack.copyWithCount(exactStack.isEmpty() ? 0 : 1);
         this.ingredient = ingredient;
         this.count = count;
         this.consumed = consumed;
         this.craftPosition = craftPosition;
         this.exactStack = exactStack;
      }

      private boolean test(ItemStack var1) {
         return this.exactStack.isEmpty() ? this.ingredient.test(var1) : ItemStack.isSameItemSameComponents(var1, this.exactStack);
      }
   }

   private static record ResolutionCacheKey(
      SimulationRecipeResolver.ResolverContext context, SimulationRecipeResolver.ItemPoolKey items, SimulationRecipeResolver.FluidPoolKey fluids
   ) {
   }

   private static record ResolverContext(SimulationRecipeResolver.ItemPoolKey catalysts, boolean allowFluidProcessing) {
   }

   private static final class ResolverDiagnostics {
      private final LongAdder catalogBuilds = new LongAdder();
      private final LongAdder fullSearches = new LongAdder();
      private final LongAdder resolutionCacheHits = new LongAdder();
      private final LongAdder resolutionCacheMisses = new LongAdder();
      private final LongAdder candidatesConsidered = new LongAdder();
      private final LongAdder quickRejects = new LongAdder();
      private final LongAdder exactChecks = new LongAdder();
      private final LongAdder directItemAllocations = new LongAdder();
      private final LongAdder itemFlowAllocations = new LongAdder();
      private final LongAdder directFluidAllocations = new LongAdder();
      private final LongAdder fluidFlowAllocations = new LongAdder();
      private final LongAdder noMatches = new LongAdder();
      private final LongAdder debounceDeferrals = new LongAdder();
      private final LongAdder reloadDeferrals = new LongAdder();
      private final LongAdder totalSearchNanos = new LongAdder();
      private final AtomicLong maxSearchNanos = new AtomicLong();

      private ResolverDiagnostics() {
      }

      private void recordSearchTime(long var1) {
         this.totalSearchNanos.add(Math.max(0L, var1));
         this.maxSearchNanos.accumulateAndGet(Math.max(0L, var1), Math::max);
      }

      private SimulationRecipeResolver.DiagnosticsSnapshot snapshot() {
         return new SimulationRecipeResolver.DiagnosticsSnapshot(
            this.catalogBuilds.sum(),
            this.fullSearches.sum(),
            this.resolutionCacheHits.sum(),
            this.resolutionCacheMisses.sum(),
            this.candidatesConsidered.sum(),
            this.quickRejects.sum(),
            this.exactChecks.sum(),
            this.directItemAllocations.sum(),
            this.itemFlowAllocations.sum(),
            this.directFluidAllocations.sum(),
            this.fluidFlowAllocations.sum(),
            this.noMatches.sum(),
            this.debounceDeferrals.sum(),
            this.reloadDeferrals.sum(),
            this.fullSearches.sum() == 0L ? 0L : this.totalSearchNanos.sum() / this.fullSearches.sum() / 1000L,
            this.maxSearchNanos.get() / 1000L
         );
      }

      private void reset() {
         this.catalogBuilds.reset();
         this.fullSearches.reset();
         this.resolutionCacheHits.reset();
         this.resolutionCacheMisses.reset();
         this.candidatesConsidered.reset();
         this.quickRejects.reset();
         this.exactChecks.reset();
         this.directItemAllocations.reset();
         this.itemFlowAllocations.reset();
         this.directFluidAllocations.reset();
         this.fluidFlowAllocations.reset();
         this.noMatches.reset();
         this.debounceDeferrals.reset();
         this.reloadDeferrals.reset();
         this.totalSearchNanos.reset();
         this.maxSearchNanos.set(0L);
      }
   }

   @FunctionalInterface
   private interface ResultFactory extends BiFunction<Level, SimulationRecipeResolver.Match, List<ItemStack>> {
   }

   private static record StackUse(int slot, int count, ItemStack expected) {
   }
}
