package io.github.langqi99.aenx_mekanical_create.registry;

import mekanism.common.item.block.ItemBlockTooltip;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.ItemLike;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
   private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, "aenx_mekanical_create");
   public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN_TAB = TABS.register(
      "main",
      () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.aenx_mekanical_create"))
            .icon(() -> ((ItemBlockTooltip)ModBlocks.SIMULATION_CHAMBER.asItem()).getDefaultInstance())
            .displayItems((var0, var1) -> {
               var1.accept(ModBlocks.SIMULATION_CHAMBER.asItem());
               var1.accept((ItemLike)ModStress.STRESS_PORT_ITEM.get());
               var1.accept(ModBlocks.FLUID_MEKANICAL_FACTORY.asItem());
               var1.accept(ModBlocks.MEKANICAL_FACTORY_CASING.asItem());
               var1.accept(ModBlocks.MEKANICAL_FACTORY_PORT.asItem());
               var1.accept(ModBlocks.MEKANICAL_FACTORY_SPEED_CORE.asItem());
               var1.accept(ModBlocks.MEKANICAL_FACTORY_ENERGY_CORE.asItem());
               var1.accept(ModBlocks.MEKANICAL_FACTORY_FLUID_CORE.asItem());
               var1.accept(ModBlocks.MEKANICAL_FACTORY_CATALYST_CORE.asItem());
               var1.accept(ModBlocks.BASIC_MEKANICAL_FACTORY.asItem());
               var1.accept(ModBlocks.ADVANCED_MEKANICAL_FACTORY.asItem());
               var1.accept(ModBlocks.ELITE_MEKANICAL_FACTORY.asItem());
               var1.accept(ModBlocks.ULTIMATE_MEKANICAL_FACTORY.asItem());
            })
            .build()
   );

   private ModItems() {
   }

   public static void register(IEventBus var0) {
      TABS.register(var0);
   }
}
