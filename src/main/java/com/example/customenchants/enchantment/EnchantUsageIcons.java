package com.example.customenchants.enchantment;

import com.example.customenchants.CustomEnchantsMod;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;

import java.util.Map;

/**
 * Maps every one of the 75 enchantment ids to a small icon category, used to pick which "usable
 * on..." icon to show next to that enchantment's name in its tooltip line.
 *
 * How the icon is actually shown (4th attempt - see history below): as a small glyph drawn right
 * after the enchantment's name in its own tooltip line (e.g. "Vibrant Mark V <sword-icon>"), via a
 * custom bitmap font (assets/nexus_enchanting/font/icons.json, one provider per category below,
 * each mapped to a private-use-area character) applied with Style#withFont. EnchantmentTooltipHandler
 * finds the tooltip line matching Enchantment.getFullname(holder, level) and appends the icon
 * character to it. Fonts render as sharp, point-sampled text glyphs - not mipmapped 3D item-model
 * textures - so this stays legible at a normal, readable size, and it works identically whether
 * the enchantment is stored in a book or actually applied to a real tool/weapon/armor piece,
 * since both go through the same tooltip.
 *
 * 1st attempt drew the icon as a runtime overlay (IItemDecorator) on the item slot itself, but
 * blown up large it looked too big/blocky. 2nd attempt baked the icon into the enchanted book's
 * item texture (custom_model_data + per-category models/textures); that fixed the sizing but the
 * tiny baked icon got blurred by item-texture mipmapping, and it only ever worked on
 * Items.ENCHANTED_BOOK, never on the real enchanted item. 3rd attempt went back to the
 * IItemDecorator overlay, smaller and repositioned, registered on every item - better, but still
 * not reliably legible for every icon and still a separate badge rather than tied to the specific
 * enchantment's own line when an item has several. The tooltip-glyph approach fixes both: it's
 * rendered as text (sharp at any zoom) and sits right next to the specific enchantment it belongs
 * to.
 *
 * The grouping mirrors ModCommands#tagFor exactly - that method's comment says to keep it in sync
 * with the real supported_items tag on each enchantment JSON, so this map follows the same
 * groups, just translated to an actual icon file name instead of a generic category name:
 *
 *   tagFor group                                              -> icon
 *   "magnetize"                                                -> pickaxe   (block/mob drops -> inventory)
 *   "shield"                                                   -> shield
 *   "fishing_rod"                                              -> fishing_rod
 *   "bow_like"                                                 -> bow
 *   "tools"                                                    -> pickaxe
 *   "helmet"                                                   -> helmet
 *   "armor" (any piece)                                        -> all 4 armor icons together (helmet+chestplate+leggings+boots)
 *   "boots"                                                    -> boots
 *   "chestplate"                                               -> chestplate
 *   default ("weapons")                                        -> sword
 *
 * Cross-checked via script against ModEnchantmentPool.BY_INDEX: all 75 real enchantment ids are
 * present below, with zero extras and zero omissions.
 */
public final class EnchantUsageIcons {

    public static final Map<String, String> BY_ID = Map.ofEntries(
            // ---- pickaxe (tools / mining-drop style) ----
            Map.entry("magnetize", "pickaxe"),
            Map.entry("dredger", "pickaxe"),
            Map.entry("obsidian_shatter", "pickaxe"),
            Map.entry("silent_touch", "pickaxe"),

            // ---- shield ----
            Map.entry("bubble_guard", "shield"),

            // ---- fishing rod ----
            Map.entry("depth_angler", "fishing_rod"),

            // ---- bow / projectile weapons ----
            Map.entry("waterpierce", "bow"),
            Map.entry("chorus_piercing", "bow"),
            Map.entry("void_snipe", "bow"),
            Map.entry("ender_gaze", "bow"),

            // ---- helmet ----
            Map.entry("echolocation", "helmet"),
            Map.entry("deep_listener", "helmet"),
            Map.entry("gaze_aversion", "helmet"),
            Map.entry("skulk_adaptation", "helmet"),
            Map.entry("piglin_deception", "helmet"),
            Map.entry("aquatic_vision", "helmet"),
            Map.entry("echo", "helmet"),

            // ---- boots ----
            Map.entry("hydrodynamics", "boots"),
            Map.entry("upstream", "boots"),
            Map.entry("tidal_step", "boots"),
            Map.entry("leviathans_wake", "boots"),
            Map.entry("shadow_step", "boots"),
            Map.entry("velocity", "boots"),
            Map.entry("cinderstep", "boots"),
            Map.entry("pyroclasm", "boots"),
            Map.entry("nullstep", "boots"),
            Map.entry("voidwalk", "boots"),
            Map.entry("endstep", "boots"),
            Map.entry("gravity_stability", "boots"),
            Map.entry("silence", "boots"),
            Map.entry("sculkstep", "boots"),
            Map.entry("silent_step", "boots"),

            // ---- "armor" = usable on ANY of the 4 armor pieces (real supported_items tag is
            // #nexus_enchanting:enchantable/armor -> #minecraft:enchantable/armor); shown as all
            // 4 piece icons together, not just one ----
            Map.entry("soulbound", "armor"),
            Map.entry("nexus_resonance", "armor"),
            Map.entry("ashbound", "armor"),

            // ---- chestplate-only (real supported_items tag is
            // #nexus_enchanting:enchantable/chestplate -> #minecraft:enchantable/chest_armor,
            // genuinely restricted to the chestplate slot, not the other 3 armor pieces) ----
            Map.entry("depthbound", "chestplate"),
            Map.entry("saltblood", "chestplate"),
            Map.entry("regeneration", "chestplate"),
            Map.entry("last_stand", "chestplate"),
            Map.entry("hellbound", "chestplate"),
            Map.entry("magmaheart", "chestplate"),
            Map.entry("infernal_recall", "chestplate"),
            Map.entry("wither_protection", "chestplate"),
            Map.entry("pyro_mending", "chestplate"),
            Map.entry("obsidian_aegis", "chestplate"),
            Map.entry("event_horizon", "chestplate"),
            Map.entry("phase", "chestplate"),
            Map.entry("shulker_stance", "chestplate"),
            Map.entry("chorus_evasion", "chestplate"),
            Map.entry("reality_anchor", "chestplate"),
            Map.entry("paradox", "chestplate"),
            Map.entry("barrier", "chestplate"),

            // ---- sword / melee weapon (default group in tagFor) ----
            Map.entry("undertow", "sword"),
            Map.entry("abyssal_bond", "sword"),
            Map.entry("sinking_strike", "sword"),
            Map.entry("soul_fire_aspect", "sword"),
            Map.entry("core_destruction", "sword"),
            Map.entry("hellfire", "sword"),
            Map.entry("infernal_barrage", "sword"),
            Map.entry("life_steal", "sword"),
            Map.entry("critical_force", "sword"),
            Map.entry("singularity", "sword"),
            Map.entry("gravity_well", "sword"),
            Map.entry("upward_strike", "sword"),
            Map.entry("dimensional_anchor", "sword"),
            Map.entry("wardens_challenge", "sword"),
            Map.entry("sonic_cleave", "sword"),
            Map.entry("catalyst_absorption", "sword"),
            Map.entry("life_erosion", "sword"),
            Map.entry("vibrant_mark", "sword"),
            Map.entry("soulflare", "sword"),
            Map.entry("lightning_strike", "sword"),
            Map.entry("time_break", "sword"),
            Map.entry("hellbane", "sword"),
            Map.entry("resonance", "sword")
    );

    /** The private-use-area character each category's bitmap-font glyph is registered under in
     *  assets/nexus_enchanting/font/icons.json - must stay in sync with that file. "armor" has no
     *  glyph of its own: it expands to all 4 piece icons below via {@link #iconComponents}. */
    private static final Map<String, Character> CODEPOINT = Map.of(
            "sword", '',
            "pickaxe", '',
            "bow", '',
            "helmet", '',
            "chestplate", '',
            "boots", '',
            "shield", '',
            "fishing_rod", '',
            "leggings", ''
    );

    /** "armor" (usable on any of the 4 armor pieces) shows every piece's icon, in the order worn
     *  top to bottom, instead of picking just one representative icon. */
    private static final java.util.List<String> ARMOR_PIECES =
            java.util.List.of("helmet", "chestplate", "leggings", "boots");

    private static final ResourceLocation ICON_FONT =
            ResourceLocation.fromNamespaceAndPath(CustomEnchantsMod.MODID, "icons");

    public static String get(String enchantId) {
        return BY_ID.get(enchantId);
    }

    /** Builds a one-character Component carrying the icon glyph for the given category, rendered
     *  in the mod's custom icon font - null if the category isn't mapped to a glyph. */
    private static MutableComponent glyph(String category) {
        Character codepoint = CODEPOINT.get(category);
        if (codepoint == null) return null;
        return Component.literal(String.valueOf(codepoint.charValue()))
                .setStyle(Style.EMPTY.withFont(ICON_FONT));
    }

    /** Builds the icon glyph(s) to show for the given category (as returned by {@link #get}):
     *  one glyph for a normal category, or all 4 armor-piece glyphs together for "armor" - empty
     *  if the category isn't mapped to anything. */
    public static java.util.List<MutableComponent> iconComponents(String category) {
        if ("armor".equals(category)) {
            java.util.List<MutableComponent> icons = new java.util.ArrayList<>();
            for (String piece : ARMOR_PIECES) {
                MutableComponent icon = glyph(piece);
                if (icon != null) icons.add(icon);
            }
            return icons;
        }
        MutableComponent icon = glyph(category);
        return icon == null ? java.util.List.of() : java.util.List.of(icon);
    }

    private EnchantUsageIcons() {}
}
