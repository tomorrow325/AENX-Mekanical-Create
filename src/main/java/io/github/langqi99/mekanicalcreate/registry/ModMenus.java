package io.github.langqi99.aenx_mekanical_create.registry;

import io.github.langqi99.aenx_mekanical_create.content.MekanicalFactoryContainer;
import io.github.langqi99.aenx_mekanical_create.content.MekanicalFactoryControllerBlockEntity;
import io.github.langqi99.aenx_mekanical_create.content.MekanicalStressInterfaceMenu;
import io.github.langqi99.aenx_mekanical_create.content.SimulationChamberBlockEntity;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import mekanism.common.registration.impl.ContainerTypeDeferredRegister;
import mekanism.common.registration.impl.ContainerTypeRegistryObject;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMenus {
   private static final ContainerTypeDeferredRegister MENUS = new ContainerTypeDeferredRegister("aenx_mekanical_create");
   public static final ContainerTypeRegistryObject<MekanismTileContainer<SimulationChamberBlockEntity>> SIMULATION_CHAMBER = MENUS.custom(
         "simulation_chamber", SimulationChamberBlockEntity.class
      )
      .offset(0, 36)
      .build();
   public static final ContainerTypeRegistryObject<MekanicalFactoryContainer> FLUID_MEKANICAL_FACTORY = MENUS.register(
      "fluid_mekanical_factory", MekanicalFactoryControllerBlockEntity.class, MekanicalFactoryContainer::new
   );
   private static final DeferredRegister<MenuType<?>> PLAIN_MENUS = DeferredRegister.create(Registries.MENU, "aenx_mekanical_create");
   public static final DeferredHolder<MenuType<?>, MenuType<MekanicalStressInterfaceMenu>> STRESS_INTERFACE = PLAIN_MENUS.register(
      "stress_interface", () -> IMenuTypeExtension.create((var0, var1, var2) -> new MekanicalStressInterfaceMenu(var0, var1, var2))
   );

   private ModMenus() {
   }

   public static void register(IEventBus var0) {
      MENUS.register(var0);
      PLAIN_MENUS.register(var0);
   }
}
