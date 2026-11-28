package io.github.langqi99.aenx_mekanical_create.content;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import io.github.langqi99.aenx_mekanical_create.MekanicalConfig;
import io.github.langqi99.aenx_mekanical_create.registry.ModStress;
import java.util.ArrayDeque;
import java.util.HashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class FactoryStressPortBlockEntity extends KineticBlockEntity {
   public static final int MAX_GROUP_SIZE = 64;
   private static final int RECOMPUTE_INTERVAL = 5;
   private long demand;
   private long syncedCapacity;
   private int recomputeTimer;

   public FactoryStressPortBlockEntity(BlockPos var1, BlockState var2) {
      this(ModStress.stressPortType(), var1, var2);
   }

   public FactoryStressPortBlockEntity(BlockEntityType<?> var1, BlockPos var2, BlockState var3) {
      super(var1, var2, var3);
   }

   public boolean isSupplied() {
      return this.getSpeed() != 0.0F;
   }

   public long groupDemand() {
      return this.demand;
   }

   public long networkCapacity() {
      return this.hasNetwork() ? (long)this.getOrCreateNetwork().calculateCapacity() : 0L;
   }

   public int debugGroupMembers() {
      if (this.level == null) {
         return 0;
      } else {
         int var1 = 0;

         for (Direction var5 : Direction.values()) {
            BlockEntity var6 = this.level.getBlockEntity(this.worldPosition.relative(var5));
            if (var6 instanceof SimulationChamberBlockEntity || var6 instanceof MekanicalFactoryControllerBlockEntity) {
               var1++;
            }
         }

         return var1;
      }
   }

   public long totalGroupDemand() {
      return this.level != null && !this.level.isClientSide ? this.computeGroupDemand(this.level, false) : this.clientDemand();
   }

   public long clientDemand() {
      return this.demand;
   }

   public long clientCapacity() {
      return this.syncedCapacity;
   }

   public boolean isStarved() {
      return this.demand > 0L && this.networkCapacity() < this.demand;
   }

   public boolean isOverclocked() {
      return this.demand > 0L && this.networkCapacity() >= Math.round((double)this.demand * 1.5);
   }

   public float calculateStressApplied() {
      return this.demand <= 0L ? 0.0F : (float)this.demand;
   }

   protected void write(CompoundTag var1, Provider var2, boolean var3) {
      super.write(var1, var2, var3);
      var1.putLong("StressDemand", this.demand);
      var1.putLong("StressCapacity", this.syncedCapacity);
   }

   protected void read(CompoundTag var1, Provider var2, boolean var3) {
      super.read(var1, var2, var3);
      this.demand = var1.getLong("StressDemand");
      this.syncedCapacity = var1.getLong("StressCapacity");
   }

   public void serverTick() {
      Level var1 = this.getLevel();
      if (var1 != null && !var1.isClientSide) {
         if (--this.recomputeTimer <= 0) {
            this.recomputeTimer = 5;
            long var2 = MekanicalConfig.stressRequirementEnabled() ? this.computeGroupDemand(var1, true) : 0L;
            if (var2 != this.demand) {
               this.demand = var2;
               long var4 = this.networkCapacity();
               if (var4 != this.syncedCapacity) {
                  this.syncedCapacity = var4;
                  if (var1 != null && !var1.isClientSide) {
                     var1.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
                  }
               }

               this.networkDirty = true;
            }
         }
      }
   }

   private long computeGroupDemand(Level var1, boolean var2) {
      long var3 = 0L;
      HashSet var5 = new HashSet();
      ArrayDeque var6 = new ArrayDeque();
      var6.add(this.worldPosition);
      var5.add(this.worldPosition);
      int var7 = 0;

      while (!var6.isEmpty() && var7 < 64) {
         BlockPos var8 = (BlockPos)var6.poll();

         for (Direction var12 : Direction.values()) {
            BlockPos var13 = var8.relative(var12);
            if (var5.add(var13) && var1.isLoaded(var13)) {
               BlockEntity var14 = var1.getBlockEntity(var13);
               if (var14 instanceof SimulationChamberBlockEntity var15) {
                  var3 += var2 ? var15.activeStressSu() : var15.requiredStressSu();
                  var7++;
                  var6.add(var13);
               } else if (var14 instanceof MekanicalFactoryControllerBlockEntity var16) {
                  var3 += var16.requiredStressSu();
                  var7++;
                  var6.add(var13);
               } else if (var14 instanceof FactoryStressPortBlockEntity) {
                  var6.add(var13);
               }
            }
         }
      }

      return var3;
   }
}
