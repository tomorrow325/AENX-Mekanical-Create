package io.github.langqi99.aenx_mekanical_create.registry;

import io.github.langqi99.aenx_mekanical_create.content.MekanicalFactoryCasingBlockEntity;
import io.github.langqi99.aenx_mekanical_create.content.MekanicalFactoryControllerBlockEntity;
import io.github.langqi99.aenx_mekanical_create.content.MekanicalFactoryPortBlockEntity;
import io.github.langqi99.aenx_mekanical_create.content.MekanicalFactoryUpgradeCoreBlockEntity;
import io.github.langqi99.aenx_mekanical_create.content.SimulationChamberBlockEntity;
import mekanism.common.capabilities.Capabilities;
import mekanism.common.registration.impl.TileEntityTypeDeferredRegister;
import mekanism.common.registration.impl.TileEntityTypeRegistryObject;
import mekanism.common.tile.base.TileEntityMekanism;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.BlockCapability;

public final class ModBlockEntities {
   private static final TileEntityTypeDeferredRegister TYPES = new TileEntityTypeDeferredRegister("aenx_mekanical_create");
   public static final TileEntityTypeRegistryObject<SimulationChamberBlockEntity> SIMULATION_CHAMBER = TYPES.mekBuilder(
         ModBlocks.SIMULATION_CHAMBER, SimulationChamberBlockEntity::new
      )
      .clientTicker(TileEntityMekanism::tickClient)
      .serverTicker(TileEntityMekanism::tickServer)
      .withSimple(Capabilities.CONFIG_CARD)
      .build();
   public static final TileEntityTypeRegistryObject<MekanicalFactoryControllerBlockEntity> FLUID_MEKANICAL_FACTORY = TYPES.mekBuilder(
         ModBlocks.FLUID_MEKANICAL_FACTORY, MekanicalFactoryControllerBlockEntity::new
      )
      .clientTicker(TileEntityMekanism::tickClient)
      .serverTicker(TileEntityMekanism::tickServer)
      .without(new BlockCapability[]{Capabilities.ITEM.block()})
      .build();
   public static final TileEntityTypeRegistryObject<MekanicalFactoryCasingBlockEntity> MEKANICAL_FACTORY_CASING = TYPES.mekBuilder(
         ModBlocks.MEKANICAL_FACTORY_CASING, MekanicalFactoryCasingBlockEntity::new
      )
      .clientTicker(TileEntityMekanism::tickClient)
      .serverTicker(TileEntityMekanism::tickServer)
      .without(new BlockCapability[]{Capabilities.ITEM.block()})
      .build();
   public static final TileEntityTypeRegistryObject<MekanicalFactoryPortBlockEntity> MEKANICAL_FACTORY_PORT = TYPES.mekBuilder(
         ModBlocks.MEKANICAL_FACTORY_PORT, MekanicalFactoryPortBlockEntity::new
      )
      .clientTicker(TileEntityMekanism::tickClient)
      .serverTicker(TileEntityMekanism::tickServer)
      .withSimple(Capabilities.CONFIGURABLE)
      .build();
   public static final TileEntityTypeRegistryObject<MekanicalFactoryUpgradeCoreBlockEntity> MEKANICAL_FACTORY_SPEED_CORE = TYPES.mekBuilder(
         ModBlocks.MEKANICAL_FACTORY_SPEED_CORE, (var0, var1) -> new MekanicalFactoryUpgradeCoreBlockEntity(ModBlocks.MEKANICAL_FACTORY_SPEED_CORE, var0, var1)
      )
      .clientTicker(TileEntityMekanism::tickClient)
      .serverTicker(TileEntityMekanism::tickServer)
      .build();
   public static final TileEntityTypeRegistryObject<MekanicalFactoryUpgradeCoreBlockEntity> MEKANICAL_FACTORY_ENERGY_CORE = TYPES.mekBuilder(
         ModBlocks.MEKANICAL_FACTORY_ENERGY_CORE,
         (var0, var1) -> new MekanicalFactoryUpgradeCoreBlockEntity(ModBlocks.MEKANICAL_FACTORY_ENERGY_CORE, var0, var1)
      )
      .clientTicker(TileEntityMekanism::tickClient)
      .serverTicker(TileEntityMekanism::tickServer)
      .build();
   public static final TileEntityTypeRegistryObject<MekanicalFactoryUpgradeCoreBlockEntity> MEKANICAL_FACTORY_FLUID_CORE = TYPES.mekBuilder(
         ModBlocks.MEKANICAL_FACTORY_FLUID_CORE, (var0, var1) -> new MekanicalFactoryUpgradeCoreBlockEntity(ModBlocks.MEKANICAL_FACTORY_FLUID_CORE, var0, var1)
      )
      .clientTicker(TileEntityMekanism::tickClient)
      .serverTicker(TileEntityMekanism::tickServer)
      .build();
   public static final TileEntityTypeRegistryObject<MekanicalFactoryUpgradeCoreBlockEntity> MEKANICAL_FACTORY_CATALYST_CORE = TYPES.mekBuilder(
         ModBlocks.MEKANICAL_FACTORY_CATALYST_CORE,
         (var0, var1) -> new MekanicalFactoryUpgradeCoreBlockEntity(ModBlocks.MEKANICAL_FACTORY_CATALYST_CORE, var0, var1)
      )
      .clientTicker(TileEntityMekanism::tickClient)
      .serverTicker(TileEntityMekanism::tickServer)
      .build();
   public static final TileEntityTypeRegistryObject<SimulationChamberBlockEntity> BASIC_MEKANICAL_FACTORY = TYPES.mekBuilder(
         ModBlocks.BASIC_MEKANICAL_FACTORY, (var0, var1) -> new SimulationChamberBlockEntity(ModBlocks.BASIC_MEKANICAL_FACTORY, var0, var1)
      )
      .clientTicker(TileEntityMekanism::tickClient)
      .serverTicker(TileEntityMekanism::tickServer)
      .withSimple(Capabilities.CONFIG_CARD)
      .build();
   public static final TileEntityTypeRegistryObject<SimulationChamberBlockEntity> ADVANCED_MEKANICAL_FACTORY = TYPES.mekBuilder(
         ModBlocks.ADVANCED_MEKANICAL_FACTORY, (var0, var1) -> new SimulationChamberBlockEntity(ModBlocks.ADVANCED_MEKANICAL_FACTORY, var0, var1)
      )
      .clientTicker(TileEntityMekanism::tickClient)
      .serverTicker(TileEntityMekanism::tickServer)
      .withSimple(Capabilities.CONFIG_CARD)
      .build();
   public static final TileEntityTypeRegistryObject<SimulationChamberBlockEntity> ELITE_MEKANICAL_FACTORY = TYPES.mekBuilder(
         ModBlocks.ELITE_MEKANICAL_FACTORY, (var0, var1) -> new SimulationChamberBlockEntity(ModBlocks.ELITE_MEKANICAL_FACTORY, var0, var1)
      )
      .clientTicker(TileEntityMekanism::tickClient)
      .serverTicker(TileEntityMekanism::tickServer)
      .withSimple(Capabilities.CONFIG_CARD)
      .build();
   public static final TileEntityTypeRegistryObject<SimulationChamberBlockEntity> ULTIMATE_MEKANICAL_FACTORY = TYPES.mekBuilder(
         ModBlocks.ULTIMATE_MEKANICAL_FACTORY, (var0, var1) -> new SimulationChamberBlockEntity(ModBlocks.ULTIMATE_MEKANICAL_FACTORY, var0, var1)
      )
      .clientTicker(TileEntityMekanism::tickClient)
      .serverTicker(TileEntityMekanism::tickServer)
      .withSimple(Capabilities.CONFIG_CARD)
      .build();

   private ModBlockEntities() {
   }

   public static void register(IEventBus var0) {
      TYPES.register(var0);
   }
}
