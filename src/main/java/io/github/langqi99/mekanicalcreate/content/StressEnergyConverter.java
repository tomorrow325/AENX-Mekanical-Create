package io.github.langqi99.aenx_mekanical_create.content;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.api.stress.BlockStressValues;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import io.github.langqi99.aenx_mekanical_create.MekanicalCreate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;

final class StressEnergyConverter {
   static final int VIRTUAL_RPM = 64;
   static final int STRESS_UNITS_PER_FE = 4;
   static final long MINIMUM_ENERGY_PER_TICK = 16L;

   private StressEnergyConverter() {
   }

   static long energyPerTick(ItemStack var0, int var1) {
      double var2 = stressImpact(var0);
      if (var0.is(AllBlocks.CRUSHING_WHEEL.asItem())) {
         var2 *= 2.0;
      } else if (var0.is(AllBlocks.MECHANICAL_CRAFTER.asItem())) {
         var2 *= (double)Math.max(1, var1);
      }

      return Double.isFinite(var2) && !(var2 <= 0.0) ? Math.max(16L, (long)Math.ceil(var2 * 64.0 / 4.0)) : 16L;
   }

   static double stressImpact(ItemStack var0) {
      if (var0.getItem() instanceof BlockItem var1) {
         Block var11 = var1.getBlock();
         double var3 = BlockStressValues.getImpact(var11);
         if (Double.isFinite(var3) && var3 > 0.0) {
            return var3;
         } else {
            if (var11 instanceof EntityBlock var5) {
               try {
                  if (var5.newBlockEntity(BlockPos.ZERO, var11.defaultBlockState()) instanceof KineticBlockEntity var7) {
                     double var8 = (double)var7.calculateStressApplied();
                     if (Double.isFinite(var8) && var8 > 0.0) {
                        return var8;
                     }
                  }
               } catch (RuntimeException | LinkageError var10) {
                  MekanicalCreate.LOGGER.debug("Could not calculate addon stress impact for {}", var1.getBlock().getDescriptionId(), var10);
               }
            }

            return 0.0;
         }
      } else {
         return 0.0;
      }
   }
}
