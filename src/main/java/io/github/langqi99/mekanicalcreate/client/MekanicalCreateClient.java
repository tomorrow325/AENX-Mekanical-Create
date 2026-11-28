package io.github.langqi99.aenx_mekanical_create.client;

import io.github.langqi99.aenx_mekanical_create.client.ponder.MekanicalCreatePonderPlugin;
import io.github.langqi99.aenx_mekanical_create.registry.ModMenus;
import net.createmod.ponder.foundation.PonderIndex;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@Mod(
   value = "aenx_mekanical_create",
   dist = {Dist.CLIENT}
)
public final class MekanicalCreateClient {
   public MekanicalCreateClient(IEventBus var1) {
      PonderIndex.addPlugin(new MekanicalCreatePonderPlugin());
      var1.addListener(this::registerScreens);
   }

   private void registerScreens(RegisterMenuScreensEvent var1) {
      var1.register((MenuType)ModMenus.STRESS_INTERFACE.get(), StressInterfaceScreen::new);
      var1.register((MenuType)ModMenus.SIMULATION_CHAMBER.get(), SimulationChamberScreen::new);
      var1.register((MenuType)ModMenus.FLUID_MEKANICAL_FACTORY.get(), FluidMekanicalFactoryScreen::new);
   }
}
