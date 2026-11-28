package io.github.langqi99.aenx_mekanical_create.content;

import io.github.langqi99.aenx_mekanical_create.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

public final class MekanicalStressInterfaceMenu extends AbstractContainerMenu {
   private final Inventory playerInventory;
   private final BlockPos pos;
   private final ContainerLevelAccess access;
   private long demand;
   private long capacity;
   private float rpm;

   public MekanicalStressInterfaceMenu(int var1, Inventory var2, FactoryStressPortBlockEntity var3) {
      this(var1, var2, var3.getBlockPos(), ContainerLevelAccess.create(var3.getLevel(), var3.getBlockPos()));
   }

   public MekanicalStressInterfaceMenu(int var1, Inventory var2, FriendlyByteBuf var3) {
      this(var1, var2, var3.readBlockPos(), ContainerLevelAccess.NULL);
   }

   private MekanicalStressInterfaceMenu(int var1, Inventory var2, BlockPos var3, ContainerLevelAccess var4) {
      super((MenuType)ModMenus.STRESS_INTERFACE.get(), var1);
      this.playerInventory = var2;
      this.pos = var3;
      this.access = var4;
      this.addStressSlots();
   }

   private void addStressSlots() {
      this.addDataSlot(new DataSlot() {
         public int get() {
            FactoryStressPortBlockEntity var1 = MekanicalStressInterfaceMenu.this.tile();
            return var1 == null ? (int)MekanicalStressInterfaceMenu.this.rpm : (int)var1.getSpeed();
         }

         public void set(int var1) {
            MekanicalStressInterfaceMenu.this.rpm = (float)var1;
         }
      });
      this.addDataSlot(new DataSlot() {
         public int get() {
            return (int)Math.min(2147483647L, MekanicalStressInterfaceMenu.this.liveDemand());
         }

         public void set(int var1) {
            MekanicalStressInterfaceMenu.this.demand = (long)var1;
         }
      });
      this.addDataSlot(new DataSlot() {
         public int get() {
            return (int)Math.min(2147483647L, MekanicalStressInterfaceMenu.this.liveCapacity());
         }

         public void set(int var1) {
            MekanicalStressInterfaceMenu.this.capacity = (long)var1;
         }
      });
   }

   private long liveDemand() {
      FactoryStressPortBlockEntity var1 = this.tile();
      return var1 == null ? this.demand : var1.totalGroupDemand();
   }

   private long liveCapacity() {
      FactoryStressPortBlockEntity var1 = this.tile();
      return var1 == null ? this.capacity : var1.networkCapacity();
   }

   public long demand() {
      return this.demand;
   }

   public long capacity() {
      return this.capacity;
   }

   public float rpm() {
      FactoryStressPortBlockEntity var1 = this.tile();
      return var1 == null ? this.rpm : var1.getSpeed();
   }

   public BlockPos pos() {
      return this.pos;
   }

   public ItemStack quickMoveStack(Player var1, int var2) {
      return ItemStack.EMPTY;
   }

   public boolean stillValid(Player var1) {
      return stillValid(this.access, var1, var1.level().getBlockState(this.pos).getBlock());
   }

   public FactoryStressPortBlockEntity tile() {
      BlockEntity var2 = this.playerInventory.player.level().getBlockEntity(this.pos);
      return var2 instanceof FactoryStressPortBlockEntity ? (FactoryStressPortBlockEntity)var2 : null;
   }

   public BlockEntity blockEntity() {
      return this.playerInventory.player.level().getBlockEntity(this.pos);
   }
}
