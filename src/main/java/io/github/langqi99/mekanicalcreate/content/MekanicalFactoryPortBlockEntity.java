package io.github.langqi99.aenx_mekanical_create.content;

import io.github.langqi99.aenx_mekanical_create.registry.ModBlocks;
import java.util.Collections;
import java.util.List;
import mekanism.api.IContentsListener;
import mekanism.common.attachments.containers.ContainerType;
import mekanism.common.capabilities.Capabilities;
import mekanism.common.capabilities.holder.energy.IEnergyContainerHolder;
import mekanism.common.capabilities.holder.fluid.IFluidTankHolder;
import mekanism.common.capabilities.holder.slot.IInventorySlotHolder;
import mekanism.common.integration.energy.EnergyCompatUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.BlockCapability;
import org.jetbrains.annotations.NotNull;

public final class MekanicalFactoryPortBlockEntity extends MekanicalFactoryBlockEntity {
   private static final List<BlockCapability<?, Direction>> PORT_CAPABILITIES = List.of(Capabilities.ITEM.block(), Capabilities.FLUID.block());

   public MekanicalFactoryPortBlockEntity(BlockPos var1, BlockState var2) {
      super(ModBlocks.MEKANICAL_FACTORY_PORT, var1, var2);
      this.delaySupplier = NO_DELAY;
   }

   @NotNull
   protected IFluidTankHolder getInitialFluidTanks(IContentsListener var1) {
      return var1x -> {
         return switch (this.getMode()) {
            case CATALYST, ENERGY -> Collections.emptyList();
            case INPUT -> ((MekanicalFactoryMultiblockData)this.getMultiblock()).getInputFluidTanks();
            case OUTPUT -> ((MekanicalFactoryMultiblockData)this.getMultiblock()).getOutputFluidTanks();
         };
      };
   }

   @NotNull
   protected IEnergyContainerHolder getInitialEnergyContainers(IContentsListener var1) {
      return var1x -> this.getMode() == MekanicalFactoryPortMode.ENERGY
            ? ((MekanicalFactoryMultiblockData)this.getMultiblock()).getEnergyContainers(var1x)
            : Collections.emptyList();
   }

   @NotNull
   protected IInventorySlotHolder getInitialInventory(IContentsListener var1) {
      return var1x -> {
         return switch (this.getMode()) {
            case CATALYST -> ((MekanicalFactoryMultiblockData)this.getMultiblock()).getCatalystSlotsForPort();
            case INPUT -> ((MekanicalFactoryMultiblockData)this.getMultiblock()).getInputSlotsForPort();
            case OUTPUT -> ((MekanicalFactoryMultiblockData)this.getMultiblock()).getOutputSlotsForPort();
            case ENERGY -> Collections.emptyList();
         };
      };
   }

   public boolean persists(ContainerType<?, ?, ?> var1) {
      return var1 != ContainerType.FLUID && var1 != ContainerType.ENERGY ? super.persists(var1) : false;
   }

   public int getRedstoneLevel() {
      return ((MekanicalFactoryMultiblockData)this.getMultiblock()).getCurrentRedstoneLevel();
   }

   public MekanicalFactoryPortMode getMode() {
      BlockState var1 = this.getBlockState();
      return var1.hasProperty(BlockMekanicalFactoryPort.MODE)
         ? (MekanicalFactoryPortMode)var1.getValue(BlockMekanicalFactoryPort.MODE)
         : MekanicalFactoryPortMode.INPUT;
   }

   private void setMode(MekanicalFactoryPortMode var1) {
      if (this.level != null && var1 != this.getMode()) {
         this.level.setBlockAndUpdate(this.worldPosition, (BlockState)this.getBlockState().setValue(BlockMekanicalFactoryPort.MODE, var1));
         this.invalidateCapabilitiesAll(PORT_CAPABILITIES);
         this.invalidateCapabilitiesAll(EnergyCompatUtils.getLoadedEnergyCapabilities());
      }
   }

   public InteractionResult onRightClick(Player var1) {
      if (!this.isRemote()) {
         var1.displayClientMessage(Component.translatable("message.aenx_mekanical_create.port_mode", new Object[]{this.getMode().getTextComponent()}), true);
      }

      return InteractionResult.SUCCESS;
   }

   public InteractionResult onSneakRightClick(Player var1) {
      if (!this.isRemote()) {
         MekanicalFactoryPortMode var2 = this.getMode().next();
         this.setMode(var2);
         var1.displayClientMessage(Component.translatable("message.aenx_mekanical_create.port_mode_changed", new Object[]{var2.getTextComponent()}), true);
      }

      return InteractionResult.SUCCESS;
   }
}
