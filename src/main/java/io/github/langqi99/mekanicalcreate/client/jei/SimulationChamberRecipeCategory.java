package io.github.langqi99.aenx_mekanical_create.client.jei;

import com.mojang.serialization.Codec;
import io.github.langqi99.aenx_mekanical_create.content.SimulationRecipeResolver;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import mekanism.client.gui.element.GuiElement;
import mekanism.client.gui.element.GuiUpArrow;
import mekanism.client.gui.element.bar.GuiVerticalPowerBar;
import mekanism.client.gui.element.gauge.GaugeType;
import mekanism.client.gui.element.gauge.GuiFluidGauge;
import mekanism.client.gui.element.gauge.GuiGauge;
import mekanism.client.gui.element.progress.GuiProgress;
import mekanism.client.gui.element.progress.ProgressType;
import mekanism.client.gui.element.slot.GuiSlot;
import mekanism.client.gui.element.slot.SlotType;
import mekanism.client.recipe_viewer.RecipeViewerUtils;
import mekanism.client.recipe_viewer.jei.BaseRecipeCategory;
import mekanism.common.inventory.container.slot.SlotOverlay;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.util.text.TextUtils;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.ICodecHelper;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.IRecipeManager;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class SimulationChamberRecipeCategory extends BaseRecipeCategory<SimulationRecipeResolver.DisplayRecipe> {
   public static final RecipeType<SimulationRecipeResolver.DisplayRecipe> TYPE = RecipeType.create(
      "aenx_mekanical_create", "simulation_chamber", SimulationRecipeResolver.DisplayRecipe.class
   );
   public static final RecipeType<SimulationRecipeResolver.DisplayRecipe> FLUID_TYPE = RecipeType.create(
      "aenx_mekanical_create", "fluid_mekanical_factory", SimulationRecipeResolver.DisplayRecipe.class
   );
   private static final int HEIGHT = 106;
   private static final int COMPACT_HEIGHT = 106;
   private static final int COMPACT_WIDTH = 194;
   private static final int INPUT_X = 32;
   private static final int INPUT_Y = 8;
   private static final int COMPACT_FLOW_LEFT = 28;
   private static final int COMPACT_FLOW_RIGHT = 183;
   private static final int COMPACT_CONTENT_TOP = 8;
   private static final int COMPACT_CONTENT_HEIGHT = 72;
   private static final int COMPACT_ENERGY_X = 186;
   private static final int COMPACT_GAUGE_SPACING = 20;
   private static final int COMPACT_COMBINE_GAP = 10;
   private static final int COMPACT_ARROW_GAP = 5;
   private static final int[] OUTPUT_Y = new int[]{18, 55};
   private final GuiSlot moduleSlot;
   private final GuiSlot conditionSlot;
   private final List<GuiSlot> inputSlots = new ArrayList<>(16);
   private final List<GuiSlot> outputGroups = new ArrayList<>(2);
   private final List<GuiSlot> compactOutputSlots = new ArrayList<>(4);
   private final List<GuiFluidGauge> inputFluidGauges = new ArrayList<>(3);
   private final List<GuiFluidGauge> outputFluidGauges = new ArrayList<>(3);
   private final GuiProgress processProgress;
   private final boolean supportsFluids;
   private final int inputX;
   private final int outputX;
   private int compactTextX = 28;
   private int inputPlusX = -1;
   private int outputPlusX = -1;

   public SimulationChamberRecipeCategory(IGuiHelper var1, ItemStack var2, boolean var3) {
      super(
         var1,
         var3 ? FLUID_TYPE : TYPE,
         Component.translatable(var3 ? "jei.aenx_mekanical_create.fluid_mekanical_factory" : "jei.aenx_mekanical_create.simulation_chamber"),
         var1.createDrawableIngredient(VanillaTypes.ITEM_STACK, var2),
         0,
         0,
         var3 ? 194 : 194,
         var3 ? 106 : 106
      );
      this.supportsFluids = var3;
      this.inputX = var3 ? 28 : 32;
      this.outputX = 140;
      this.moduleSlot = this.addSlot(SlotType.EXTRA, 5, 8);
      this.conditionSlot = this.addSlot(SlotType.EXTRA, 5, 26);
      this.addElement(new GuiUpArrow(this, 9, 47));
      this.addSlot(SlotType.POWER, 5, 62).with(SlotOverlay.POWER);

      for (int var4 = 0; var4 < 16; var4++) {
         this.inputSlots.add(this.addSlot(SlotType.INPUT, this.inputX + var4 % 4 * 18, 8 + var4 / 4 * 18));
      }

      if (var3) {
         for (int var8 = 0; var8 < 4; var8++) {
            this.compactOutputSlots.add(this.addSlot(SlotType.OUTPUT, 28, 8));
         }

         for (int var9 = 0; var9 < 3; var9++) {
            this.inputFluidGauges.add((GuiFluidGauge)this.addElement(GuiFluidGauge.getDummy(GaugeType.SMALL_MED.with(DataType.INPUT), this, 28, 8)));
            this.outputFluidGauges.add((GuiFluidGauge)this.addElement(GuiFluidGauge.getDummy(GaugeType.SMALL_MED.with(DataType.OUTPUT), this, 28, 8)));
         }
      } else {
         for (int var7 : OUTPUT_Y) {
            this.outputGroups.add(this.addSlot(SlotType.OUTPUT_WIDE, this.outputX, var7));
         }
      }

      this.processProgress = this.addSimpleProgress(var3 ? ProgressType.SMALL_RIGHT : ProgressType.BAR, var3 ? 28 : 110, var3 ? 40 : 42);
      this.addElement(new GuiVerticalPowerBar(this, RecipeViewerUtils.FULL_BAR, var3 ? 186 : 186, 9));
   }

   public void setRecipe(@NotNull IRecipeLayoutBuilder var1, @NotNull SimulationRecipeResolver.DisplayRecipe var2, @NotNull IFocusGroup var3) {
      this.layoutDynamicElements(var2);
      var1.setShapeless();
      this.initItem(var1, RecipeIngredientRole.CATALYST, this.moduleSlot, List.of(var2.module()))
         .setSlotName("module")
         .addTooltipCallback((var0, var1x) -> var1x.add(Component.translatable("jei.aenx_mekanical_create.slot.module").withStyle(ChatFormatting.AQUA)));
      if (!var2.condition().isEmpty()) {
         this.initItem(var1, RecipeIngredientRole.CATALYST, this.conditionSlot, List.of(var2.condition()))
            .setSlotName("condition")
            .addTooltipCallback((var0, var1x) -> var1x.add(Component.translatable("jei.aenx_mekanical_create.slot.condition").withStyle(ChatFormatting.AQUA)));
      }

      int var4 = Math.min(var2.inputs().size(), this.inputSlots.size());

      for (int var5 = 0; var5 < var4; var5++) {
         SimulationRecipeResolver.DisplayInput var6 = var2.inputs().get(var5);
         RecipeIngredientRole var7 = var6.consumed() ? RecipeIngredientRole.INPUT : RecipeIngredientRole.CATALYST;
         IRecipeSlotBuilder var8 = this.initItem(var1, var7, this.inputSlots.get(var5), withCount(var6)).setSlotName("material_" + var5);
         if (!var6.consumed()) {
            var8.addTooltipCallback((var0, var1x) -> var1x.add(Component.translatable("jei.aenx_mekanical_create.not_consumed").withStyle(ChatFormatting.GRAY)));
         }
      }

      int var14 = this.supportsFluids ? Math.min(var2.fluidInputs().size(), this.inputFluidGauges.size()) : 0;

      for (int var15 = 0; var15 < var14; var15++) {
         this.initFluid(var1, RecipeIngredientRole.INPUT, (GuiGauge)this.inputFluidGauges.get(var15), Arrays.asList(var2.fluidInputs().get(var15).getFluids()))
            .setSlotName("fluid_input_" + var15);
      }

      int var16 = this.supportsFluids ? Math.min(var2.fluidOutputs().size(), this.outputFluidGauges.size()) : 0;

      for (int var17 = 0; var17 < var16; var17++) {
         FluidStack var19 = var2.fluidOutputs().get(var17);
         this.initFluid(var1, RecipeIngredientRole.OUTPUT, (GuiGauge)this.outputFluidGauges.get(var17), List.of(var19)).setSlotName("fluid_output_" + var17);
      }

      int var18 = Math.min(var2.outputs().size(), this.supportsFluids ? this.compactOutputSlots.size() : this.outputGroups.size() * 2);

      for (int var20 = 0; var20 < var18; var20++) {
         SimulationRecipeResolver.DisplayOutput var9 = var2.outputs().get(var20);
         IRecipeSlotBuilder var10;
         if (this.supportsFluids) {
            var10 = this.initItem(var1, RecipeIngredientRole.OUTPUT, this.compactOutputSlots.get(var20), List.of(var9.stack())).setSlotName("output_" + var20);
         } else {
            GuiSlot var11 = this.outputGroups.get(var20 / 2);
            int var12 = var11.getX() + (var20 % 2 == 0 ? 4 : 20);
            int var13 = var11.getY() + 4;
            var10 = this.initItem(var1, RecipeIngredientRole.OUTPUT, var12, var13, List.of(var9.stack())).setSlotName("output_" + var20);
         }

         if (var9.chance() < 0.9999F) {
            var10.addTooltipCallback(
               (var1x, var2x) -> var2x.add(
                     Component.translatable("jei.aenx_mekanical_create.chance", new Object[]{TextUtils.getPercent((double)var9.chance())})
                        .withStyle(ChatFormatting.GOLD)
                  )
            );
         }
      }
   }

   private static List<ItemStack> withCount(SimulationRecipeResolver.DisplayInput var0) {
      return Arrays.stream(var0.ingredient().getItems()).map(var1 -> var1.copyWithCount(var0.count())).toList();
   }

   protected void renderElements(SimulationRecipeResolver.DisplayRecipe var1, IRecipeSlotsView var2, GuiGraphics var3, int var4, int var5) {
      this.layoutDynamicElements(var1);
      this.updateDynamicElementVisibility(var1);
      super.renderElements(var1, var2, var3, var4, var5);
      Font var6 = Minecraft.getInstance().font;
      if (this.supportsFluids) {
         if (this.inputPlusX >= 0) {
            var3.drawCenteredString(var6, "+", this.inputPlusX, 40, -10461088);
         }

         if (this.outputPlusX >= 0) {
            var3.drawCenteredString(var6, "+", this.outputPlusX, 40, -10461088);
         }
      }

      var3.drawString(var6, var1.processName(), this.supportsFluids ? this.compactTextX : this.inputX, this.supportsFluids ? 84 : 86, -12566464, false);
      if (var1.sequenceSteps() > 0) {
         var3.drawString(
            var6,
            Component.translatable("jei.aenx_mekanical_create.sequence_summary", new Object[]{var1.sequenceSteps(), var1.loops()}),
            this.supportsFluids ? this.compactTextX : this.inputX,
            this.supportsFluids ? 94 : 96,
            -10461088,
            false
         );
      }
   }

   private void layoutDynamicElements(SimulationRecipeResolver.DisplayRecipe var1) {
      if (this.supportsFluids) {
         if (var1.condition().isEmpty()) {
            moveSlot(this.moduleSlot, 5, 17);
         } else {
            moveSlot(this.moduleSlot, 5, 8);
            moveSlot(this.conditionSlot, 5, 26);
         }

         int var2 = Math.min(var1.inputs().size(), this.inputSlots.size());
         int var3 = Math.min(var1.fluidInputs().size(), this.inputFluidGauges.size());
         int var4 = Math.min(var1.outputs().size(), this.compactOutputSlots.size());
         int var5 = Math.min(var1.fluidOutputs().size(), this.outputFluidGauges.size());
         int var6 = Math.min(4, var2);
         int var7 = var2 == 0 ? 0 : (var2 + var6 - 1) / var6;
         int var8 = var6 * 18;
         int var9 = gaugeGroupWidth(var3);
         int var10 = Math.min(2, var4);
         int var11 = var4 == 0 ? 0 : (var4 + var10 - 1) / var10;
         int var12 = var10 * 18;
         int var13 = gaugeGroupWidth(var5);
         byte var14 = 10;
         byte var15 = 5;
         int var16 = combinedWidth(var8, var9, var14);
         int var17 = combinedWidth(var13, var12, var14);
         int var18 = var16 + var15 + this.processProgress.getWidth() + var15 + var17;
         short var19 = 155;
         if (var18 > var19) {
            var14 = 6;
            var15 = 3;
            var16 = combinedWidth(var8, var9, var14);
            var17 = combinedWidth(var13, var12, var14);
            var18 = var16 + var15 + this.processProgress.getWidth() + var15 + var17;
         }

         int var20 = var18 <= var19 ? 28 + (var19 - var18) / 2 : Math.max(24, 183 - var18);
         this.compactTextX = var20;
         this.inputPlusX = -1;
         this.outputPlusX = -1;
         if (var2 > 0) {
            int var21 = var7 * 18;
            int var22 = centeredY(var21);

            for (int var23 = 0; var23 < var2; var23++) {
               moveSlot(this.inputSlots.get(var23), var20 + var23 % var6 * 18, var22 + var23 / var6 * 18);
            }

            var20 += var8;
         }

         if (var2 > 0 && var3 > 0) {
            this.inputPlusX = var20 + var14 / 2;
            var20 += var14;
         }

         if (var3 > 0) {
            layoutGaugeRow(this.inputFluidGauges, var3, var20);
            var20 += var9;
         }

         var20 += var15;
         moveElement(this.processProgress, var20, centeredY(this.processProgress.getHeight()));
         var20 += this.processProgress.getWidth() + var15;
         if (var5 > 0) {
            layoutGaugeRow(this.outputFluidGauges, var5, var20);
            var20 += var13;
         }

         if (var5 > 0 && var4 > 0) {
            this.outputPlusX = var20 + var14 / 2;
            var20 += var14;
         }

         if (var4 > 0) {
            byte var29 = 18;
            int var30 = var11 * var29;
            int var31 = centeredY(var30);

            for (int var24 = 0; var24 < var4; var24++) {
               moveSlot(this.compactOutputSlots.get(var24), var20 + var24 % var10 * 18, var31 + var24 / var10 * var29);
            }
         }
      }
   }

   private static int combinedWidth(int var0, int var1, int var2) {
      if (var0 == 0) {
         return var1;
      } else {
         return var1 == 0 ? var0 : var0 + var2 + var1;
      }
   }

   private static int gaugeGroupWidth(int var0) {
      return var0 == 0 ? 0 : (var0 - 1) * 20 + 18;
   }

   private static int centeredY(int var0) {
      return 8 + (72 - var0) / 2;
   }

   private static void layoutGaugeRow(List<GuiFluidGauge> var0, int var1, int var2) {
      int var3 = centeredY(((GuiFluidGauge)var0.get(0)).getHeight());

      for (int var4 = 0; var4 < var1; var4++) {
         moveElement((GuiElement)var0.get(var4), var2 + var4 * 20, var3);
      }
   }

   private static void moveSlot(GuiSlot var0, int var1, int var2) {
      moveElement(var0, var1 - 1, var2 - 1);
   }

   private static void moveElement(GuiElement var0, int var1, int var2) {
      var0.move(var1 - var0.getX(), var2 - var0.getY());
   }

   private void updateDynamicElementVisibility(SimulationRecipeResolver.DisplayRecipe var1) {
      if (this.supportsFluids) {
         this.conditionSlot.visible = !var1.condition().isEmpty();

         for (int var2 = 0; var2 < this.inputSlots.size(); var2++) {
            this.inputSlots.get(var2).visible = var2 < var1.inputs().size();
         }

         for (int var3 = 0; var3 < this.compactOutputSlots.size(); var3++) {
            this.compactOutputSlots.get(var3).visible = var3 < var1.outputs().size();
         }

         for (int var4 = 0; var4 < this.inputFluidGauges.size(); var4++) {
            this.inputFluidGauges.get(var4).visible = var4 < var1.fluidInputs().size();
         }

         for (int var5 = 0; var5 < this.outputFluidGauges.size(); var5++) {
            this.outputFluidGauges.get(var5).visible = var5 < var1.fluidOutputs().size();
         }
      }
   }

   public ResourceLocation getRegistryName(SimulationRecipeResolver.DisplayRecipe var1) {
      return var1.id();
   }

   @Nullable
   public Codec<SimulationRecipeResolver.DisplayRecipe> getCodec(ICodecHelper var1, IRecipeManager var2) {
      return null;
   }
}
