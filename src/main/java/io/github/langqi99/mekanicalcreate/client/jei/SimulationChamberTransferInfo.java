package io.github.langqi99.aenx_mekanical_create.client.jei;

import io.github.langqi99.aenx_mekanical_create.content.SimulationChamberBlockEntity;
import io.github.langqi99.aenx_mekanical_create.content.SimulationRecipeResolver;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.transfer.IRecipeTransferInfo;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;

public final class SimulationChamberTransferInfo<TILE extends SimulationChamberBlockEntity>
   implements IRecipeTransferInfo<MekanismTileContainer<TILE>, SimulationRecipeResolver.DisplayRecipe> {
   private final MenuType<MekanismTileContainer<TILE>> menuType;
   private final RecipeType<SimulationRecipeResolver.DisplayRecipe> recipeType;

   public SimulationChamberTransferInfo(MenuType<MekanismTileContainer<TILE>> var1, RecipeType<SimulationRecipeResolver.DisplayRecipe> var2) {
      this.menuType = var1;
      this.recipeType = var2;
   }

   public Class<? extends MekanismTileContainer<TILE>> getContainerClass() {
      return MekanismTileContainer.class;
   }

   public Optional<MenuType<MekanismTileContainer<TILE>>> getMenuType() {
      return Optional.of(this.menuType);
   }

   public RecipeType<SimulationRecipeResolver.DisplayRecipe> getRecipeType() {
      return this.recipeType;
   }

   public boolean canHandle(MekanismTileContainer<TILE> var1, SimulationRecipeResolver.DisplayRecipe var2) {
      long var3 = var2.inputs().stream().filter(var0 -> var0.consumed()).count();
      return var3 <= 16L;
   }

   public List<Slot> getRecipeSlots(MekanismTileContainer<TILE> var1, SimulationRecipeResolver.DisplayRecipe var2) {
      ArrayList var3 = new ArrayList<>(((SimulationChamberBlockEntity)var1.getTileEntity()).getInputSlots());
      return var1.getInventoryContainerSlots().stream().filter(var1x -> var3.contains(var1x.getInventorySlot())).map(var0 -> (Slot)var0).toList();
   }

   public List<Slot> getInventorySlots(MekanismTileContainer<TILE> var1, SimulationRecipeResolver.DisplayRecipe var2) {
      ArrayList var3 = new ArrayList();
      var3.addAll(var1.getMainInventorySlots());
      var3.addAll(var1.getHotBarSlots());
      return var3;
   }
}
