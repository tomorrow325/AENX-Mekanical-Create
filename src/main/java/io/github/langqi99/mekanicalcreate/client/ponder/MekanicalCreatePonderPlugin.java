package io.github.langqi99.aenx_mekanical_create.client.ponder;

import io.github.langqi99.aenx_mekanical_create.registry.ModBlocks;
import mekanism.common.registries.MekanismBlocks;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.minecraft.resources.ResourceLocation;

public final class MekanicalCreatePonderPlugin implements PonderPlugin {
   private static final ResourceLocation TEMPLATE = ResourceLocation.fromNamespaceAndPath("create", "train_track/portal");

   public MekanicalCreatePonderPlugin() {
   }

   public String getModId() {
      return "aenx_mekanical_create";
   }

   public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> var1) {
      var1.forComponents(
            new ResourceLocation[]{
               ModBlocks.FLUID_MEKANICAL_FACTORY.getId(),
               ModBlocks.MEKANICAL_FACTORY_CASING.getId(),
               MekanismBlocks.STRUCTURAL_GLASS.getId(),
               ModBlocks.MEKANICAL_FACTORY_PORT.getId(),
               ModBlocks.MEKANICAL_FACTORY_SPEED_CORE.getId(),
               ModBlocks.MEKANICAL_FACTORY_ENERGY_CORE.getId(),
               ModBlocks.MEKANICAL_FACTORY_FLUID_CORE.getId(),
               ModBlocks.MEKANICAL_FACTORY_CATALYST_CORE.getId()
            }
         )
         .addStoryBoard(TEMPLATE, MekanicalFactoryPonderScene::build);
   }
}
