package com.example.customenchants.command;

import com.example.customenchants.enchantment.ModEnchantmentPool;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.List;

/**
 * A debug/testing helper, added on request: "/nexustest books" dumps one enchanted book per
 * enchantment (at max level) straight into the player's inventory, organized one table's worth at
 * a time, so every mechanic can be tried out quickly without fishing for the right table, item and
 * anvil combo by hand each time. "/nexustest books <table>" does just one table
 * (ocean/nether/void/skulk/nexus). "/nexustest chest" instead spawns a double chest right in
 * front of the player with 9 real items (sword, helmet, chestplate, leggings, boots, shield, bow,
 * fishing rod, pickaxe), each already carrying every enchantment it supports at max level - all
 * 75 enchantments compacted into those 9 ready-to-use items. Neither variant runs the mechanics
 * themselves automatically (that would need a full dedicated test-world harness); they just
 * remove the setup grind before you test each one by hand.
 */
@EventBusSubscriber(modid = "nexus_enchanting", bus = EventBusSubscriber.Bus.GAME)
public final class ModCommands {

    private static final String[] TABLE_NAMES = {"ocean", "nether", "void", "skulk", "nexus"};

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();

        var booksNode = Commands.literal("books")
                .requires(src -> src.hasPermission(2))
                .executes(ctx -> giveBooks(ctx.getSource(), -1));

        for (int i = 0; i < TABLE_NAMES.length; i++) {
            int index = i;
            booksNode.then(Commands.literal(TABLE_NAMES[i]).executes(ctx -> giveBooks(ctx.getSource(), index)));
        }

        var chestNode = Commands.literal("chest")
                .requires(src -> src.hasPermission(2))
                .executes(ctx -> spawnTestChest(ctx.getSource()));

        dispatcher.register(Commands.literal("nexustest").requires(src -> src.hasPermission(2))
                .then(booksNode)
                .then(chestNode));
    }

    /**
     * Spawns a double chest right in front of the player with 9 real (not book) items - one per
     * base item type (sword, helmet, chestplate, leggings, boots, shield, bow, fishing rod,
     * pickaxe) - each carrying EVERY enchantment from this mod that item type supports, all at
     * once, at max level. That's 75 enchantments compacted into 9 items instead of 75 separate
     * books, so the whole set fits in a single chest with room to spare, and each item is ready
     * to use/wear immediately rather than needing an anvil combine step first.
     */
    private static int spawnTestChest(CommandSourceStack source) {
        ServerPlayer player;
        try {
            player = source.getPlayerOrException();
        } catch (Exception e) {
            source.sendFailure(Component.literal("This command needs to be run by a player."));
            return 0;
        }

        var level = player.level();
        HolderLookup.RegistryLookup<Enchantment> lookup = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);

        net.minecraft.core.BlockPos base = player.blockPosition().relative(player.getDirection(), 2);
        net.minecraft.core.BlockPos second = base.relative(player.getDirection().getClockWise());

        var chestState = net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState()
                .setValue(net.minecraft.world.level.block.ChestBlock.FACING, player.getDirection().getOpposite());
        level.setBlockAndUpdate(base, chestState);
        level.setBlockAndUpdate(second, chestState);

        List<ItemStack> items = buildTestItems(lookup);
        if (level.getBlockEntity(base) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest) {
            for (int i = 0; i < items.size() && i < 27; i++) {
                chest.setItem(i, items.get(i));
            }
        }

        source.sendSuccess(() -> Component.literal("Spawned a test chest with " + items.size() +
                " pre-enchanted items (all 75 enchantments, grouped by item type)."), false);
        return items.size();
    }

    private static List<ItemStack> buildTestItems(HolderLookup.RegistryLookup<Enchantment> lookup) {
        java.util.LinkedHashMap<String, ItemStack> byCategory = new java.util.LinkedHashMap<>();
        byCategory.put("weapons", new ItemStack(Items.NETHERITE_SWORD));
        byCategory.put("magnetize", byCategory.get("weapons")); // same physical item as "weapons"
        byCategory.put("helmet", new ItemStack(Items.NETHERITE_HELMET));
        byCategory.put("chestplate", new ItemStack(Items.NETHERITE_CHESTPLATE));
        byCategory.put("armor", new ItemStack(Items.NETHERITE_LEGGINGS));
        byCategory.put("boots", new ItemStack(Items.NETHERITE_BOOTS));
        byCategory.put("shield", new ItemStack(Items.SHIELD));
        byCategory.put("bow_like", new ItemStack(Items.BOW));
        byCategory.put("fishing_rod", new ItemStack(Items.FISHING_ROD));
        byCategory.put("tools", new ItemStack(Items.NETHERITE_PICKAXE));

        java.util.LinkedHashMap<String, ItemEnchantments.Mutable> mutables = new java.util.LinkedHashMap<>();
        for (String key : new java.util.LinkedHashSet<>(byCategory.keySet())) {
            mutables.put(key, new ItemEnchantments.Mutable(ItemEnchantments.EMPTY));
        }

        for (List<ResourceKey<Enchantment>> pool : ModEnchantmentPool.BY_INDEX) {
            for (ResourceKey<Enchantment> key : pool) {
                Holder<Enchantment> holder = lookup.getOrThrow(key);
                String tag = tagFor(key.location().getPath());
                ItemEnchantments.Mutable mutable = mutables.get(tag);
                if (mutable == null) continue;
                mutable.set(holder, holder.value().getMaxLevel());
            }
        }

        for (var entry : byCategory.entrySet()) {
            ItemEnchantments.Mutable mutable = mutables.get(entry.getKey());
            if (mutable != null) {
                entry.getValue().set(DataComponents.ENCHANTMENTS, mutable.toImmutable());
            }
        }

        // de-duplicate: "weapons" and "magnetize" share the same ItemStack object on purpose
        java.util.LinkedHashSet<ItemStack> unique = new java.util.LinkedHashSet<>(byCategory.values());
        return new java.util.ArrayList<>(unique);
    }

    /** Mirrors the supported_items tag each enchantment JSON actually uses - see the data files
     *  under data/nexus_enchanting/enchantment if this list and those files ever drift apart. */
    private static String tagFor(String enchantId) {
        return switch (enchantId) {
            case "magnetize" -> "magnetize";
            case "bubble_guard" -> "shield";
            case "depth_angler" -> "fishing_rod";
            case "waterpierce", "chorus_piercing", "void_snipe", "ender_gaze" -> "bow_like";
            case "dredger", "obsidian_shatter", "silent_touch" -> "tools";
            case "echolocation", "deep_listener", "gaze_aversion", "skulk_adaptation",
                    "piglin_deception", "aquatic_vision", "echo" -> "helmet";
            case "soulbound", "nexus_resonance", "ashbound" -> "armor";
            case "hydrodynamics", "upstream", "tidal_step", "leviathans_wake", "shadow_step",
                    "velocity", "cinderstep", "pyroclasm", "nullstep", "voidwalk", "endstep",
                    "gravity_stability", "silence", "sculkstep", "silent_step" -> "boots";
            case "depthbound", "saltblood", "regeneration", "last_stand", "hellbound",
                    "magmaheart", "infernal_recall", "wither_protection", "pyro_mending",
                    "obsidian_aegis", "event_horizon", "phase", "shulker_stance", "chorus_evasion",
                    "reality_anchor", "paradox", "barrier" -> "chestplate";
            default -> "weapons";
        };
    }

    private static int giveBooks(CommandSourceStack source, int onlyTableIndex) {
        ServerPlayer player;
        try {
            player = source.getPlayerOrException();
        } catch (Exception e) {
            source.sendFailure(Component.literal("This command needs to be run by a player."));
            return 0;
        }

        HolderLookup.RegistryLookup<Enchantment> lookup = player.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        int given = 0;
        int start = onlyTableIndex < 0 ? 0 : onlyTableIndex;
        int end = onlyTableIndex < 0 ? ModEnchantmentPool.BY_INDEX.size() - 1 : onlyTableIndex;

        for (int tableIndex = start; tableIndex <= end; tableIndex++) {
            List<ResourceKey<Enchantment>> pool = ModEnchantmentPool.forIndex(tableIndex);
            for (ResourceKey<Enchantment> key : pool) {
                Holder<Enchantment> holder = lookup.getOrThrow(key);
                int maxLevel = holder.value().getMaxLevel();

                ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
                ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
                mutable.set(holder, maxLevel);
                book.set(DataComponents.STORED_ENCHANTMENTS, mutable.toImmutable());

                player.getInventory().add(book.copy());
                given++;
            }
        }

        int finalGiven = given;
        source.sendSuccess(() -> Component.literal("Given " + finalGiven + " enchanted books" +
                (onlyTableIndex < 0 ? " (all tables)." : " (" + TABLE_NAMES[onlyTableIndex] + " table).")), false);
        return given;
    }

    private ModCommands() {}
}
