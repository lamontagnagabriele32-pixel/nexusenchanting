package com.example.customenchants.block;

import com.example.customenchants.CustomEnchantsMod;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.minecraft.core.registries.Registries;

public final class ModBlocks {

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CustomEnchantsMod.MODID);
    public static final DeferredRegister<Item> BLOCK_ITEMS = DeferredRegister.create(Registries.ITEM, CustomEnchantsMod.MODID);

    public static final DeferredBlock<CinderstepCrustBlock> CINDERSTEP_CRUST =
            BLOCKS.register("cinderstep_crust", () -> new CinderstepCrustBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).sound(SoundType.STONE)
                            .strength(-1.0F, 1200.0F).noLootTable()));

    public static final DeferredBlock<OceanEnchantingTableBlock> OCEAN_ENCHANTING_TABLE =
            BLOCKS.register("ocean_enchanting_table", () ->
                    new OceanEnchantingTableBlock(
                            BlockBehaviour.Properties.of()
                                    .mapColor(MapColor.COLOR_LIGHT_BLUE)
                                    .instrument(net.minecraft.world.level.block.state.properties.NoteBlockInstrument.BASS)
                                    .requiresCorrectToolForDrops()
                                    .strength(5.0F, 1200.0F)
                                    .sound(SoundType.STONE)
                                    .lightLevel((state) -> 7)
                                    .noOcclusion()));

    public static final DeferredHolder<Item, Item> OCEAN_ENCHANTING_TABLE_ITEM =
            BLOCK_ITEMS.register("ocean_enchanting_table", () -> new BlockItem(OCEAN_ENCHANTING_TABLE.get(), new Item.Properties()));

    public static final DeferredBlock<NetherEnchantingTableBlock> NETHER_ENCHANTING_TABLE =
            BLOCKS.register("nether_enchanting_table", () ->
                    new NetherEnchantingTableBlock(
                            BlockBehaviour.Properties.of()
                                    .mapColor(MapColor.COLOR_BLACK)
                                    .instrument(net.minecraft.world.level.block.state.properties.NoteBlockInstrument.BASS)
                                    .requiresCorrectToolForDrops()
                                    .strength(5.0F, 1200.0F)
                                    .sound(SoundType.STONE)
                                    .lightLevel((state) -> 7)
                                    .noOcclusion()));

    public static final DeferredHolder<Item, Item> NETHER_ENCHANTING_TABLE_ITEM =
            BLOCK_ITEMS.register("nether_enchanting_table", () -> new BlockItem(NETHER_ENCHANTING_TABLE.get(), new Item.Properties()));

    public static final DeferredBlock<VoidEnchantingTableBlock> VOID_ENCHANTING_TABLE =
            BLOCKS.register("void_enchanting_table", () ->
                    new VoidEnchantingTableBlock(
                            BlockBehaviour.Properties.of()
                                    .mapColor(MapColor.COLOR_PURPLE)
                                    .instrument(net.minecraft.world.level.block.state.properties.NoteBlockInstrument.BASS)
                                    .requiresCorrectToolForDrops()
                                    .strength(5.0F, 1200.0F)
                                    .sound(SoundType.STONE)
                                    .lightLevel((state) -> 7)
                                    .noOcclusion()));

    public static final DeferredHolder<Item, Item> VOID_ENCHANTING_TABLE_ITEM =
            BLOCK_ITEMS.register("void_enchanting_table", () -> new BlockItem(VOID_ENCHANTING_TABLE.get(), new Item.Properties()));

    public static final DeferredBlock<SkulkEnchantingTableBlock> SKULK_ENCHANTING_TABLE =
            BLOCKS.register("skulk_enchanting_table", () ->
                    new SkulkEnchantingTableBlock(
                            BlockBehaviour.Properties.of()
                                    .mapColor(MapColor.COLOR_CYAN)
                                    .instrument(net.minecraft.world.level.block.state.properties.NoteBlockInstrument.BASS)
                                    .requiresCorrectToolForDrops()
                                    .strength(5.0F, 1200.0F)
                                    .sound(SoundType.STONE)
                                    .lightLevel((state) -> 7)
                                    .noOcclusion()));

    public static final DeferredHolder<Item, Item> SKULK_ENCHANTING_TABLE_ITEM =
            BLOCK_ITEMS.register("skulk_enchanting_table", () -> new BlockItem(SKULK_ENCHANTING_TABLE.get(), new Item.Properties()));

    public static final DeferredBlock<NexusEnchantingTableBlock> NEXUS_ENCHANTING_TABLE =
            BLOCKS.register("nexus_enchanting_table", () ->
                    new NexusEnchantingTableBlock(
                            BlockBehaviour.Properties.of()
                                    .mapColor(MapColor.COLOR_PINK)
                                    .instrument(net.minecraft.world.level.block.state.properties.NoteBlockInstrument.BASS)
                                    .requiresCorrectToolForDrops()
                                    .strength(5.0F, 1200.0F)
                                    .sound(SoundType.STONE)
                                    .lightLevel((state) -> 7)
                                    .noOcclusion()));

    public static final DeferredHolder<Item, Item> NEXUS_ENCHANTING_TABLE_ITEM =
            BLOCK_ITEMS.register("nexus_enchanting_table", () -> new BlockItem(NEXUS_ENCHANTING_TABLE.get(), new Item.Properties()));

    private ModBlocks() {}
}