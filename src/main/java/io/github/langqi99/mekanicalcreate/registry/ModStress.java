package io.github.langqi99.aenx_mekanical_create.registry;

import io.github.langqi99.aenx_mekanical_create.content.FactoryStressPortBlock;
import io.github.langqi99.aenx_mekanical_create.content.FactoryStressPortBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityType.Builder;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredRegister.Blocks;
import net.neoforged.neoforge.registries.DeferredRegister.Items;

public final class ModStress {
   public static final String STRESS_PORT_ID = "mekanical_factory_stress_port";
   private static final Blocks BLOCKS = DeferredRegister.createBlocks("aenx_mekanical_create");
   private static final Items ITEMS = DeferredRegister.createItems("aenx_mekanical_create");
   private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, "aenx_mekanical_create");
   public static final DeferredHolder<Block, FactoryStressPortBlock> STRESS_PORT = BLOCKS.register(
      "mekanical_factory_stress_port",
      () -> new FactoryStressPortBlock(
            Properties.of().mapColor(MapColor.METAL).strength(3.5F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.METAL).noOcclusion()
         )
   );
   public static final DeferredHolder<Item, BlockItem> STRESS_PORT_ITEM = ITEMS.registerSimpleBlockItem("mekanical_factory_stress_port", STRESS_PORT);
   public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<?>> STRESS_PORT_BE = BLOCK_ENTITIES.register(
      "mekanical_factory_stress_port", () -> Builder.of(FactoryStressPortBlockEntity::new, new Block[]{(Block)STRESS_PORT.get()}).build(null)
   );

   private ModStress() {
   }

   public static BlockEntityType<FactoryStressPortBlockEntity> stressPortType() {
      return (BlockEntityType<FactoryStressPortBlockEntity>)STRESS_PORT_BE.get();
   }

   public static void register(IEventBus var0) {
      BLOCKS.register(var0);
      ITEMS.register(var0);
      BLOCK_ENTITIES.register(var0);
   }
}
