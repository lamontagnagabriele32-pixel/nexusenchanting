package com.example.customenchants.item;

import com.example.customenchants.CustomEnchantsMod;
import com.example.customenchants.block.ModBlocks;
import com.example.customenchants.enchantment.EnchantObjectCategory;
import com.example.customenchants.enchantment.EnchantObjectCategory.Category;
import com.example.customenchants.enchantment.ModEnchantmentPool;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;

/**
 * Single tab (the subdivision lives INSIDE this one tab, not as extra sidebar tabs), now organized
 * as a 3-level hierarchy: THEME (Ocean/Nether/Void/Skulk/Nexus - the 5 physical enchanting tables,
 * same order as {@link ModEnchantmentPool#BY_INDEX}) -> OBJECT CATEGORY (Armor/Weapons/Tools/
 * Ranged/Other - which real items the enchantment can go on, per {@link EnchantObjectCategory}) ->
 * the enchanted books themselves.
 *
 * This replaces the previous single-level "usable on..." grouping (which used the hand-maintained
 * EnchantUsageIcons#BY_ID map and ignored theme entirely) because that flat structure mixed all 5
 * themes together under one "Chestplate"/"Boots"/etc. block. The object-category split within each
 * theme is now derived dynamically from each enchantment's real supported_items via
 * EnchantObjectCategory - no per-enchant-id branch here or there.
 *
 * Layout: one row per (theme, category) pair - theme header row (its own label row, shown once,
 * right before that theme's first non-empty category), then one row per non-empty category: slot 0
 * is the category's label, followed by up to 8 of its enchanted books (categories with more than 8
 * - only Nether/Armor and Void/Armor - show their first 8 and drop the rest, consistent with every
 * other category in this tab; use /nexustest books in-game for the complete list of all 75). Empty
 * categories are skipped entirely, never shown as an empty row. One full blank row separates one
 * theme's block from the next.
 *
 * An enchantment usable on more than one object category (Magnetize: Tools+Weapons+Ranged;
 * Vibrant Mark: Weapons+Ranged) appears once in EACH matching category's row within its theme -
 * this is just the same single registered Enchantment shown as another ItemStack, not a second
 * registration.
 */
public final class ModCreativeTabs {

    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CustomEnchantsMod.MODID);

    /** The creative inventory's item grid is 9 slots wide. */
    private static final int GRID_WIDTH = 9;

    /** Theme lang keys, in the exact same order as {@link ModEnchantmentPool#BY_INDEX} (Ocean,
     *  Nether, Void, Skulk, Nexus) - index-for-index, so themeIndex doubles as the lookup into
     *  both lists. */
    private static final List<String> THEME_LANG_KEYS = List.of("ocean", "nether", "void", "skulk", "nexus");

    /** Object categories in display order within a theme - Armor, Weapons, Tools, Ranged, then
     *  Other for anything fitting none of those four. */
    private static final List<Category> CATEGORY_ORDER =
            List.of(Category.ARMOR, Category.WEAPONS, Category.TOOLS, Category.RANGED, Category.OTHER);

    private static String categoryLangKey(Category category) {
        return switch (category) {
            case ARMOR -> "armor";
            case WEAPONS -> "weapons";
            case TOOLS -> "tools";
            case RANGED -> "ranged";
            case OTHER -> "other";
        };
    }

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN_TAB = TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.nexus_enchanting"))
                    .icon(() -> new ItemStack(ModItems.OCEAN_CRYSTAL.get()))
                    .displayItems((params, output) -> {
                        List<ItemStack> materials = List.of(
                                new ItemStack(ModItems.OCEAN_CRYSTAL.get()),
                                new ItemStack(ModBlocks.OCEAN_ENCHANTING_TABLE.get()),
                                new ItemStack(ModBlocks.NETHER_ENCHANTING_TABLE.get()),
                                new ItemStack(ModBlocks.VOID_ENCHANTING_TABLE.get()),
                                new ItemStack(ModBlocks.SKULK_ENCHANTING_TABLE.get()),
                                new ItemStack(ModBlocks.NEXUS_ENCHANTING_TABLE.get())
                        );
                        acceptPaddedRow(output, materials);
                        addBlankRow(output);

                        HolderLookup.RegistryLookup<Enchantment> lookup =
                                params.holders().lookupOrThrow(Registries.ENCHANTMENT);

                        for (int themeIndex = 0; themeIndex < ModEnchantmentPool.BY_INDEX.size(); themeIndex++) {
                            List<ResourceKey<Enchantment>> themePool = ModEnchantmentPool.BY_INDEX.get(themeIndex);
                            String themeLangKey = THEME_LANG_KEYS.get(themeIndex);

                            boolean themeHeaderShown = false;
                            for (Category category : CATEGORY_ORDER) {
                                List<ItemStack> books = booksForThemeAndCategory(lookup, themePool, category);
                                if (books.isEmpty()) continue;

                                if (!themeHeaderShown) {
                                    addThemeHeaderRow(output, themeLangKey);
                                    themeHeaderShown = true;
                                }
                                acceptCategoryRows(output, categoryLangKey(category), books);
                            }
                            if (themeHeaderShown) addBlankRow(output);
                        }
                    })
                    .build());

    /** Adds every stack in {@code block}, then pads with blank filler panes up to the next
     *  multiple of {@link #GRID_WIDTH} so the NEXT block starts at column 0 of a fresh row
     *  instead of wherever this block happened to end. */
    private static void acceptPaddedRow(CreativeModeTab.Output output, List<ItemStack> block) {
        output.acceptAll(block);
        int remainder = block.size() % GRID_WIDTH;
        if (remainder == 0) return;
        int fillerCount = GRID_WIDTH - remainder;
        for (int i = 0; i < fillerCount; i++) {
            output.accept(blankFiller());
        }
    }

    /** Lays out {@code books} as EXACTLY one row: the category's label in slot 0, followed by up
     *  to {@link #GRID_WIDTH} - 1 books. A category with more enchantments than fit shows only the
     *  first ones and drops the rest - one row per category, always, no overflow onto a second row
     *  (use /nexustest books in-game for the complete list of every enchantment). */
    private static void acceptCategoryRows(CreativeModeTab.Output output, String categoryLangKey, List<ItemStack> books) {
        int itemsPerRow = GRID_WIDTH - 1;
        List<ItemStack> shown = books.subList(0, Math.min(itemsPerRow, books.size()));
        output.accept(categoryHeader(categoryLangKey));
        output.acceptAll(shown);
        for (int pad = 1 + shown.size(); pad < GRID_WIDTH; pad++) {
            output.accept(blankFiller());
        }
    }

    /** A blank gray stained-glass pane with no visible name, used purely to push the next block
     *  onto a new row - visually just an empty-looking slot, not a pickable "item" to notice. */
    private static ItemStack blankFiller() {
        ItemStack filler = new ItemStack(Items.GRAY_STAINED_GLASS_PANE);
        filler.set(DataComponents.CUSTOM_NAME, Component.literal(" "));
        return filler;
    }

    /** A full row of nothing but blank filler, used as a visible empty-row separator between one
     *  theme's block and the next. */
    private static void addBlankRow(CreativeModeTab.Output output) {
        for (int i = 0; i < GRID_WIDTH; i++) {
            output.accept(blankFiller());
        }
    }

    /** A non-functional gray stained-glass pane carrying the theme's name (Ocean/Nether/Void/
     *  Skulk/Nexus) - styled distinctly (aqua, bold, underlined) from the plain yellow-bold
     *  category headers below it, so it reads as the top-level heading of the block that follows. */
    private static ItemStack themeHeader(String themeLangKey) {
        ItemStack header = new ItemStack(Items.GRAY_STAINED_GLASS_PANE);
        header.set(DataComponents.CUSTOM_NAME,
                Component.translatable("itemGroup.nexus_enchanting.theme." + themeLangKey)
                        .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD, ChatFormatting.UNDERLINE));
        return header;
    }

    /** One full row carrying only the theme's header pane in slot 0, blank-filled otherwise. */
    private static void addThemeHeaderRow(CreativeModeTab.Output output, String themeLangKey) {
        output.accept(themeHeader(themeLangKey));
        for (int i = 1; i < GRID_WIDTH; i++) {
            output.accept(blankFiller());
        }
    }

    /** A non-functional gray stained-glass pane whose only purpose is to carry a bold yellow
     *  object-category name right before that category's books in the tab's item grid. */
    private static ItemStack categoryHeader(String categoryLangKey) {
        ItemStack header = new ItemStack(Items.GRAY_STAINED_GLASS_PANE);
        header.set(DataComponents.CUSTOM_NAME,
                Component.translatable("itemGroup.nexus_enchanting.category." + categoryLangKey)
                        .withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD));
        return header;
    }

    /** One max-level enchanted book per enchantment in {@code themePool} whose real object
     *  categories (per {@link EnchantObjectCategory#categoriesFor}) include {@code category}. A
     *  multi-target enchantment contributes one book here for EVERY matching category it's called
     *  for with - still the same single registered Enchantment, just shown more than once. */
    private static List<ItemStack> booksForThemeAndCategory(
            HolderLookup.RegistryLookup<Enchantment> lookup,
            List<ResourceKey<Enchantment>> themePool,
            Category category
    ) {
        List<ItemStack> books = new java.util.ArrayList<>();
        for (ResourceKey<Enchantment> key : themePool) {
            Holder<Enchantment> holder = lookup.getOrThrow(key);
            if (!EnchantObjectCategory.categoriesFor(holder.value()).contains(category)) continue;

            ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
            ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
            mutable.set(holder, holder.value().getMaxLevel());
            book.set(DataComponents.STORED_ENCHANTMENTS, mutable.toImmutable());
            books.add(book);
        }
        return books;
    }

    private ModCreativeTabs() {}
}
