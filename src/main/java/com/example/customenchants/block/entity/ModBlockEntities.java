package com.example.customenchants.block.entity;

import com.example.customenchants.CustomEnchantsMod;
import com.example.customenchants.block.ModBlocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredRegister;
import java.util.function.Supplier;

public class ModBlockEntities {

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(
            net.minecraft.core.registries.Registries.BLOCK_ENTITY_TYPE, CustomEnchantsMod.MODID);

    public static final Supplier<BlockEntityType<OceanTableBlockEntity>> OCEAN_TABLE =
            BLOCK_ENTITIES.register("ocean_table", () ->
                    BlockEntityType.Builder.of(OceanTableBlockEntity::new, ModBlocks.OCEAN_ENCHANTING_TABLE.get()).build(null));

    public static final Supplier<BlockEntityType<NetherTableBlockEntity>> NETHER_TABLE =
            BLOCK_ENTITIES.register("nether_table", () ->
                    BlockEntityType.Builder.of(NetherTableBlockEntity::new, ModBlocks.NETHER_ENCHANTING_TABLE.get()).build(null));

    public static final Supplier<BlockEntityType<VoidTableBlockEntity>> VOID_TABLE =
            BLOCK_ENTITIES.register("void_table", () ->
                    BlockEntityType.Builder.of(VoidTableBlockEntity::new, ModBlocks.VOID_ENCHANTING_TABLE.get()).build(null));

    public static final Supplier<BlockEntityType<SkulkTableBlockEntity>> SCULK_TABLE =
            BLOCK_ENTITIES.register("skulk_table", () ->
                    BlockEntityType.Builder.of(SkulkTableBlockEntity::new, ModBlocks.SKULK_ENCHANTING_TABLE.get()).build(null));

    public static final Supplier<BlockEntityType<NexusTableBlockEntity>> NEXUS_TABLE =
            BLOCK_ENTITIES.register("nexus_table", () ->
                    BlockEntityType.Builder.of(NexusTableBlockEntity::new, ModBlocks.NEXUS_ENCHANTING_TABLE.get()).build(null));

    public static void register(net.neoforged.bus.api.IEventBus eventBus) {
        BLOCK_ENTITIES.register(eventBus);
    }
}