package io.github.langqi99.mekanicalcreate.registry;

import io.github.langqi99.mekanicalcreate.MekanicalCreate;
import io.github.langqi99.mekanicalcreate.content.MekanicalFactoryCasingBlockEntity;
import io.github.langqi99.mekanicalcreate.content.MekanicalFactoryControllerBlockEntity;
import io.github.langqi99.mekanicalcreate.content.MekanicalFactoryPortBlockEntity;
import io.github.langqi99.mekanicalcreate.content.MekanicalFactoryUpgradeCoreBlockEntity;
import io.github.langqi99.mekanicalcreate.content.MekanicalStressInterfaceBlockEntity;
import io.github.langqi99.mekanicalcreate.content.SimulationChamberBlockEntity;
import mekanism.common.capabilities.Capabilities;
import mekanism.common.registration.impl.TileEntityTypeDeferredRegister;
import mekanism.common.registration.impl.TileEntityTypeRegistryObject;
import mekanism.common.tile.base.TileEntityMekanism;
import net.neoforged.bus.api.IEventBus;
import org.jetbrains.annotations.Nullable;

public final class ModBlockEntities {
    private static final TileEntityTypeDeferredRegister TYPES = new TileEntityTypeDeferredRegister(MekanicalCreate.MOD_ID);

    public static final TileEntityTypeRegistryObject<SimulationChamberBlockEntity> SIMULATION_CHAMBER = TYPES
            .mekBuilder(ModBlocks.SIMULATION_CHAMBER, SimulationChamberBlockEntity::new)
            .clientTicker(TileEntityMekanism::tickClient)
            .serverTicker(TileEntityMekanism::tickServer)
            .withSimple(Capabilities.CONFIG_CARD)
            .build();

    public static final TileEntityTypeRegistryObject<MekanicalFactoryControllerBlockEntity> FLUID_MEKANICAL_FACTORY = TYPES
            .mekBuilder(ModBlocks.FLUID_MEKANICAL_FACTORY, MekanicalFactoryControllerBlockEntity::new)
            .clientTicker(TileEntityMekanism::tickClient)
            .serverTicker(TileEntityMekanism::tickServer)
            .without(Capabilities.ITEM.block())
            .build();

    public static final TileEntityTypeRegistryObject<MekanicalFactoryCasingBlockEntity> MEKANICAL_FACTORY_CASING = TYPES
            .mekBuilder(ModBlocks.MEKANICAL_FACTORY_CASING, MekanicalFactoryCasingBlockEntity::new)
            .clientTicker(TileEntityMekanism::tickClient)
            .serverTicker(TileEntityMekanism::tickServer)
            .without(Capabilities.ITEM.block())
            .build();

    public static final TileEntityTypeRegistryObject<MekanicalFactoryPortBlockEntity> MEKANICAL_FACTORY_PORT = TYPES
            .mekBuilder(ModBlocks.MEKANICAL_FACTORY_PORT, MekanicalFactoryPortBlockEntity::new)
            .clientTicker(TileEntityMekanism::tickClient)
            .serverTicker(TileEntityMekanism::tickServer)
            .withSimple(Capabilities.CONFIGURABLE)
            .build();

    public static final TileEntityTypeRegistryObject<MekanicalStressInterfaceBlockEntity> MEKANICAL_FACTORY_STRESS_INTERFACE = TYPES
            .mekBuilder(ModBlocks.MEKANICAL_FACTORY_STRESS_INTERFACE, MekanicalStressInterfaceBlockEntity::new)
            .clientTicker(TileEntityMekanism::tickClient)
            .serverTicker(TileEntityMekanism::tickServer)
            .without(Capabilities.ITEM.block())
            .build();

    public static final TileEntityTypeRegistryObject<MekanicalFactoryUpgradeCoreBlockEntity> MEKANICAL_FACTORY_SPEED_CORE = TYPES
            .mekBuilder(ModBlocks.MEKANICAL_FACTORY_SPEED_CORE,
                    (pos, state) -> new MekanicalFactoryUpgradeCoreBlockEntity(
                            ModBlocks.MEKANICAL_FACTORY_SPEED_CORE, pos, state))
            .clientTicker(TileEntityMekanism::tickClient)
            .serverTicker(TileEntityMekanism::tickServer)
            .build();

    public static final TileEntityTypeRegistryObject<MekanicalFactoryUpgradeCoreBlockEntity> MEKANICAL_FACTORY_ENERGY_CORE = TYPES
            .mekBuilder(ModBlocks.MEKANICAL_FACTORY_ENERGY_CORE,
                    (pos, state) -> new MekanicalFactoryUpgradeCoreBlockEntity(
                            ModBlocks.MEKANICAL_FACTORY_ENERGY_CORE, pos, state))
            .clientTicker(TileEntityMekanism::tickClient)
            .serverTicker(TileEntityMekanism::tickServer)
            .build();

    public static final TileEntityTypeRegistryObject<MekanicalFactoryUpgradeCoreBlockEntity> MEKANICAL_FACTORY_FLUID_CORE = TYPES
            .mekBuilder(ModBlocks.MEKANICAL_FACTORY_FLUID_CORE,
                    (pos, state) -> new MekanicalFactoryUpgradeCoreBlockEntity(
                            ModBlocks.MEKANICAL_FACTORY_FLUID_CORE, pos, state))
            .clientTicker(TileEntityMekanism::tickClient)
            .serverTicker(TileEntityMekanism::tickServer)
            .build();

    public static final TileEntityTypeRegistryObject<MekanicalFactoryUpgradeCoreBlockEntity> MEKANICAL_FACTORY_CATALYST_CORE = TYPES
            .mekBuilder(ModBlocks.MEKANICAL_FACTORY_CATALYST_CORE,
                    (pos, state) -> new MekanicalFactoryUpgradeCoreBlockEntity(
                            ModBlocks.MEKANICAL_FACTORY_CATALYST_CORE, pos, state))
            .clientTicker(TileEntityMekanism::tickClient)
            .serverTicker(TileEntityMekanism::tickServer)
            .build();

    public static final TileEntityTypeRegistryObject<SimulationChamberBlockEntity> BASIC_MEKANICAL_FACTORY = TYPES
            .mekBuilder(ModBlocks.BASIC_MEKANICAL_FACTORY,
                    (pos, state) -> new SimulationChamberBlockEntity(ModBlocks.BASIC_MEKANICAL_FACTORY, pos, state))
            .clientTicker(TileEntityMekanism::tickClient)
            .serverTicker(TileEntityMekanism::tickServer)
            .withSimple(Capabilities.CONFIG_CARD)
            .build();

    public static final TileEntityTypeRegistryObject<SimulationChamberBlockEntity> ADVANCED_MEKANICAL_FACTORY = TYPES
            .mekBuilder(ModBlocks.ADVANCED_MEKANICAL_FACTORY,
                    (pos, state) -> new SimulationChamberBlockEntity(ModBlocks.ADVANCED_MEKANICAL_FACTORY, pos, state))
            .clientTicker(TileEntityMekanism::tickClient)
            .serverTicker(TileEntityMekanism::tickServer)
            .withSimple(Capabilities.CONFIG_CARD)
            .build();

    public static final TileEntityTypeRegistryObject<SimulationChamberBlockEntity> ELITE_MEKANICAL_FACTORY = TYPES
            .mekBuilder(ModBlocks.ELITE_MEKANICAL_FACTORY,
                    (pos, state) -> new SimulationChamberBlockEntity(ModBlocks.ELITE_MEKANICAL_FACTORY, pos, state))
            .clientTicker(TileEntityMekanism::tickClient)
            .serverTicker(TileEntityMekanism::tickServer)
            .withSimple(Capabilities.CONFIG_CARD)
            .build();

    public static final TileEntityTypeRegistryObject<SimulationChamberBlockEntity> ULTIMATE_MEKANICAL_FACTORY = TYPES
            .mekBuilder(ModBlocks.ULTIMATE_MEKANICAL_FACTORY,
                    (pos, state) -> new SimulationChamberBlockEntity(ModBlocks.ULTIMATE_MEKANICAL_FACTORY, pos, state))
            .clientTicker(TileEntityMekanism::tickClient)
            .serverTicker(TileEntityMekanism::tickServer)
            .withSimple(Capabilities.CONFIG_CARD)
            .build();

    @Nullable
    public static final TileEntityTypeRegistryObject<SimulationChamberBlockEntity> ABSOLUTE_MEKANICAL_FACTORY =
            ModBlocks.EXTRAS_LOADED ? TYPES.mekBuilder(ModBlocks.ABSOLUTE_MEKANICAL_FACTORY,
                    (pos, state) -> new SimulationChamberBlockEntity(
                            ModBlocks.ABSOLUTE_MEKANICAL_FACTORY, pos, state))
                    .clientTicker(TileEntityMekanism::tickClient)
                    .serverTicker(TileEntityMekanism::tickServer)
                    .withSimple(Capabilities.CONFIG_CARD)
                    .build() : null;

    @Nullable
    public static final TileEntityTypeRegistryObject<SimulationChamberBlockEntity> SUPREME_MEKANICAL_FACTORY =
            ModBlocks.EXTRAS_LOADED ? TYPES.mekBuilder(ModBlocks.SUPREME_MEKANICAL_FACTORY,
                    (pos, state) -> new SimulationChamberBlockEntity(
                            ModBlocks.SUPREME_MEKANICAL_FACTORY, pos, state))
                    .clientTicker(TileEntityMekanism::tickClient)
                    .serverTicker(TileEntityMekanism::tickServer)
                    .withSimple(Capabilities.CONFIG_CARD)
                    .build() : null;

    @Nullable
    public static final TileEntityTypeRegistryObject<SimulationChamberBlockEntity> COSMIC_MEKANICAL_FACTORY =
            ModBlocks.EXTRAS_LOADED ? TYPES.mekBuilder(ModBlocks.COSMIC_MEKANICAL_FACTORY,
                    (pos, state) -> new SimulationChamberBlockEntity(
                            ModBlocks.COSMIC_MEKANICAL_FACTORY, pos, state))
                    .clientTicker(TileEntityMekanism::tickClient)
                    .serverTicker(TileEntityMekanism::tickServer)
                    .withSimple(Capabilities.CONFIG_CARD)
                    .build() : null;

    @Nullable
    public static final TileEntityTypeRegistryObject<SimulationChamberBlockEntity> INFINITE_MEKANICAL_FACTORY =
            ModBlocks.EXTRAS_LOADED ? TYPES.mekBuilder(ModBlocks.INFINITE_MEKANICAL_FACTORY,
                    (pos, state) -> new SimulationChamberBlockEntity(
                            ModBlocks.INFINITE_MEKANICAL_FACTORY, pos, state))
                    .clientTicker(TileEntityMekanism::tickClient)
                    .serverTicker(TileEntityMekanism::tickServer)
                    .withSimple(Capabilities.CONFIG_CARD)
                    .build() : null;

    private ModBlockEntities() {
    }

    public static void register(IEventBus bus) {
        TYPES.register(bus);
    }
}
