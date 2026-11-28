package io.github.langqi99.aenx_mekanical_create.client.jei;

import io.github.langqi99.aenx_mekanical_create.content.MekanicalFactoryContainer;
import io.github.langqi99.aenx_mekanical_create.content.MekanicalFactoryControllerBlockEntity;
import io.github.langqi99.aenx_mekanical_create.content.SimulationRecipeResolver;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.transfer.IRecipeTransferInfo;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;

public final class MekanicalFactoryTransferInfo implements IRecipeTransferInfo<MekanicalFactoryContainer, SimulationRecipeResolver.DisplayRecipe> {
   private final MenuType<MekanicalFactoryContainer> menuType;
   private final RecipeType<SimulationRecipeResolver.DisplayRecipe> recipeType;

   public MekanicalFactoryTransferInfo(MenuType<MekanicalFactoryContainer> var1, RecipeType<SimulationRecipeResolver.DisplayRecipe> var2) {
      this.menuType = var1;
      this.recipeType = var2;
   }

   public Class<? extends MekanicalFactoryContainer> getContainerClass() {
      return MekanicalFactoryContainer.class;
   }

   public Optional<MenuType<MekanicalFactoryContainer>> getMenuType() {
      return Optional.of(this.menuType);
   }

   public RecipeType<SimulationRecipeResolver.DisplayRecipe> getRecipeType() {
      return this.recipeType;
   }

   public boolean canHandle(MekanicalFactoryContainer var1, SimulationRecipeResolver.DisplayRecipe var2) {
      return var2.inputs().stream().filter(var0 -> var0.consumed()).count() <= 16L;
   }

   public List<Slot> getRecipeSlots(MekanicalFactoryContainer var1, SimulationRecipeResolver.DisplayRecipe var2) {
      ArrayList var3 = new ArrayList<>(((MekanicalFactoryControllerBlockEntity)var1.getTileEntity()).getInputSlots());
      return var1.getInventoryContainerSlots().stream().filter(var1x -> var3.contains(var1x.getInventorySlot())).map(var0 -> (Slot)var0).toList();
   }

   public List<Slot> getInventorySlots(MekanicalFactoryContainer var1, SimulationRecipeResolver.DisplayRecipe var2) {
      ArrayList var3 = new ArrayList();
      var3.addAll(var1.getMainInventorySlots());
      var3.addAll(var1.getHotBarSlots());
      return var3;
   }
}
