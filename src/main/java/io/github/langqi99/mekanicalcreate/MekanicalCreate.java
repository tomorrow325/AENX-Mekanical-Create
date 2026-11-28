package io.github.langqi99.mekanicalcreate;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.logging.LogUtils;
import io.github.langqi99.aenx_mekanical_create.content.CreateFamilyRecipeDiscovery;
import io.github.langqi99.aenx_mekanical_create.content.MekanicalFactoryMultiblockCache;
import io.github.langqi99.aenx_mekanical_create.content.MekanicalFactoryMultiblockData;
import io.github.langqi99.aenx_mekanical_create.content.MekanicalFactoryValidator;
import io.github.langqi99.aenx_mekanical_create.content.SimulationRecipeResolver;
import io.github.langqi99.aenx_mekanical_create.registry.ModBlockEntities;
import io.github.langqi99.aenx_mekanical_create.registry.ModBlocks;
import io.github.langqi99.aenx_mekanical_create.registry.ModItems;
import io.github.langqi99.aenx_mekanical_create.registry.ModMenus;
import io.github.langqi99.aenx_mekanical_create.registry.ModStress;
import mekanism.common.lib.multiblock.MultiblockManager;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig.Type;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import org.slf4j.Logger;

@Mod("aenx_mekanical_create")
public final class MekanicalCreate {
   public static final String MOD_ID = "aenx_mekanical_create";
   public static final Logger LOGGER = LogUtils.getLogger();
   public static final MultiblockManager<MekanicalFactoryMultiblockData> MEKANICAL_FACTORY_MANAGER = new MultiblockManager(
      "mekanicalFactory", MekanicalFactoryMultiblockCache::new, MekanicalFactoryValidator::new
   );

   public MekanicalCreate(IEventBus var1, ModContainer var2) {
      var2.registerConfig(Type.COMMON, MekanicalConfig.SPEC);
      ModBlocks.register(var1);
      ModBlockEntities.register(var1);
      ModMenus.register(var1);
      ModItems.register(var1);
      ModStress.register(var1);
      NeoForge.EVENT_BUS.addListener(this::onDatapackSync);
      NeoForge.EVENT_BUS.addListener(this::registerCommands);
   }

   private void onDatapackSync(OnDatapackSyncEvent var1) {
      if (var1.getPlayer() == null) {
         CreateFamilyRecipeDiscovery.clearCache();
         SimulationRecipeResolver.clearCache();
         SimulationRecipeResolver.prewarm(var1.getPlayerList().getServer().overworld());
      }
   }

   private void registerCommands(RegisterCommandsEvent var1) {
      var1.getDispatcher()
         .register((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("aenx_mekanical_create").then(Commands.literal("perf").executes(var0 -> {
            ((CommandSourceStack)var0.getSource()).sendSuccess(() -> Component.literal(SimulationRecipeResolver.diagnostics().compactSummary()), false);
            return 1;
         }))).then(((LiteralArgumentBuilder)Commands.literal("resetperf").requires(var0 -> var0.hasPermission(2))).executes(var0 -> {
            SimulationRecipeResolver.resetDiagnostics();
            ((CommandSourceStack)var0.getSource()).sendSuccess(() -> Component.literal("Mekanical Create recipe diagnostics reset."), false);
            return 1;
         })));
   }
}
