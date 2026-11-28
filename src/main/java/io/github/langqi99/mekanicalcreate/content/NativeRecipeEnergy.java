package io.github.langqi99.aenx_mekanical_create.content;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;

final class NativeRecipeEnergy {
   private static final List<String> TOTAL_ENERGY_GETTERS = List.of("getEnergy", "getEnergyRequired", "getTotalEnergy");
   private static final List<String> RATE_GETTERS = List.of("getMaxChargeRate", "getEnergyPerTick", "getPower", "getMaxEnergyUsage");
   private static final List<String> MODULE_CHARGE_RATE_GETTERS = List.of(
      "getConsumption", "getChargeRate", "getEnergyPerTick", "getMaxEnergyUsage", "getMaxIn"
   );

   private NativeRecipeEnergy() {
   }

   static Optional<NativeRecipeEnergy.EnergyProfile> profile(Object var0, int var1) {
      long var2 = readPositiveLong(var0, TOTAL_ENERGY_GETTERS);
      long var4 = readPositiveLong(var0, RATE_GETTERS);
      if (var2 <= 0L && var4 <= 0L) {
         return Optional.empty();
      } else {
         int var6 = Math.max(1, var1);
         long var7;
         if (var2 > 0L && var4 > 0L) {
            var6 = Math.toIntExact(Math.min(2147483647L, ceilDiv(var2, var4)));
            var7 = ceilDiv(var2, (long)var6);
         } else if (var2 > 0L) {
            var7 = ceilDiv(var2, (long)var6);
         } else {
            var7 = var4;
         }

         return Optional.of(new NativeRecipeEnergy.EnergyProfile(var6, Math.max(1L, var7)));
      }
   }

   static long itemChargingRate(ItemStack var0) {
      if (var0.getItem() instanceof BlockItem var1 && var1.getBlock() instanceof EntityBlock var2) {
         try {
            BlockEntity var6 = var2.newBlockEntity(BlockPos.ZERO, var1.getBlock().defaultBlockState());
            if (var6 != null) {
               return Math.max(1L, readPositiveLong(var6, MODULE_CHARGE_RATE_GETTERS));
            }
         } catch (RuntimeException | LinkageError var4) {
         }

         return 1L;
      }

      return 1L;
   }

   private static long readPositiveLong(Object var0, List<String> var1) {
      for (String var3 : var1) {
         try {
            Method var4 = var0.getClass().getMethod(var3);
            if (var4.getParameterCount() == 0 && Number.class.isAssignableFrom(var4.getReturnType())) {
               if (var4.invoke(var0) instanceof Number var10 && var10.longValue() > 0L) {
                  return var10.longValue();
               }
            } else if (var4.getParameterCount() == 0 && var4.getReturnType().isPrimitive() && var4.invoke(var0) instanceof Number var6 && var6.longValue() > 0L
               )
             {
               return var6.longValue();
            }
         } catch (NoSuchMethodException var7) {
         } catch (InvocationTargetException | LinkageError | IllegalAccessException var8) {
            return 0L;
         }
      }

      return 0L;
   }

   private static long ceilDiv(long var0, long var2) {
      return 1L + (var0 - 1L) / var2;
   }

   static record EnergyProfile(int duration, long energyPerTick) {
   }
}
