package io.github.langqi99.mekanicalcreate;

import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.ModConfigSpec.BooleanValue;
import net.neoforged.neoforge.common.ModConfigSpec.Builder;

public final class MekanicalConfig {
   private static final Builder BUILDER = new Builder();
   public static final BooleanValue ENABLE_FULL_JEI_RECIPES = BUILDER.comment(
         new String[]{
            "Register one JEI display for every energy-capable item instead of a",
            "single aggregate info page. Faithful to 0.2.x but costs tens of",
            "seconds of JEI load time on large packs."
         }
      )
      .define("enableFullJeiRecipes", false);
   public static final BooleanValue ENABLE_STRESS_REQUIREMENT = BUILDER.comment("Machines need a connected Create shaft with enough stress to run.")
      .define("enableStressRequirement", true);
   public static final ModConfigSpec SPEC = BUILDER.build();

   private MekanicalConfig() {
   }

   public static boolean fullJeiRecipes() {
      return bool(ENABLE_FULL_JEI_RECIPES, false);
   }

   public static boolean stressRequirementEnabled() {
      return bool(ENABLE_STRESS_REQUIREMENT, true);
   }

   private static boolean bool(BooleanValue var0, boolean var1) {
      try {
         return (Boolean)var0.get();
      } catch (IllegalStateException var3) {
         return var1;
      }
   }
}
