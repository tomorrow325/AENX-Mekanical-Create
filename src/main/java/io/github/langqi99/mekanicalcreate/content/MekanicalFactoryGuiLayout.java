package io.github.langqi99.aenx_mekanical_create.content;

public final class MekanicalFactoryGuiLayout {
   public static final int IMAGE_HEIGHT = 190;
   public static final int INVENTORY_Y_OFFSET = 106;
   public static final int INVENTORY_LABEL_Y = 95;
   public static final int POWER_BAR_X = 11;
   public static final int POWER_BAR_Y = 24;
   public static final int ENERGY_SLOT_X = 6;
   public static final int ENERGY_SLOT_Y = 84;
   public static final int SLOT_SIZE = 18;
   public static final int GROUP_GAP = 5;
   public static final int PROCESS_START_X = 35;
   public static final int PROCESS_START_Y = 24;
   public static final int INPUT_GRID_WIDTH = 72;
   public static final int FLUID_GAUGE_Y = 24;
   public static final int FLUID_GAUGE_WIDTH = 18;
   public static final int FLUID_GAUGE_SPACING = 20;
   public static final int FLUID_CONTAINER_Y = 84;
   public static final int PROGRESS_WIDTH = 28;
   public static final int PROGRESS_Y = 43;
   public static final int OUTPUT_SLOT_Y = 24;
   private static final int RIGHT_MARGIN = 6;

   private MekanicalFactoryGuiLayout() {
   }

   public static int catalystX(int var0) {
      return 35 + var0 / 4 * 18;
   }

   public static int catalystY(int var0) {
      return 24 + var0 % 4 * 18;
   }

   public static int catalystColumnCount(int var0) {
      return Math.max(1, (clampedCatalystSlotCount(var0) + 3) / 4);
   }

   public static int catalystGroupWidth(int var0) {
      return catalystColumnCount(var0) * 18;
   }

   public static int inputStartX(int var0) {
      return 35 + catalystGroupWidth(var0) + 5;
   }

   public static int inputX(int var0, int var1) {
      return inputStartX(var0) + var1 % 4 * 18;
   }

   public static int inputY(int var0) {
      return 24 + var0 / 4 * 18;
   }

   public static int fluidGaugeGroupWidth(int var0) {
      return (clampedTankCount(var0) - 1) * 20 + 18;
   }

   public static int inputFluidStartX(int var0) {
      return inputStartX(var0) + 72 + 5;
   }

   public static int inputFluidGaugeX(int var0, int var1, int var2) {
      return inputFluidStartX(var1) + var2 * 20;
   }

   public static int progressX(int var0, int var1) {
      return inputFluidStartX(var1) + fluidGaugeGroupWidth(var0) + 5;
   }

   public static int outputFluidStartX(int var0, int var1) {
      return progressX(var0, var1) + 28 + 5;
   }

   public static int outputFluidGaugeX(int var0, int var1, int var2) {
      return outputFluidStartX(var0, var1) + var2 * 20;
   }

   public static int inputFluidContainerX(int var0, int var1) {
      return inputFluidStartX(var1) + (fluidGaugeGroupWidth(var0) - 18) / 2 + 1;
   }

   public static int outputFluidContainerX(int var0, int var1) {
      return outputFluidStartX(var0, var1) + (fluidGaugeGroupWidth(var0) - 18) / 2 + 1;
   }

   public static int outputSlotX(int var0, int var1, int var2) {
      return outputFluidStartX(var0, var1) + fluidGaugeGroupWidth(var0) + 5;
   }

   public static int outputSlotY(int var0) {
      return 24 + var0 * 18;
   }

   public static int imageWidth(int var0, int var1) {
      return Math.max(176, outputSlotX(var0, var1, 0) + 18 + 6);
   }

   public static int inventoryXOffset(int var0, int var1) {
      return (imageWidth(var0, var1) - 162) / 2;
   }

   public static int inventoryLabelX(int var0, int var1) {
      return inventoryXOffset(var0, var1);
   }

   private static int clampedTankCount(int var0) {
      return Math.max(1, Math.min(3, var0));
   }

   private static int clampedCatalystSlotCount(int var0) {
      return Math.max(2, Math.min(8, var0));
   }
}
