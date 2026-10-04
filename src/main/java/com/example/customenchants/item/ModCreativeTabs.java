package com.example.customenchants.item;

import com.example.customenchants.CustomEnchantsMod;
import com.example.customenchants.block.ModBlocks;
import com.example.customenchants.enchantment.EnchantUsageIcons;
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
 * Back to a single tab (the earlier round split this into 9 separate tabs on the sidebar, which
 * wasn't what was wanted - the subdivision needs to be INSIDE the one tab, not a row of extra tab
 * icons). The 75 enchanted books are grouped into contiguous blocks by "usable on..." category
 * (same categories as the tooltip icon), each block preceded by a gray stained-glass-pane "header"
 * item carrying that category's name (e.g. "Weapon Enchantments") as its custom display name -
 * stained glass has no other use in this mod so it reads clearly as a label, not as another real
 * item to pick up.
 *
 * Every row is self-labeled: slot 0 of EVERY row that belongs to a category carries that
 * category's name (not just the first row of a multi-row category), so scrolling through it's
 * never ambiguous which category a given row belongs to - a category with more enchantments than
 * fit in one row (8 item slots, since slot 0 is the label) simply continues on a new row that
 * repeats the same label, rather than running its items into an unlabeled continuation row. One
 * full blank row separates one category from the next.
 */
public final class ModCreativeTabs {

    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CustomEnchantsMod.MODID);

    /** The creative inventory's item grid is 9 slots wide. */
    private static final int GRID_WIDTH = 9;

    /** Category keys in display order, each matching an EnchantUsageIcons category and an
     *  "itemGroup.nexus_enchanting.<key>" translation already defined in en_us/it_it. */
    private static final List<String> CATEGORY_ORDER = List.of(
            "weapon", "tool", "bow", "helmet", "chestplate", "boots", "shield", "fishing_rod", "armor"
    );

    /** EnchantUsageIcons uses "sword" for the weapon group - everything else matches its own
     *  langKey 1:1. */
    private static String toIconCategory(String langKey) {
        return "weapon".equals(langKey) ? "sword" : langKey;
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

                        for (String langKey : CATEGORY_ORDER) {
                            List<ItemStack> books = booksForCategory(lookup, toIconCategory(langKey));
                            if (books.isEmpty()) continue;

                            acceptCategoryRows(output, langKey, books);
                            addBlankRow(output);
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

    /** Lays out {@code books} as one or more full rows, each starting with {@code langKey}'s
     *  label repeated in slot 0, followed by up to {@link #GRID_WIDTH} - 1 books, padded with
     *  blank filler if the last row isn't full - so every row is individually labeled, not just
     *  the first one of a category that spans several rows. */
    private static void acceptCategoryRows(CreativeModeTab.Output output, String langKey, List<ItemStack> books) {
        int itemsPerRow = GRID_WIDTH - 1;
        for (int start = 0; start < books.size(); start += itemsPerRow) {
            List<ItemStack> chunk = books.subList(start, Math.min(start + itemsPerRow, books.size()));
            output.accept(categoryHeader(langKey));
            output.acceptAll(chunk);
            for (int pad = 1 + chunk.size(); pad < GRID_WIDTH; pad++) {
                output.accept(blankFiller());
            }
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
     *  category's block and the next (e.g. "Bow" row, then a blank row, then "Chestplate" row). */
    private static void addBlankRow(CreativeModeTab.Output output) {
        for (int i = 0; i < GRID_WIDTH; i++) {
            output.accept(blankFiller());
        }
    }

    /** A non-functional gray stained-glass pane whose only purpose is to carry a bold yellow
     *  category name right before that category's books in the tab's item grid. */
    private static ItemStack categoryHeader(String langKey) {
        ItemStack header = new ItemStack(Items.GRAY_STAINED_GLASS_PANE);
        header.set(DataComponents.CUSTOM_NAME,
                Component.translatable("itemGroup.nexus_enchanting." + langKey)
                        .withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD));
        return header;
    }

    /** One max-level enchanted book per enchantment whose EnchantUsageIcons category matches. */
    private static List<ItemStack> booksForCategory(HolderLookup.RegistryLookup<Enchantment> lookup, String category) {
        List<ItemStack> books = new java.util.ArrayList<>();
        for (var pool : ModEnchantmentPool.BY_INDEX) {
            for (ResourceKey<Enchantment> key : pool) {
                String bookCategory = EnchantUsageIcons.get(key.location().getPath());
                if (!category.equals(bookCategory)) continue;

                Holder<Enchantment> holder = lookup.getOrThrow(key);
                ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
                ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
                mutable.set(holder, holder.value().getMaxLevel());
                book.set(DataComponents.STORED_ENCHANTMENTS, mutable.toImmutable());
                books.add(book);
            }
        }
        return books;
    }

    private ModCreativeTabs() {}
}
