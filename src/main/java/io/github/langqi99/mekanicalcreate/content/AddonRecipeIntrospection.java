package io.github.langqi99.aenx_mekanical_create.content;

import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import io.github.langqi99.aenx_mekanical_create.MekanicalCreate;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.Level;

final class AddonRecipeIntrospection {
   private static final List<String> OUTPUT_GETTERS = List.of("getResultStack", "getOutput", "getResult", "getResultItem");

   private AddonRecipeIntrospection() {
   }

   static boolean hasPotentialItemTransformation(Recipe<?> var0) {
      if (!(var0 instanceof ProcessingRecipe var1)) {
         return var0.getIngredients().isEmpty() ? false : hasItemStackGetter(var0.getClass());
      } else {
         return !var1.getRollableResults().isEmpty() || !var1.getFluidResults().isEmpty();
      }
   }

   static List<ItemStack> itemOutputs(Recipe<?> var0, Level var1) {
      if (var0 instanceof ProcessingRecipe var11) {
         return var11.getRollableResults().stream().map(var0x -> var0x.getStack().copy()).filter(var0x -> !var0x.isEmpty()).toList();
      } else {
         ArrayList var2 = new ArrayList();

         try {
            ItemStack var3 = var0.getResultItem(var1.registryAccess());
            if (!var3.isEmpty()) {
               var2.add(var3.copy());
            }
         } catch (RuntimeException | LinkageError var10) {
         }

         if (!var2.isEmpty()) {
            return List.copyOf(var2);
         } else {
            for (String var4 : OUTPUT_GETTERS) {
               try {
                  Method var5 = var0.getClass().getMethod(var4);
                  if (var5.getParameterCount() == 0
                     && ItemStack.class.isAssignableFrom(var5.getReturnType())
                     && var5.invoke(var0) instanceof ItemStack var7
                     && !var7.isEmpty()) {
                     return List.of(var7.copy());
                  }
               } catch (NoSuchMethodException var8) {
               } catch (InvocationTargetException | LinkageError | IllegalAccessException var9) {
                  MekanicalCreate.LOGGER.debug("Could not read addon recipe output from {}", var0.getClass().getName(), var9);
                  return List.of();
               }
            }

            return List.of();
         }
      }
   }

   private static boolean hasItemStackGetter(Class<?> var0) {
      for (Method var4 : var0.getMethods()) {
         String var5 = var4.getName().toLowerCase(Locale.ROOT);
         if ((var5.contains("result") || var5.contains("output")) && ItemStack.class.isAssignableFrom(var4.getReturnType())) {
            return true;
         }
      }

      return false;
   }
}
