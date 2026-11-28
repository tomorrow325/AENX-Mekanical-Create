package io.github.langqi99.aenx_mekanical_create.client;

import io.github.langqi99.aenx_mekanical_create.registry.ModBlockEntities;
import io.github.langqi99.aenx_mekanical_create.registry.ModStress;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.EventBusSubscriber.Bus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers;

@EventBusSubscriber(
   modid = "aenx_mekanical_create",
   bus = Bus.MOD,
   value = {Dist.CLIENT}
)
public final class ClientRenderers {
   private ClientRenderers() {
   }

   @SubscribeEvent
   public static void registerRenderers(RegisterRenderers var0) {
      var0.registerBlockEntityRenderer(ModStress.stressPortType(), StressInterfaceRenderer::new);
      var0.registerBlockEntityRenderer((BlockEntityType)ModBlockEntities.SIMULATION_CHAMBER.get(), MachineShaftHubRenderer::new);
      var0.registerBlockEntityRenderer((BlockEntityType)ModBlockEntities.BASIC_MEKANICAL_FACTORY.get(), MachineShaftHubRenderer::new);
      var0.registerBlockEntityRenderer((BlockEntityType)ModBlockEntities.ADVANCED_MEKANICAL_FACTORY.get(), MachineShaftHubRenderer::new);
      var0.registerBlockEntityRenderer((BlockEntityType)ModBlockEntities.ELITE_MEKANICAL_FACTORY.get(), MachineShaftHubRenderer::new);
      var0.registerBlockEntityRenderer((BlockEntityType)ModBlockEntities.ULTIMATE_MEKANICAL_FACTORY.get(), MachineShaftHubRenderer::new);
      var0.registerBlockEntityRenderer((BlockEntityType)ModBlockEntities.FLUID_MEKANICAL_FACTORY.get(), MachineShaftHubRenderer::new);
   }
}
