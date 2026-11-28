package io.github.langqi99.aenx_mekanical_create.content;

import mekanism.api.tier.BaseTier;

public final class StressDemand {
   public static final double SU_PER_SPEED_UPGRADE = 0.25;
   public static final double SU_REDUCTION_PER_ENERGY_UPGRADE = 0.25;
   public static final double MIN_UPGRADE_FACTOR = 0.25;
   public static final double SU_PER_SPEED_CORE = 0.25;
   public static final int SIMULATION_CHAMBER_SU = 256;
   public static final int BASIC_FACTORY_SU = 512;
   public static final int ADVANCED_FACTORY_SU = 1024;
   public static final int ELITE_FACTORY_SU = 2048;
   public static final int ULTIMATE_FACTORY_SU = 4096;
   public static final int FLUID_FACTORY_SU_PER_BLOCK = 256;
   public static final double BASELINE_RPM = 64.0;
   public static final double MIN_SPEED_FACTOR = 0.25;
   public static final double MAX_SPEED_FACTOR = 4.0;

   private StressDemand() {
   }

   public static int baseSuForTier(BaseTier var0) {
      if (var0 == null) {
         return 256;
      } else {
         return switch (var0) {
            case BASIC -> 512;
            case ADVANCED -> 1024;
            case ELITE -> 2048;
            case ULTIMATE, CREATIVE -> 4096;
            default -> throw new MatchException(null, null);
         };
      }
   }

   public static long scaledSu(long var0, int var2, int var3) {
      if (var0 <= 0L) {
         return 0L;
      } else {
         double var4 = 1.0 + 0.25 * (double)Math.max(0, var2) - 0.25 * (double)Math.max(0, var3);
         var4 = Math.max(0.25, var4);
         return (long)Math.ceil((double)var0 * var4);
      }
   }

   public static long scaledSu(long var0, int var2, int var3, double var4) {
      return scaledSu(var0, var2, var3);
   }

   public static long fluidFactorySu(int var0) {
      return (long)Math.max(0, var0) * 256L;
   }

   public static long withSpeedCores(long var0, int var2) {
      if (var0 <= 0L) {
         return 0L;
      } else {
         long var3 = Math.round((double)var0 * (1.0 + 0.25 * (double)Math.max(0, var2)));
         return Math.max(var0 / 4L, var3);
      }
   }

   public static double speedFactor(float var0) {
      double var1 = (double)Math.abs(var0);
      if (!Double.isFinite(var1)) {
         return 0.0;
      } else if (var1 <= 1.0) {
         return 0.1;
      } else if (var1 >= 256.0) {
         return 4.0;
      } else if (var1 <= 32.0) {
         return lerp(0.1, 1.0, (var1 - 1.0) / 31.0);
      } else {
         return var1 <= 128.0 ? lerp(1.0, 2.0, (var1 - 32.0) / 96.0) : lerp(2.0, 4.0, (var1 - 128.0) / 128.0);
      }
   }

   private static double lerp(double var0, double var2, double var4) {
      return var0 + (var2 - var0) * var4;
   }
}
