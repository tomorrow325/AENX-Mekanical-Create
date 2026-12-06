package io.github.langqi99.mekanicalcreate.registry;

import io.github.langqi99.mekanicalcreate.MekanicalCreate;
import io.github.langqi99.mekanicalcreate.ModLang;
import io.github.langqi99.mekanicalcreate.content.BlockMekanicalFactoryController;
import io.github.langqi99.mekanicalcreate.content.BlockMekanicalFactoryPort;
import io.github.langqi99.mekanicalcreate.content.MekanicalFactoryCasingBlockEntity;
import io.github.langqi99.mekanicalcreate.content.MekanicalFactoryControllerBlockEntity;
import io.github.langqi99.mekanicalcreate.content.MekanicalFactoryPortBlockEntity;
import io.github.langqi99.mekanicalcreate.content.MekanicalFactoryUpgradeCoreBlockEntity;
import io.github.langqi99.mekanicalcreate.content.BlockMekanicalMachine;
import io.github.langqi99.mekanicalcreate.content.BlockMekanicalStressInterface;
import io.github.langqi99.mekanicalcreate.content.MekanicalStressInterfaceBlockEntity;
import io.github.langqi99.mekanicalcreate.content.MekanicalFactoryTier;
import io.github.langqi99.mekanicalcreate.content.ExtraTierBridge;
import io.github.langqi99.mekanicalcreate.content.StressSocketState;
import io.github.langqi99.mekanicalcreate.content.SimulationChamberBlockEntity;
import io.github.langqi99.mekanicalcreate.content.ModBlockShapes;
import mekanism.common.attachments.component.AttachedEjector;
import mekanism.common.attachments.component.AttachedSideConfig;
import mekanism.common.attachments.containers.ContainerType;
import mekanism.common.attachments.containers.item.ItemSlotsBuilder;
import mekanism.common.block.attribute.Attribute;
import mekanism.common.block.attribute.AttributeTier;
import mekanism.common.block.attribute.AttributeStateFacing;
import mekanism.common.block.attribute.AttributeUpgradeable;
import mekanism.common.block.attribute.AttributeUpgradeSupport;
import mekanism.common.block.attribute.Attributes;
import mekanism.common.block.prefab.BlockBasicMultiblock;
import mekanism.common.block.prefab.BlockTile;
import mekanism.common.content.blocktype.BlockTypeTile;
import mekanism.common.content.blocktype.BlockTypeTile.BlockTileBuilder;
import mekanism.common.content.blocktype.Machine;
import mekanism.common.content.blocktype.Machine.MachineBuilder;
import mekanism.common.item.block.ItemBlockTooltip;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.registration.impl.BlockDeferredRegister;
import mekanism.common.registration.impl.BlockRegistryObject;
import mekanism.common.registration.impl.TileEntityTypeRegistryObject;
import mekanism.common.registration.impl.ItemRegistryObject;
import mekanism.common.registries.MekanismDataComponents;
import mekanism.common.registries.MekanismSounds;
import mekanism.common.tier.FactoryTier;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

public final class ModBlocks {
    private static final BlockDeferredRegister BLOCKS = new BlockDeferredRegister(MekanicalCreate.MOD_ID);
    public static final boolean EXTRAS_LOADED = ModList.get().isLoaded("mekanism_extras");

    public static final Machine<SimulationChamberBlockEntity> SIMULATION_CHAMBER_TYPE = MachineBuilder
            .createMachine(() -> ModBlockEntities.SIMULATION_CHAMBER, ModLang.DESCRIPTION_SIMULATION_CHAMBER)
            .withGui(() -> ModMenus.SIMULATION_CHAMBER)
            .withSound(MekanismSounds.ENRICHMENT_CHAMBER)
            .withEnergyConfig(() -> SimulationChamberBlockEntity.getBaseEnergyUsage(),
                    () -> SimulationChamberBlockEntity.getBaseEnergyCapacity(MekanicalFactoryTier.SIMULATION))
            .with(AttributeUpgradeSupport.DEFAULT_MACHINE_UPGRADES, MekanicalFactoryTier.SIMULATION,
                    new StressSocketState(),
                    new AttributeUpgradeable(() -> ModBlocks.BASIC_MEKANICAL_FACTORY))
            .withSideConfig(TransmissionType.ITEM, TransmissionType.ENERGY)
            .withCustomShape(ModBlockShapes.SIMULATION_CHAMBER)
            .build();

    public static final BlockRegistryObject<
            BlockTile<SimulationChamberBlockEntity, Machine<SimulationChamberBlockEntity>>,
            ItemBlockTooltip<BlockTile<SimulationChamberBlockEntity, Machine<SimulationChamberBlockEntity>>>> SIMULATION_CHAMBER =
            BLOCKS.register("simulation_chamber",
                    () -> (BlockTile<SimulationChamberBlockEntity, Machine<SimulationChamberBlockEntity>>) new BlockMekanicalMachine<>(SIMULATION_CHAMBER_TYPE, properties -> properties.mapColor(MapColor.METAL)),
                    (block, properties) -> new ItemBlockTooltip<>(block, true, properties
                            .component(MekanismDataComponents.EJECTOR, AttachedEjector.DEFAULT)
                            .component(MekanismDataComponents.SIDE_CONFIG, AttachedSideConfig.EXTRA_MACHINE)))
                    .forItemHolder(holder -> addItemAttachments(holder));

    public static final BlockTypeTile<MekanicalFactoryControllerBlockEntity> FLUID_MEKANICAL_FACTORY_TYPE =
            BlockTileBuilder
            .createBlock(() -> ModBlockEntities.FLUID_MEKANICAL_FACTORY,
                    ModLang.DESCRIPTION_FLUID_MEKANICAL_FACTORY)
            .withGui(() -> ModMenus.FLUID_MEKANICAL_FACTORY)
            .withSound(MekanismSounds.ENRICHMENT_CHAMBER)
            .with(Attributes.INVENTORY, Attributes.ACTIVE, new AttributeStateFacing())
            .externalMultiblock()
            .build();

    public static final BlockRegistryObject<
            BlockBasicMultiblock<MekanicalFactoryControllerBlockEntity>,
            ItemBlockTooltip<BlockBasicMultiblock<MekanicalFactoryControllerBlockEntity>>> FLUID_MEKANICAL_FACTORY =
            BLOCKS.register("fluid_mekanical_factory",
                    () -> new BlockMekanicalFactoryController(FLUID_MEKANICAL_FACTORY_TYPE),
                    (block, properties) -> new ItemBlockTooltip<>(block, true, properties));

    public static final BlockTypeTile<MekanicalFactoryCasingBlockEntity> MEKANICAL_FACTORY_CASING_TYPE =
            BlockTileBuilder
                    .createBlock(() -> ModBlockEntities.MEKANICAL_FACTORY_CASING,
                            ModLang.DESCRIPTION_MEKANICAL_FACTORY_CASING)
                    .externalMultiblock()
                    .build();

    public static final BlockRegistryObject<
            BlockBasicMultiblock<MekanicalFactoryCasingBlockEntity>,
            ItemBlockTooltip<BlockBasicMultiblock<MekanicalFactoryCasingBlockEntity>>> MEKANICAL_FACTORY_CASING =
            BLOCKS.register("mekanical_factory_casing",
                    () -> new BlockBasicMultiblock<>(MEKANICAL_FACTORY_CASING_TYPE,
                            properties -> properties.mapColor(MapColor.METAL)),
                    (block, properties) -> new ItemBlockTooltip<>(block, true, properties));

    public static final BlockTypeTile<MekanicalFactoryPortBlockEntity> MEKANICAL_FACTORY_PORT_TYPE =
            BlockTileBuilder
                    .createBlock(() -> ModBlockEntities.MEKANICAL_FACTORY_PORT,
                            ModLang.DESCRIPTION_MEKANICAL_FACTORY_PORT)
                    .with(Attributes.INVENTORY, Attributes.COMPARATOR)
                    .externalMultiblock()
                    .build();

    public static final BlockRegistryObject<
            BlockMekanicalFactoryPort,
            ItemBlockTooltip<BlockMekanicalFactoryPort>> MEKANICAL_FACTORY_PORT =
            BLOCKS.register("mekanical_factory_port",
                    () -> new BlockMekanicalFactoryPort(MEKANICAL_FACTORY_PORT_TYPE,
                            properties -> properties.mapColor(MapColor.METAL)),
                    (block, properties) -> new ItemBlockTooltip<>(block, true, properties));

    public static final BlockTypeTile<MekanicalStressInterfaceBlockEntity> MEKANICAL_FACTORY_STRESS_INTERFACE_TYPE =
            BlockTileBuilder
                    .createBlock(() -> ModBlockEntities.MEKANICAL_FACTORY_STRESS_INTERFACE,
                            ModLang.DESCRIPTION_MEKANICAL_FACTORY_STRESS_INTERFACE)
                    .with(new AttributeStateFacing())
                    .externalMultiblock()
                    .build();

    public static final BlockRegistryObject<
            BlockMekanicalStressInterface,
            ItemBlockTooltip<BlockMekanicalStressInterface>> MEKANICAL_FACTORY_STRESS_INTERFACE =
            BLOCKS.register("mekanical_factory_stress_interface",
                    () -> new BlockMekanicalStressInterface(MEKANICAL_FACTORY_STRESS_INTERFACE_TYPE),
                    (block, properties) -> new ItemBlockTooltip<>(block, true, properties));

    public static final BlockTypeTile<MekanicalFactoryUpgradeCoreBlockEntity> MEKANICAL_FACTORY_SPEED_CORE_TYPE =
            BlockTileBuilder
                    .createBlock(() -> ModBlockEntities.MEKANICAL_FACTORY_SPEED_CORE,
                            ModLang.DESCRIPTION_MEKANICAL_FACTORY_SPEED_CORE)
                    .internalMultiblock()
                    .build();

    public static final BlockRegistryObject<
            BlockTile<MekanicalFactoryUpgradeCoreBlockEntity, BlockTypeTile<MekanicalFactoryUpgradeCoreBlockEntity>>,
            ItemBlockTooltip<BlockTile<MekanicalFactoryUpgradeCoreBlockEntity, BlockTypeTile<MekanicalFactoryUpgradeCoreBlockEntity>>>> MEKANICAL_FACTORY_SPEED_CORE =
            BLOCKS.register("mekanical_factory_speed_core",
                    () -> new BlockTile<>(MEKANICAL_FACTORY_SPEED_CORE_TYPE,
                            properties -> properties.mapColor(MapColor.METAL)),
                    (block, properties) -> new ItemBlockTooltip<>(block, true, properties));

    public static final BlockTypeTile<MekanicalFactoryUpgradeCoreBlockEntity> MEKANICAL_FACTORY_ENERGY_CORE_TYPE =
            BlockTileBuilder
                    .createBlock(() -> ModBlockEntities.MEKANICAL_FACTORY_ENERGY_CORE,
                            ModLang.DESCRIPTION_MEKANICAL_FACTORY_ENERGY_CORE)
                    .internalMultiblock()
                    .build();

    public static final BlockRegistryObject<
            BlockTile<MekanicalFactoryUpgradeCoreBlockEntity, BlockTypeTile<MekanicalFactoryUpgradeCoreBlockEntity>>,
            ItemBlockTooltip<BlockTile<MekanicalFactoryUpgradeCoreBlockEntity, BlockTypeTile<MekanicalFactoryUpgradeCoreBlockEntity>>>> MEKANICAL_FACTORY_ENERGY_CORE =
            BLOCKS.register("mekanical_factory_energy_core",
                    () -> new BlockTile<>(MEKANICAL_FACTORY_ENERGY_CORE_TYPE,
                            properties -> properties.mapColor(MapColor.METAL)),
                    (block, properties) -> new ItemBlockTooltip<>(block, true, properties));

    public static final BlockTypeTile<MekanicalFactoryUpgradeCoreBlockEntity> MEKANICAL_FACTORY_FLUID_CORE_TYPE =
            BlockTileBuilder
                    .createBlock(() -> ModBlockEntities.MEKANICAL_FACTORY_FLUID_CORE,
                            ModLang.DESCRIPTION_MEKANICAL_FACTORY_FLUID_CORE)
                    .internalMultiblock()
                    .build();

    public static final BlockRegistryObject<
            BlockTile<MekanicalFactoryUpgradeCoreBlockEntity, BlockTypeTile<MekanicalFactoryUpgradeCoreBlockEntity>>,
            ItemBlockTooltip<BlockTile<MekanicalFactoryUpgradeCoreBlockEntity, BlockTypeTile<MekanicalFactoryUpgradeCoreBlockEntity>>>> MEKANICAL_FACTORY_FLUID_CORE =
            BLOCKS.register("mekanical_factory_fluid_core",
                    () -> new BlockTile<>(MEKANICAL_FACTORY_FLUID_CORE_TYPE,
                            properties -> properties.mapColor(MapColor.METAL)),
                    (block, properties) -> new ItemBlockTooltip<>(block, true, properties));

    public static final BlockTypeTile<MekanicalFactoryUpgradeCoreBlockEntity> MEKANICAL_FACTORY_CATALYST_CORE_TYPE =
            BlockTileBuilder
                    .createBlock(() -> ModBlockEntities.MEKANICAL_FACTORY_CATALYST_CORE,
                            ModLang.DESCRIPTION_MEKANICAL_FACTORY_CATALYST_CORE)
                    .internalMultiblock()
                    .build();

    public static final BlockRegistryObject<
            BlockTile<MekanicalFactoryUpgradeCoreBlockEntity, BlockTypeTile<MekanicalFactoryUpgradeCoreBlockEntity>>,
            ItemBlockTooltip<BlockTile<MekanicalFactoryUpgradeCoreBlockEntity, BlockTypeTile<MekanicalFactoryUpgradeCoreBlockEntity>>>> MEKANICAL_FACTORY_CATALYST_CORE =
            BLOCKS.register("mekanical_factory_catalyst_core",
                    () -> new BlockTile<>(MEKANICAL_FACTORY_CATALYST_CORE_TYPE,
                            properties -> properties.mapColor(MapColor.METAL)),
                    (block, properties) -> new ItemBlockTooltip<>(block, true, properties));

    public static final Machine<SimulationChamberBlockEntity> BASIC_MEKANICAL_FACTORY_TYPE = MachineBuilder
            .createMachine(() -> ModBlockEntities.BASIC_MEKANICAL_FACTORY, ModLang.DESCRIPTION_SIMULATION_CHAMBER)
            .withGui(() -> ModMenus.SIMULATION_CHAMBER)
            .withSound(MekanismSounds.ENRICHMENT_CHAMBER)
            .withEnergyConfig(() -> SimulationChamberBlockEntity.getBaseEnergyUsage(),
                    () -> SimulationChamberBlockEntity.getBaseEnergyCapacity(MekanicalFactoryTier.BASIC))
            .with(AttributeUpgradeSupport.DEFAULT_MACHINE_UPGRADES, new AttributeTier<>(FactoryTier.BASIC),
                    MekanicalFactoryTier.BASIC, new StressSocketState(),
                    new AttributeUpgradeable(() -> ModBlocks.ADVANCED_MEKANICAL_FACTORY))
            .withSideConfig(TransmissionType.ITEM, TransmissionType.ENERGY)
            .withCustomShape(ModBlockShapes.SIMULATION_CHAMBER)
            .build();

    public static final BlockRegistryObject<
            BlockTile<SimulationChamberBlockEntity, Machine<SimulationChamberBlockEntity>>,
            ItemBlockTooltip<BlockTile<SimulationChamberBlockEntity, Machine<SimulationChamberBlockEntity>>>> BASIC_MEKANICAL_FACTORY =
            BLOCKS.register("basic_mekanical_factory",
                    () -> (BlockTile<SimulationChamberBlockEntity, Machine<SimulationChamberBlockEntity>>) new BlockMekanicalMachine<>(BASIC_MEKANICAL_FACTORY_TYPE, properties -> properties.mapColor(MapColor.METAL)),
                    (block, properties) -> new ItemBlockTooltip<>(block, true, properties
                            .component(MekanismDataComponents.EJECTOR, AttachedEjector.DEFAULT)
                            .component(MekanismDataComponents.SIDE_CONFIG, AttachedSideConfig.EXTRA_MACHINE)))
                    .forItemHolder(holder -> addItemAttachments(holder));

    public static final Machine<SimulationChamberBlockEntity> ADVANCED_MEKANICAL_FACTORY_TYPE = MachineBuilder
            .createMachine(() -> ModBlockEntities.ADVANCED_MEKANICAL_FACTORY, ModLang.DESCRIPTION_SIMULATION_CHAMBER)
            .withGui(() -> ModMenus.SIMULATION_CHAMBER)
            .withSound(MekanismSounds.ENRICHMENT_CHAMBER)
            .withEnergyConfig(() -> SimulationChamberBlockEntity.getBaseEnergyUsage(),
                    () -> SimulationChamberBlockEntity.getBaseEnergyCapacity(MekanicalFactoryTier.ADVANCED))
            .with(AttributeUpgradeSupport.DEFAULT_MACHINE_UPGRADES, new AttributeTier<>(FactoryTier.ADVANCED),
                    MekanicalFactoryTier.ADVANCED, new StressSocketState(),
                    new AttributeUpgradeable(() -> ModBlocks.ELITE_MEKANICAL_FACTORY))
            .withSideConfig(TransmissionType.ITEM, TransmissionType.ENERGY)
            .withCustomShape(ModBlockShapes.SIMULATION_CHAMBER)
            .build();

    public static final BlockRegistryObject<
            BlockTile<SimulationChamberBlockEntity, Machine<SimulationChamberBlockEntity>>,
            ItemBlockTooltip<BlockTile<SimulationChamberBlockEntity, Machine<SimulationChamberBlockEntity>>>> ADVANCED_MEKANICAL_FACTORY =
            BLOCKS.register("advanced_mekanical_factory",
                    () -> (BlockTile<SimulationChamberBlockEntity, Machine<SimulationChamberBlockEntity>>) new BlockMekanicalMachine<>(ADVANCED_MEKANICAL_FACTORY_TYPE, properties -> properties.mapColor(MapColor.METAL)),
                    (block, properties) -> new ItemBlockTooltip<>(block, true, properties
                            .component(MekanismDataComponents.EJECTOR, AttachedEjector.DEFAULT)
                            .component(MekanismDataComponents.SIDE_CONFIG, AttachedSideConfig.EXTRA_MACHINE)))
                    .forItemHolder(holder -> addItemAttachments(holder));

    public static final Machine<SimulationChamberBlockEntity> ELITE_MEKANICAL_FACTORY_TYPE = MachineBuilder
            .createMachine(() -> ModBlockEntities.ELITE_MEKANICAL_FACTORY, ModLang.DESCRIPTION_SIMULATION_CHAMBER)
            .withGui(() -> ModMenus.SIMULATION_CHAMBER)
            .withSound(MekanismSounds.ENRICHMENT_CHAMBER)
            .withEnergyConfig(() -> SimulationChamberBlockEntity.getBaseEnergyUsage(),
                    () -> SimulationChamberBlockEntity.getBaseEnergyCapacity(MekanicalFactoryTier.ELITE))
            .with(AttributeUpgradeSupport.DEFAULT_MACHINE_UPGRADES, new AttributeTier<>(FactoryTier.ELITE),
                    MekanicalFactoryTier.ELITE, new StressSocketState(),
                    new AttributeUpgradeable(() -> ModBlocks.ULTIMATE_MEKANICAL_FACTORY))
            .withSideConfig(TransmissionType.ITEM, TransmissionType.ENERGY)
            .withCustomShape(ModBlockShapes.SIMULATION_CHAMBER)
            .build();

    public static final BlockRegistryObject<
            BlockTile<SimulationChamberBlockEntity, Machine<SimulationChamberBlockEntity>>,
            ItemBlockTooltip<BlockTile<SimulationChamberBlockEntity, Machine<SimulationChamberBlockEntity>>>> ELITE_MEKANICAL_FACTORY =
            BLOCKS.register("elite_mekanical_factory",
                    () -> (BlockTile<SimulationChamberBlockEntity, Machine<SimulationChamberBlockEntity>>) new BlockMekanicalMachine<>(ELITE_MEKANICAL_FACTORY_TYPE, properties -> properties.mapColor(MapColor.METAL)),
                    (block, properties) -> new ItemBlockTooltip<>(block, true, properties
                            .component(MekanismDataComponents.EJECTOR, AttachedEjector.DEFAULT)
                            .component(MekanismDataComponents.SIDE_CONFIG, AttachedSideConfig.EXTRA_MACHINE)))
                    .forItemHolder(holder -> addItemAttachments(holder));

    public static final Machine<SimulationChamberBlockEntity> ULTIMATE_MEKANICAL_FACTORY_TYPE = MachineBuilder
            .createMachine(() -> ModBlockEntities.ULTIMATE_MEKANICAL_FACTORY, ModLang.DESCRIPTION_SIMULATION_CHAMBER)
            .withGui(() -> ModMenus.SIMULATION_CHAMBER)
            .withSound(MekanismSounds.ENRICHMENT_CHAMBER)
            .withEnergyConfig(() -> SimulationChamberBlockEntity.getBaseEnergyUsage(),
                    () -> SimulationChamberBlockEntity.getBaseEnergyCapacity(MekanicalFactoryTier.ULTIMATE))
            .with(AttributeUpgradeSupport.DEFAULT_MACHINE_UPGRADES, new AttributeTier<>(FactoryTier.ULTIMATE),
                    MekanicalFactoryTier.ULTIMATE, new StressSocketState())
            .with(ultimateExtrasAttributes())
            .withSideConfig(TransmissionType.ITEM, TransmissionType.ENERGY)
            .withCustomShape(ModBlockShapes.SIMULATION_CHAMBER)
            .build();

    public static final BlockRegistryObject<
            BlockTile<SimulationChamberBlockEntity, Machine<SimulationChamberBlockEntity>>,
            ItemBlockTooltip<BlockTile<SimulationChamberBlockEntity, Machine<SimulationChamberBlockEntity>>>> ULTIMATE_MEKANICAL_FACTORY =
            BLOCKS.register("ultimate_mekanical_factory",
                    () -> (BlockTile<SimulationChamberBlockEntity, Machine<SimulationChamberBlockEntity>>) new BlockMekanicalMachine<>(ULTIMATE_MEKANICAL_FACTORY_TYPE, properties -> properties.mapColor(MapColor.METAL)),
                    (block, properties) -> new ItemBlockTooltip<>(block, true, properties
                            .component(MekanismDataComponents.EJECTOR, AttachedEjector.DEFAULT)
                            .component(MekanismDataComponents.SIDE_CONFIG, AttachedSideConfig.EXTRA_MACHINE)))
                    .forItemHolder(holder -> addItemAttachments(holder));

    @Nullable
    public static final Machine<SimulationChamberBlockEntity> ABSOLUTE_MEKANICAL_FACTORY_TYPE = EXTRAS_LOADED
            ? createExtrasFactoryType(() -> ModBlockEntities.ABSOLUTE_MEKANICAL_FACTORY,
                    MekanicalFactoryTier.ABSOLUTE, () -> ModBlocks.SUPREME_MEKANICAL_FACTORY)
            : null;

    @Nullable
    public static final BlockRegistryObject<
            BlockTile<SimulationChamberBlockEntity, Machine<SimulationChamberBlockEntity>>,
            ItemBlockTooltip<BlockTile<SimulationChamberBlockEntity, Machine<SimulationChamberBlockEntity>>>> ABSOLUTE_MEKANICAL_FACTORY =
            EXTRAS_LOADED ? registerExtrasFactory("absolute_mekanical_factory",
                    ABSOLUTE_MEKANICAL_FACTORY_TYPE) : null;

    @Nullable
    public static final Machine<SimulationChamberBlockEntity> SUPREME_MEKANICAL_FACTORY_TYPE = EXTRAS_LOADED
            ? createExtrasFactoryType(() -> ModBlockEntities.SUPREME_MEKANICAL_FACTORY,
                    MekanicalFactoryTier.SUPREME, () -> ModBlocks.COSMIC_MEKANICAL_FACTORY)
            : null;

    @Nullable
    public static final BlockRegistryObject<
            BlockTile<SimulationChamberBlockEntity, Machine<SimulationChamberBlockEntity>>,
            ItemBlockTooltip<BlockTile<SimulationChamberBlockEntity, Machine<SimulationChamberBlockEntity>>>> SUPREME_MEKANICAL_FACTORY =
            EXTRAS_LOADED ? registerExtrasFactory("supreme_mekanical_factory",
                    SUPREME_MEKANICAL_FACTORY_TYPE) : null;

    @Nullable
    public static final Machine<SimulationChamberBlockEntity> COSMIC_MEKANICAL_FACTORY_TYPE = EXTRAS_LOADED
            ? createExtrasFactoryType(() -> ModBlockEntities.COSMIC_MEKANICAL_FACTORY,
                    MekanicalFactoryTier.COSMIC, () -> ModBlocks.INFINITE_MEKANICAL_FACTORY)
            : null;

    @Nullable
    public static final BlockRegistryObject<
            BlockTile<SimulationChamberBlockEntity, Machine<SimulationChamberBlockEntity>>,
            ItemBlockTooltip<BlockTile<SimulationChamberBlockEntity, Machine<SimulationChamberBlockEntity>>>> COSMIC_MEKANICAL_FACTORY =
            EXTRAS_LOADED ? registerExtrasFactory("cosmic_mekanical_factory",
                    COSMIC_MEKANICAL_FACTORY_TYPE) : null;

    @Nullable
    public static final Machine<SimulationChamberBlockEntity> INFINITE_MEKANICAL_FACTORY_TYPE = EXTRAS_LOADED
            ? createExtrasFactoryType(() -> ModBlockEntities.INFINITE_MEKANICAL_FACTORY,
                    MekanicalFactoryTier.INFINITE, null)
            : null;

    @Nullable
    public static final BlockRegistryObject<
            BlockTile<SimulationChamberBlockEntity, Machine<SimulationChamberBlockEntity>>,
            ItemBlockTooltip<BlockTile<SimulationChamberBlockEntity, Machine<SimulationChamberBlockEntity>>>> INFINITE_MEKANICAL_FACTORY =
            EXTRAS_LOADED ? registerExtrasFactory("infinite_mekanical_factory",
                    INFINITE_MEKANICAL_FACTORY_TYPE) : null;

    private static Machine<SimulationChamberBlockEntity> createExtrasFactoryType(
            Supplier<TileEntityTypeRegistryObject<SimulationChamberBlockEntity>> blockEntity,
            MekanicalFactoryTier tier,
            @Nullable Supplier<BlockRegistryObject<?, ?>> nextBlock) {
        return MachineBuilder.createMachine(blockEntity, ModLang.DESCRIPTION_SIMULATION_CHAMBER)
                .withGui(() -> ModMenus.SIMULATION_CHAMBER)
                .withSound(MekanismSounds.ENRICHMENT_CHAMBER)
                .withEnergyConfig(() -> SimulationChamberBlockEntity.getBaseEnergyUsage(),
                        () -> SimulationChamberBlockEntity.getBaseEnergyCapacity(tier))
                .with(AttributeUpgradeSupport.DEFAULT_MACHINE_UPGRADES, tier,
                        new StressSocketState())
                .with(extrasFactoryAttributes(tier, nextBlock))
                .withSideConfig(TransmissionType.ITEM, TransmissionType.ENERGY)
                .withCustomShape(ModBlockShapes.SIMULATION_CHAMBER)
                .build();
    }

    private static Attribute[] extrasFactoryAttributes(MekanicalFactoryTier tier,
                                                         @Nullable Supplier<BlockRegistryObject<?, ?>> nextBlock) {
        Attribute tierAttribute = ExtraTierBridge.tierAttribute(tier);
        if (nextBlock == null) {
            return new Attribute[]{tierAttribute};
        }
        return new Attribute[]{tierAttribute, ExtraTierBridge.upgradeable(nextBlock)};
    }

    private static Attribute[] ultimateExtrasAttributes() {
        if (!EXTRAS_LOADED) {
            return new Attribute[0];
        }
        return new Attribute[]{ExtraTierBridge.ultimateToAbsolute(
                () -> ModBlocks.ABSOLUTE_MEKANICAL_FACTORY)};
    }

    private static BlockRegistryObject<
            BlockTile<SimulationChamberBlockEntity, Machine<SimulationChamberBlockEntity>>,
            ItemBlockTooltip<BlockTile<SimulationChamberBlockEntity, Machine<SimulationChamberBlockEntity>>>>
    registerExtrasFactory(String id, Machine<SimulationChamberBlockEntity> type) {
        return BLOCKS.register(id,
                () -> (BlockTile<SimulationChamberBlockEntity, Machine<SimulationChamberBlockEntity>>)
                        new BlockMekanicalMachine<>(type,
                                properties -> properties.mapColor(MapColor.METAL)),
                (block, properties) -> new ItemBlockTooltip<>(block, true, properties
                        .component(MekanismDataComponents.EJECTOR, AttachedEjector.DEFAULT)
                        .component(MekanismDataComponents.SIDE_CONFIG, AttachedSideConfig.EXTRA_MACHINE)))
                .forItemHolder(ModBlocks::addItemAttachments);
    }

    private static void addItemAttachments(ItemRegistryObject<? extends ItemBlockTooltip<?>> holder) {
        holder.addAttachmentOnlyContainers(ContainerType.ITEM, () -> ItemSlotsBuilder.builder()
                .addBasic(2)
                .addInput(SimulationChamberBlockEntity.INPUT_COUNT)
                .addOutput(SimulationChamberBlockEntity.OUTPUT_COUNT)
                .addEnergy()
                .build());
    }

    private ModBlocks() {
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
    }
}
