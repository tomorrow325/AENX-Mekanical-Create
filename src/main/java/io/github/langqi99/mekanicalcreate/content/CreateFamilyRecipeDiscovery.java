package io.github.langqi99.aenx_mekanical_create.content;

import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import io.github.langqi99.aenx_mekanical_create.MekanicalCreate;
import java.lang.reflect.GenericArrayType;
import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.lang.reflect.WildcardType;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.fml.ModList;
import net.neoforged.neoforgespi.language.IModInfo;
import net.neoforged.neoforgespi.language.IModInfo.DependencyType;

public final class CreateFamilyRecipeDiscovery {
   private static final int MAX_GENERIC_SIGNATURE_DEPTH = 64;
   private static final Map<RecipeManager, CreateFamilyRecipeDiscovery.DiscoveryResult> CACHE = new WeakHashMap<>();

   private CreateFamilyRecipeDiscovery() {
   }

   public static synchronized void clearCache() {
      CACHE.clear();
   }

   static List<CreateFamilyRecipeDiscovery.DynamicModuleProfile> profiles(Level var0) {
      RecipeManager var1 = var0.getRecipeManager();
      synchronized (CreateFamilyRecipeDiscovery.class) {
         return CACHE.computeIfAbsent(var1, CreateFamilyRecipeDiscovery::discover).profiles();
      }
   }

   static Optional<CreateFamilyRecipeDiscovery.DynamicModuleProfile> profile(Level var0, ItemStack var1) {
      return var1.isEmpty() ? Optional.empty() : profiles(var0).stream().filter(var1x -> var1.is(var1x.module().getItem())).findFirst();
   }

   private static CreateFamilyRecipeDiscovery.DiscoveryResult discover(RecipeManager var0) {
      CreateFamilyRecipeDiscovery.ModFamily var1 = findCreateFamily();
      List var2 = findModuleCandidates(var1.namespaces());
      LinkedHashMap var3 = new LinkedHashMap();
      ArrayList var4 = new ArrayList();
      ArrayList var5 = new ArrayList();

      for (RecipeType var7 : BuiltInRegistries.RECIPE_TYPE) {
         ResourceLocation var8 = BuiltInRegistries.RECIPE_TYPE.getKey(var7);
         if (var8 != null && !var8.getNamespace().equals("create") && var1.namespaces().contains(var8.getNamespace())) {
            List var9 = allRecipesFor(var0, var7);
            ArrayList var10 = new ArrayList();

            for (RecipeHolder var12 : var9) {
               var10.add(var12.value());
            }

            if (!var10.isEmpty()) {
               List var18 = var10.stream().filter(AddonRecipeIntrospection::hasPotentialItemTransformation).toList();
               if (var18.isEmpty()) {
                  var5.add(var8);
               } else {
                  Optional var19 = matchModule(var8, var18, var2);
                  if (var19.isEmpty()) {
                     var4.add(var8);
                  } else {
                     boolean var13 = var18.stream().anyMatch(var0x -> !requiresFluids((Recipe<?>)var0x));
                     boolean var14 = var18.stream().anyMatch(CreateFamilyRecipeDiscovery::requiresFluids);
                     CreateFamilyRecipeDiscovery.ModuleCandidate var15 = (CreateFamilyRecipeDiscovery.ModuleCandidate)var19.get();
                     var3.computeIfAbsent(var15.item(), var1x -> new CreateFamilyRecipeDiscovery.MutableProfile(var15))
                        .bindings
                        .add(new CreateFamilyRecipeDiscovery.RecipeTypeBinding(var8, var7, var13, var14));
                  }
               }
            }
         }
      }

      var2.stream()
         .filter(CreateFamilyRecipeDiscovery.ModuleCandidate::chargesItems)
         .forEach(var1x -> var3.computeIfAbsent(var1x.item(), var1xx -> new CreateFamilyRecipeDiscovery.MutableProfile(var1x)));
      List var16 = var3.values().stream().map(CreateFamilyRecipeDiscovery.MutableProfile::freeze).toList();
      List var17 = var16.stream()
         .map(
            var0x -> var0x.moduleId()
                  + " <- "
                  + var0x.bindings().stream().map(var0xx -> var0xx.id().toString()).toList()
                  + " @ "
                  + (var0x.kinetic() ? StressEnergyConverter.energyPerTick(var0x.module(), 1) + " FE/t" : "native FE")
                  + (var0x.chargesItems() ? " + item charging" : "")
         )
         .toList();
      MekanicalCreate.LOGGER
         .info(
            "Create-family discovery found mods {}, dynamic bindings {}, unmatched processing types {} and ignored non-transforming types {}",
            new Object[]{var1.modIds(), var17, var4, var5}
         );
      return new CreateFamilyRecipeDiscovery.DiscoveryResult(var16);
   }

   private static CreateFamilyRecipeDiscovery.ModFamily findCreateFamily() {
      List var0 = ModList.get().getMods();
      LinkedHashSet var1 = new LinkedHashSet();
      var1.add("create");

      boolean var2;
      do {
         var2 = false;

         for (IModInfo var4 : var0) {
            if (!var1.contains(var4.getModId())) {
               boolean var5 = var4.getDependencies()
                  .stream()
                  .filter(var0x -> var0x.getType() != DependencyType.INCOMPATIBLE)
                  .filter(var0x -> var0x.getType() != DependencyType.DISCOURAGED)
                  .anyMatch(var1x -> var1.contains(var1x.getModId()));
               if (var5) {
                  var2 |= var1.add(var4.getModId());
               }
            }
         }
      } while (var2);

      LinkedHashSet var6 = new LinkedHashSet(var1);

      for (IModInfo var8 : var0) {
         if (var1.contains(var8.getModId())) {
            var6.add(var8.getNamespace());
         }
      }

      return new CreateFamilyRecipeDiscovery.ModFamily(Set.copyOf(var1), Set.copyOf(var6));
   }

   private static List<CreateFamilyRecipeDiscovery.ModuleCandidate> findModuleCandidates(Set<String> var0) {
      ArrayList var1 = new ArrayList();

      for (Block var3 : BuiltInRegistries.BLOCK) {
         ResourceLocation var4 = BuiltInRegistries.BLOCK.getKey(var3);
         if (!var4.getNamespace().equals("create") && var0.contains(var4.getNamespace())) {
            boolean var5 = var3 instanceof IRotate;
            Set var6 = referencedProcessingRecipes(var3);
            boolean var7 = supportsItemCharging(var3);
            if (var5 || !var6.isEmpty() || var7) {
               Item var8 = var3.asItem();
               if (var8 instanceof BlockItem) {
                  var1.add(new CreateFamilyRecipeDiscovery.ModuleCandidate(var4, var8, var5, var7, var6));
               }
            }
         }
      }

      return var1;
   }

   private static boolean supportsItemCharging(Block var0) {
      if (var0 instanceof EntityBlock var1) {
         try {
            BlockEntity var2 = var1.newBlockEntity(BlockPos.ZERO, var0.defaultBlockState());
            if (var2 == null) {
               return false;
            }

            for (Class var3 = var2.getClass(); var3 != null && var3 != BlockEntity.class; var3 = var3.getSuperclass()) {
               for (Method var7 : var3.getDeclaredMethods()) {
                  String var8 = var7.getName().toLowerCase(Locale.ROOT);
                  if (var8.contains("charge") && Arrays.stream(var7.getParameterTypes()).anyMatch(ItemStack.class::isAssignableFrom)) {
                     return true;
                  }
               }
            }
         } catch (RuntimeException | LinkageError var9) {
            MekanicalCreate.LOGGER.debug("Could not inspect item charging support for {}", BuiltInRegistries.BLOCK.getKey(var0), var9);
         }

         return false;
      } else {
         return false;
      }
   }

   private static Optional<CreateFamilyRecipeDiscovery.ModuleCandidate> matchModule(
      ResourceLocation var0, List<Recipe<?>> var1, List<CreateFamilyRecipeDiscovery.ModuleCandidate> var2
   ) {
      int var3 = 0;
      CreateFamilyRecipeDiscovery.ModuleCandidate var4 = null;
      boolean var5 = false;

      for (CreateFamilyRecipeDiscovery.ModuleCandidate var7 : var2) {
         if (var7.id().getNamespace().equals(var0.getNamespace())) {
            int var8 = similarity(var0.getPath(), var7.id().getPath());
            if (var1.stream().map(Object::getClass).anyMatch(var7.referencedRecipes()::contains)) {
               var8 += 10000;
            }

            if (var8 > var3) {
               var3 = var8;
               var4 = var7;
               var5 = false;
            } else if (var8 > 0 && var8 == var3) {
               var5 = true;
            }
         }
      }

      return var3 > 0 && !var5 ? Optional.of(var4) : Optional.empty();
   }

   private static Set<Class<?>> referencedProcessingRecipes(Block var0) {
      if (var0 instanceof EntityBlock var1) {
         try {
            BlockEntity var2 = var1.newBlockEntity(BlockPos.ZERO, var0.defaultBlockState());
            if (var2 == null) {
               return Set.of();
            } else {
               LinkedHashSet var3 = new LinkedHashSet();

               for (Class var4 = var2.getClass(); var4 != null && var4 != BlockEntity.class; var4 = var4.getSuperclass()) {
                  Arrays.stream(var4.getDeclaredFields()).forEach(var1x -> collectProcessingRecipeTypes(var1x.getGenericType(), var3));
                  Arrays.stream(var4.getDeclaredMethods()).forEach(var1x -> {
                     collectProcessingRecipeTypes(var1x.getGenericReturnType(), var3);
                     Arrays.stream(var1x.getGenericParameterTypes()).forEach(var1xx -> collectProcessingRecipeTypes(var1xx, var3));
                  });
               }

               return Set.copyOf(var3);
            }
         } catch (RuntimeException | StackOverflowError | LinkageError var5) {
            MekanicalCreate.LOGGER.warn("Skipped unsafe block entity recipe signature inspection for {}", BuiltInRegistries.BLOCK.getKey(var0), var5);
            return Set.of();
         }
      } else {
         return Set.of();
      }
   }

   private static void collectProcessingRecipeTypes(Type var0, Set<Class<?>> var1) {
      visitGenericSignature(var0, var1x -> {
         if (Recipe.class.isAssignableFrom(var1x) && var1x != Recipe.class && var1x != ProcessingRecipe.class) {
            var1.add(var1x);
         }
      });
   }

   static void visitGenericSignature(Type var0, Consumer<Class<?>> var1) {
      visitGenericSignature(var0, var1, new HashSet<>(), 0);
   }

   private static void visitGenericSignature(Type var0, Consumer<Class<?>> var1, Set<Type> var2, int var3) {
      if (var0 != null && var3 < 64 && var2.add(var0)) {
         try {
            if (var0 instanceof Class var4) {
               var1.accept(var4);
            } else if (var0 instanceof ParameterizedType var5) {
               visitGenericSignature(var5.getRawType(), var1, var2, var3 + 1);

               for (Type var12 : var5.getActualTypeArguments()) {
                  visitGenericSignature(var12, var1, var2, var3 + 1);
               }
            } else if (var0 instanceof GenericArrayType var6) {
               visitGenericSignature(var6.getGenericComponentType(), var1, var2, var3 + 1);
            } else if (var0 instanceof WildcardType var7) {
               Arrays.stream(var7.getUpperBounds()).forEach(var3x -> visitGenericSignature(var3x, var1, var2, var3 + 1));
               Arrays.stream(var7.getLowerBounds()).forEach(var3x -> visitGenericSignature(var3x, var1, var2, var3 + 1));
            } else if (var0 instanceof TypeVariable var8) {
               Arrays.stream(var8.getBounds()).forEach(var3x -> visitGenericSignature(var3x, var1, var2, var3 + 1));
            }
         } finally {
            var2.remove(var0);
         }
      }
   }

   static int similarity(String var0, String var1) {
      Set var2 = tokens(var0);
      Set var3 = tokens(var1);
      HashSet var4 = new HashSet(var2);
      var4.retainAll(var3);
      if (var4.isEmpty()) {
         return 0;
      } else {
         int var5 = var4.size() * 100;
         String var6 = String.join("_", var2);
         String var7 = String.join("_", var3);
         if (var6.equals(var7)) {
            var5 += 500;
         } else if (var7.contains(var6) || var6.contains(var7)) {
            var5 += 250;
         }

         return var5;
      }
   }

   private static Set<String> tokens(String var0) {
      LinkedHashSet var1 = new LinkedHashSet();

      for (String var5 : var0.toLowerCase(Locale.ROOT).split("[^a-z0-9]+")) {
         if (!var5.isBlank() && !var5.equals("mechanical") && !var5.equals("kinetic") && !var5.equals("machine") && !var5.equals("block")) {
            var1.add(stem(var5));
         }
      }

      return var1;
   }

   private static String stem(String var0) {
      if (var0.endsWith("ing") && var0.length() > 5) {
         String var1 = var0.substring(0, var0.length() - 3);
         if (var1.endsWith("ll")) {
            var1 = var1.substring(0, var1.length() - 1);
         }

         return var1;
      } else if (var0.endsWith("er") && var0.length() > 4) {
         return var0.substring(0, var0.length() - 2);
      } else {
         return var0.endsWith("ed") && var0.length() > 4 ? var0.substring(0, var0.length() - 2) : var0;
      }
   }

   private static boolean requiresFluids(Recipe<?> var0) {
      if (var0 instanceof ProcessingRecipe var1 && (!var1.getFluidIngredients().isEmpty() || !var1.getFluidResults().isEmpty())) {
         return true;
      }

      return false;
   }

   static List<RecipeHolder<?>> allRecipesFor(RecipeManager var0, RecipeType<?> var1) {
      return var0.getAllRecipesFor(var1);
   }

   private static record DiscoveryResult(List<CreateFamilyRecipeDiscovery.DynamicModuleProfile> profiles) {
      DiscoveryResult(List<CreateFamilyRecipeDiscovery.DynamicModuleProfile> profiles) {
         profiles = List.copyOf(profiles);
         this.profiles = profiles;
      }
   }

   static record DynamicModuleProfile(
      ResourceLocation moduleId, ItemStack module, boolean kinetic, boolean chargesItems, List<CreateFamilyRecipeDiscovery.RecipeTypeBinding> bindings
   ) {
      DynamicModuleProfile(
         ResourceLocation moduleId, ItemStack module, boolean kinetic, boolean chargesItems, List<CreateFamilyRecipeDiscovery.RecipeTypeBinding> bindings
      ) {
         module = module.copyWithCount(1);
         bindings = List.copyOf(bindings);
         this.moduleId = moduleId;
         this.module = module;
         this.kinetic = kinetic;
         this.chargesItems = chargesItems;
         this.bindings = bindings;
      }

      boolean supports(boolean var1) {
         return this.chargesItems || this.bindings.stream().anyMatch(var1x -> var1x.hasItemOnlyRecipes() || var1 && var1x.hasFluidRecipes());
      }
   }

   private static record ModFamily(Set<String> modIds, Set<String> namespaces) {
   }

   private static record ModuleCandidate(ResourceLocation id, Item item, boolean kinetic, boolean chargesItems, Set<Class<?>> referencedRecipes) {
   }

   private static final class MutableProfile {
      private final CreateFamilyRecipeDiscovery.ModuleCandidate module;
      private final List<CreateFamilyRecipeDiscovery.RecipeTypeBinding> bindings = new ArrayList<>();

      private MutableProfile(CreateFamilyRecipeDiscovery.ModuleCandidate var1) {
         this.module = var1;
      }

      private CreateFamilyRecipeDiscovery.DynamicModuleProfile freeze() {
         return new CreateFamilyRecipeDiscovery.DynamicModuleProfile(
            this.module.id(), new ItemStack(this.module.item()), this.module.kinetic(), this.module.chargesItems(), this.bindings
         );
      }
   }

   static record RecipeTypeBinding(ResourceLocation id, RecipeType<?> type, boolean hasItemOnlyRecipes, boolean hasFluidRecipes) {
   }
}
