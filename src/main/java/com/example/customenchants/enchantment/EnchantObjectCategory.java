package com.example.customenchants.enchantment;

import net.minecraft.core.Holder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Determines which "object category" (Armor / Weapons / Tools / Ranged / Other) an enchantment is
 * really usable on, derived purely from its actual registered {@link Enchantment#getSupportedItems()}
 * - never from the enchantment's id or name, and never from a hand-maintained per-id list.
 *
 * Every one of this mod's 75 enchantments declares its real `supported_items` as a single custom
 * tag under data/nexus_enchanting/tags/item/enchantable/*.json, and each of those tags is itself
 * just a thin wrapper around one real vanilla "enchantable/..." tag (or a couple of concrete item
 * ids, for magnetize/vibrant_mark). So instead of re-reading those JSON files at runtime, this
 * class probes the already-loaded {@code getSupportedItems()} HolderSet with one representative
 * vanilla item per category - membership is exactly equivalent to reading the tag, since the
 * representative items are themselves real members of the vanilla tags those wrapper tags point
 * to. Add a new enchantment with the correct supported_items in its JSON and it is placed
 * automatically: nothing here needs to change, and there is no per-enchant-id branch anywhere in
 * this class.
 *
 * This replaces the two previous hand-maintained per-id lists used for display purposes only
 * (EnchantUsageIcons#BY_ID for the tooltip icon, ModCommands#tagFor for the test-chest command) as
 * the source of truth for the creative tab's object-category grouping (ModCreativeTabs). Those two
 * are left untouched - they drive unrelated features (the tooltip glyph, the debug command) and
 * touching them is out of scope for the creative-tab reorganization.
 *
 * An enchantment usable on more than one category's representative items (e.g. Magnetize, whose
 * supported_items covers mining tools + sword + bow/crossbow) comes back with every matching
 * category, in display order - see ModCreativeTabs, which shows it once per matching section
 * without creating a second registration of the enchantment itself.
 */
public final class EnchantObjectCategory {

    /** Display/order per the design doc: Armor, Weapons, Tools, Ranged, then Other for anything
     *  that fits none of the first four (currently just Shield and Fishing Rod). */
    public enum Category {
        ARMOR, WEAPONS, TOOLS, RANGED, OTHER
    }

    private static final Map<Category, List<Item>> PROBE_ITEMS = new EnumMap<>(Category.class);
    static {
        // Armor: any of the 4 pieces - covers both "usable on any armor piece" enchantments
        // (supported_items = #minecraft:enchantable/armor) and slot-restricted ones (head/chest/
        // foot_armor only), since only the matching piece(s) will actually report supported.
        PROBE_ITEMS.put(Category.ARMOR, List.of(
                Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE,
                Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS));
        // Weapons: sword/mace/trident (this mod's own "weapons" tag) plus axe, which the design
        // doc explicitly lists under Weapons.
        PROBE_ITEMS.put(Category.WEAPONS, List.of(
                Items.NETHERITE_SWORD, Items.NETHERITE_AXE, Items.MACE, Items.TRIDENT));
        // Tools: the vanilla mining tool set; axe is probed here too since the design doc allows
        // an axe-compatible enchantment to also count as a Tool when its supported_items say so.
        PROBE_ITEMS.put(Category.TOOLS, List.of(
                Items.NETHERITE_PICKAXE, Items.NETHERITE_SHOVEL, Items.NETHERITE_HOE, Items.NETHERITE_AXE));
        PROBE_ITEMS.put(Category.RANGED, List.of(Items.BOW, Items.CROSSBOW));
        // Other: real compatible object types that aren't Armor/Weapons/Tools/Ranged - currently
        // just Shield and Fishing Rod, the only two non-fitting supported_items tags in the mod.
        PROBE_ITEMS.put(Category.OTHER, List.of(Items.SHIELD, Items.FISHING_ROD));
    }

    /** Every object category this enchantment is really usable on, in display order, derived
     *  solely from {@link Enchantment#getSupportedItems()} - never from its id/name. Empty only if
     *  an enchantment's supported_items matched none of the probe items (would itself flag a
     *  misconfigured supported_items tag; does not happen for any of this mod's 75). */
    public static List<Category> categoriesFor(Enchantment enchantment) {
        List<Category> result = new ArrayList<>();
        for (Category category : Category.values()) {
            for (Item item : PROBE_ITEMS.get(category)) {
                if (isSupported(enchantment, item)) {
                    result.add(category);
                    break;
                }
            }
        }
        return result;
    }

    /** Same manual HolderSet<Item> membership check already used by RestrictedEnchantingMenu -
     *  works regardless of which is()/test() convenience overloads exist on this exact version. */
    private static boolean isSupported(Enchantment enchantment, Item item) {
        for (Holder<Item> holder : enchantment.getSupportedItems()) {
            if (holder.value() == item) return true;
        }
        return false;
    }

    private EnchantObjectCategory() {}
}
