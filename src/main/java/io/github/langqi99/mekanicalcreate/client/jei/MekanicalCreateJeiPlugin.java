package io.github.langqi99.aenx_mekanical_create.client.jei;

import io.github.langqi99.aenx_mekanical_create.MekanicalConfig;
import io.github.langqi99.aenx_mekanical_create.MekanicalCreate;
import io.github.langqi99.aenx_mekanical_create.client.FluidMekanicalFactoryScreen;
import io.github.langqi99.aenx_mekanical_create.client.SimulationChamberScreen;
import io.github.langqi99.aenx_mekanical_create.content.MekanicalFactoryContainer;
import io.github.langqi99.aenx_mekanical_create.content.SimulationRecipeResolver;
import io.github.langqi99.aenx_mekanical_create.registry.ModBlocks;
import io.github.langqi99.aenx_mekanical_create.registry.ModMenus;
import java.util.List;
import java.util.stream.Stream;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import org.jetbrains.annotations.NotNull;

@JeiPlugin
public final class MekanicalCreateJeiPlugin implements IModPlugin {
   private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("aenx_mekanical_create", "jei_plugin");

   public MekanicalCreateJeiPlugin() {
   }

   private static ItemStack chamberStack() {
      return new ItemStack((ItemLike)ModBlocks.SIMULATION_CHAMBER.get());
   }

   private static List<ItemStack> factoryStacks() {
      return List.of(
         chamberStack(),
         new ItemStack((ItemLike)ModBlocks.BASIC_MEKANICAL_FACTORY.get()),
         new ItemStack((ItemLike)ModBlocks.ADVANCED_MEKANICAL_FACTORY.get()),
         new ItemStack((ItemLike)ModBlocks.ELITE_MEKANICAL_FACTORY.get()),
         new ItemStack((ItemLike)ModBlocks.ULTIMATE_MEKANICAL_FACTORY.get())
      );
   }

   private static ItemStack fluidFactoryStack() {
      return new ItemStack((ItemLike)ModBlocks.FLUID_MEKANICAL_FACTORY.get());
   }

   @NotNull
   public ResourceLocation getPluginUid() {
      return ID;
   }

   public void registerCategories(IRecipeCategoryRegistration var1) {
      IGuiHelper var2 = var1.getJeiHelpers().getGuiHelper();
      var1.addRecipeCategories(
         new IRecipeCategory[]{
            new SimulationChamberRecipeCategory(var2, chamberStack(), false), new SimulationChamberRecipeCategory(var2, fluidFactoryStack(), true)
         }
      );
   }

   public void registerRecipes(IRecipeRegistration var1) {
      long var2 = System.nanoTime();
      ClientLevel var4 = Minecraft.getInstance().level;
      if (var4 != null) {
         List var5 = SimulationRecipeResolver.getDisplayRecipes(var4, false);
         List var6 = SimulationRecipeResolver.getDisplayRecipes(var4, true);
         var1.addRecipes(SimulationChamberRecipeCategory.TYPE, var5);
         var1.addRecipes(SimulationChamberRecipeCategory.FLUID_TYPE, var6);
         long var7 = Stream.<SimulationRecipeResolver.DisplayRecipe>concat(var5.stream(), var6.stream())
            .filter(var0 -> var0.sequenceSteps() > 0)
            .filter(var0 -> !var0.id().getNamespace().equals("create"))
            .count();
         MekanicalCreate.LOGGER
            .info(
               "Registered {} item and {} fluid factory JEI recipes, including {} external sequenced-assembly variants",
               new Object[]{var5.size(), var6.size(), var7}
            );
         if (!MekanicalConfig.fullJeiRecipes()) {
            for (ItemStack var10 : SimulationRecipeResolver.chargingModules(var4)) {
               var1.addItemStackInfo(var10, new Component[]{Component.translatable("jei.aenx_mekanical_create.charging_info")});
            }
         }
      }

      for (ItemStack var12 : factoryStacks()) {
         var1.addItemStackInfo(var12, new Component[]{Component.translatable("jei.aenx_mekanical_create.info")});
      }

      var1.addItemStackInfo(fluidFactoryStack(), new Component[]{Component.translatable("jei.aenx_mekanical_create.fluid_info")});
      MekanicalCreate.LOGGER
         .info("Mekanical Create JEI registration finished in {} ms", Math.max(0L, Math.round((double)(System.nanoTime() - var2) / 1000000.0)));
   }

   public void registerRecipeCatalysts(IRecipeCatalystRegistration var1) {
      for (ItemStack var3 : factoryStacks()) {
         var1.addRecipeCatalyst(var3, new RecipeType[]{SimulationChamberRecipeCategory.TYPE});
      }

      var1.addRecipeCatalyst(fluidFactoryStack(), new RecipeType[]{SimulationChamberRecipeCategory.FLUID_TYPE});
   }

   public void registerGuiHandlers(IGuiHandlerRegistration var1) {
      var1.addRecipeClickArea(SimulationChamberScreen.class, 123, 55, 28, 8, new RecipeType[]{SimulationChamberRecipeCategory.TYPE});
      var1.addRecipeClickArea(FluidMekanicalFactoryScreen.class, 158, 43, 84, 8, new RecipeType[]{SimulationChamberRecipeCategory.FLUID_TYPE});
   }

   public void registerRecipeTransferHandlers(IRecipeTransferRegistration var1) {
      var1.addRecipeTransferHandler(new SimulationChamberTransferInfo((MenuType)ModMenus.SIMULATION_CHAMBER.get(), SimulationChamberRecipeCategory.TYPE));
      var1.addRecipeTransferHandler(
         new MekanicalFactoryTransferInfo(
            (MenuType<MekanicalFactoryContainer>)ModMenus.FLUID_MEKANICAL_FACTORY.get(), SimulationChamberRecipeCategory.FLUID_TYPE
         )
      );
   }
}
