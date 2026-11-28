package io.github.langqi99.aenx_mekanical_create.content;

import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import io.github.langqi99.aenx_mekanical_create.MekanicalCreate;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

final class CreateSifterCompat {
   private static final String NAMESPACE = "createsifter";
   private static final String SIFTING_TYPE_CLASS = "com.oierbravo.createsifter.content.contraptions.components.sifter.recipe.SiftingRecipe$Type";
   private static final String MESH_INTERFACE = "com.oierbravo.createsifter.content.contraptions.components.meshes.IMesh";
   private static final Map<RecipeManager, List<CreateSifterCompat.SiftingRecipeData>> CACHE = new WeakHashMap<>();

   private CreateSifterCompat() {
   }

   static synchronized void clearCache() {
      CACHE.clear();
   }

   static boolean isSifterModule(ItemStack var0) {
      ResourceLocation var1 = BuiltInRegistries.ITEM.getKey(var0.getItem());
      return isSifterModuleId(var1.getNamespace(), var1.getPath());
   }

   static boolean isBrassSifter(ItemStack var0) {
      ResourceLocation var1 = BuiltInRegistries.ITEM.getKey(var0.getItem());
      return "createsifter".equals(var1.getNamespace()) && "brass_sifter".equals(var1.getPath());
   }

   static boolean isSifterModuleId(String var0, String var1) {
      return CreateSifterIds.isSifterModule(var0, var1);
   }

   static List<ItemStack> sifterModules() {
      ArrayList var0 = new ArrayList(2);

      for (String var2 : List.of("sifter", "brass_sifter")) {
         Item var3 = (Item)BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("createsifter", var2));
         if (var3 != null) {
            ItemStack var4 = var3.getDefaultInstance();
            if (!var4.isEmpty() && isSifterModule(var4)) {
               var0.add(var4);
            }
         }
      }

      return List.copyOf(var0);
   }

   static boolean isMesh(ItemStack var0) {
      if (var0.isEmpty()) {
         return false;
      } else {
         ResourceLocation var1 = BuiltInRegistries.ITEM.getKey(var0.getItem());
         return "createsifter".equals(var1.getNamespace()) && var1.getPath().endsWith("_mesh")
            ? true
            : implementsInterface(var0.getItem().getClass(), "com.oierbravo.createsifter.content.contraptions.components.meshes.IMesh");
      }
   }

   static List<ItemStack> meshes(Level var0) {
      Set var1 = Collections.newSetFromMap(new IdentityHashMap());
      ArrayList var2 = new ArrayList();

      for (CreateSifterCompat.SiftingRecipeData var4 : recipes(var0)) {
         if (var1.add(var4.mesh.getItem())) {
            var2.add(var4.mesh.copyWithCount(1));
         }
      }

      return List.copyOf(var2);
   }

   static synchronized List<CreateSifterCompat.SiftingRecipeData> recipes(Level var0) {
      return CACHE.computeIfAbsent(var0.getRecipeManager(), var1 -> discoverRecipes(var0));
   }

   private static List<CreateSifterCompat.SiftingRecipeData> discoverRecipes(Level var0) {
      ArrayList var1 = new ArrayList();
      List var2 = siftingRecipeTypes();

      for (RecipeType var4 : var2) {
         for (RecipeHolder var6 : CreateFamilyRecipeDiscovery.allRecipesFor(var0.getRecipeManager(), var4)) {
            read(var6).ifPresent(var1::add);
         }
      }

      MekanicalCreate.LOGGER.info("Create: Sifter compatibility discovered {} sifting recipes using {} type(s)", var1.size(), var2.size());
      return List.copyOf(var1);
   }

   private static List<RecipeType<?>> siftingRecipeTypes() {
      Set var0 = Collections.newSetFromMap(new IdentityHashMap());
      ArrayList var1 = new ArrayList();

      try {
         Class var2 = Class.forName(
            "com.oierbravo.createsifter.content.contraptions.components.sifter.recipe.SiftingRecipe$Type", true, CreateSifterCompat.class.getClassLoader()
         );
         Field var3 = var2.getField("INSTANCE");
         if (var3.get(null) instanceof RecipeType var5 && var0.add(var5)) {
            var1.add(var5);
         }
      } catch (LinkageError | RuntimeException | ReflectiveOperationException var6) {
         MekanicalCreate.LOGGER.debug("Could not access Create: Sifter's native recipe type", var6);
      }

      for (Entry var8 : BuiltInRegistries.RECIPE_TYPE.entrySet()) {
         ResourceLocation var9 = ((ResourceKey)var8.getKey()).location();
         RecipeType var10 = (RecipeType)var8.getValue();
         if (CreateSifterIds.isSiftingRecipeType(var9.getNamespace(), var9.getPath()) && var0.add(var10)) {
            var1.add(var10);
         }
      }

      return List.copyOf(var1);
   }

   private static Optional<CreateSifterCompat.SiftingRecipeData> read(RecipeHolder<?> var0) {
      Recipe var1 = var0.value();
      if (!var1.getClass().getName().endsWith(".SiftingRecipe")) {
         return Optional.empty();
      } else {
         try {
            Ingredient var2 = invoke(var1, "getInput", Ingredient.class);
            ItemStack var3 = invoke(var1, "getMesh", ItemStack.class);
            Boolean var4 = invoke(var1, "isWaterlogged", Boolean.class);
            Boolean var5 = invoke(var1, "requiresAdvancedSifter", Boolean.class);
            Integer var6 = invoke(var1, "getProcessingTime", Integer.class);
            if (var1.getClass().getMethod("getRollableResults").invoke(var1) instanceof List var8 && !var2.isEmpty() && !var3.isEmpty()) {
               List var9 = var8.stream().filter(ProcessingOutput.class::isInstance).map(ProcessingOutput.class::cast).toList();
               if (var9.isEmpty()) {
                  return Optional.empty();
               }

               return Optional.of(new CreateSifterCompat.SiftingRecipeData(var0.id(), var2, var3.copyWithCount(1), var9, Math.max(20, var6), var4, var5));
            }

            return Optional.empty();
         } catch (LinkageError | RuntimeException | ReflectiveOperationException var10) {
            MekanicalCreate.LOGGER.debug("Could not inspect Create: Sifter recipe {}", var0.id(), var10);
            return Optional.empty();
         }
      }
   }

   private static <T> T invoke(Object var0, String var1, Class<T> var2) throws NoSuchMethodException, InvocationTargetException, IllegalAccessException {
      Method var3 = var0.getClass().getMethod(var1);
      Object var4 = var3.invoke(var0);
      if (var2 == Integer.class && var4 instanceof Integer) {
         return (T)((Integer)var4);
      } else {
         return (T)(var2 == Boolean.class && var4 instanceof Boolean ? (Boolean)var4 : var2.cast(var4));
      }
   }

   private static boolean implementsInterface(@Nullable Class<?> var0, String var1) {
      if (var0 == null) {
         return false;
      } else {
         for (Class var5 : var0.getInterfaces()) {
            if (var5.getName().equals(var1) || implementsInterface(var5, var1)) {
               return true;
            }
         }

         return implementsInterface(var0.getSuperclass(), var1);
      }
   }

   static record SiftingRecipeData(
      ResourceLocation id, Ingredient input, ItemStack mesh, List<ProcessingOutput> outputs, int duration, boolean waterlogged, boolean requiresAdvancedSifter
   ) {
      SiftingRecipeData(
         ResourceLocation id,
         Ingredient input,
         ItemStack mesh,
         List<ProcessingOutput> outputs,
         int duration,
         boolean waterlogged,
         boolean requiresAdvancedSifter
      ) {
         mesh = mesh.copyWithCount(1);
         outputs = List.copyOf(outputs);
         this.id = id;
         this.input = input;
         this.mesh = mesh;
         this.outputs = outputs;
         this.duration = duration;
         this.waterlogged = waterlogged;
         this.requiresAdvancedSifter = requiresAdvancedSifter;
      }
   }
}
