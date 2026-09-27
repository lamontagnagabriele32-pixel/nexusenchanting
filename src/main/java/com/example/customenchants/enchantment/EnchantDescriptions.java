package com.example.customenchants.enchantment;

import java.util.Map;

/**
 * Short one-line descriptions for every enchantment in this mod, shown in item tooltips while
 * holding Shift (see client.EnchantmentTooltipHandler). Keyed by the enchantment's path (the part
 * after the ':' in its id, e.g. "lightning_strike"), not the full ResourceLocation, since that's
 * all ModEnchantments/the JSON files need to look one up.
 */
public final class EnchantDescriptions {

    public static final Map<String, String> BY_ID = Map.ofEntries(
            // Ocean
            Map.entry("undertow", "Hitting an enemy in water pulls them toward you."),
            Map.entry("tidal_step", "Sprinting in water gives a forward burst (cooldown)."),
            Map.entry("depthbound", "Deeper underwater unlocks more effects in sequence."),
            Map.entry("leviathans_wake", "Swimming fast pushes nearby mobs/boats; glows them."),
            Map.entry("dredger", "Mining underwater may pull nearby dropped items to you."),
            Map.entry("abyssal_bond", "Underwater in the dark, your hits knock back harder."),
            Map.entry("saltblood", "Taking damage underwater reveals nearby aquatic mobs."),
            Map.entry("waterpierce", "Arrows keep their speed while flying through water."),
            Map.entry("bubble_guard", "Blocking with a shield restores some air."),
            Map.entry("depth_angler", "Fishing in deeper water improves treasure odds."),
            Map.entry("upstream", "Cancels the push from flowing water."),
            Map.entry("sinking_strike", "Hitting an enemy in water pushes them down."),
            Map.entry("hydrodynamics", "Increases swimming speed."),
            Map.entry("aquatic_vision", "Night vision and water breathing while submerged."),

            // Nether
            Map.entry("cinderstep", "Walking over lava bridges it with temporary obsidian."),
            Map.entry("hellbound", "Negates one fire hit, then long cooldown."),
            Map.entry("soulflare", "Kills may leave a flame; walking through empowers your next hit."),
            Map.entry("magmaheart", "Near lava, damage taken is stored as Heat, released on your next hit."),
            Map.entry("infernal_recall", "Double-crouch to mark a spot, double-crouch again to return."),
            Map.entry("pyroclasm", "Landing a big fall in the Nether launches nearby mobs, clears your fire."),
            Map.entry("ashbound", "Survive one death in the Nether; long cooldown."),
            Map.entry("piglin_deception", "Piglins can't hurt you."),
            Map.entry("hellbane", "Bonus damage to fire-immune mobs (Blaze, Wither...)."),
            Map.entry("soul_fire_aspect", "Ignites the target and deals bonus damage."),
            Map.entry("core_destruction", "Slimes/Magma Cubes killed don't split (still drop loot)."),
            Map.entry("wither_protection", "Slowly heals while you have the Wither effect."),
            Map.entry("pyro_mending", "Fire damage slowly repairs your armor."),
            Map.entry("hellfire", "Consecutive hits stack bonus damage that decays over time."),
            Map.entry("obsidian_aegis", "Taking damage stacks temporary bonus armor."),
            Map.entry("infernal_barrage", "Chance to trigger a second automatic hit."),
            Map.entry("life_steal", "Heals you for a percent of damage dealt."),
            Map.entry("critical_force", "Boosts damage on real critical hits."),
            Map.entry("soulbound", "Keeps a percent of your XP on death."),
            Map.entry("regeneration", "Slowly heals when you haven't taken damage recently."),

            // Void
            Map.entry("event_horizon", "Sneaking makes nearby dropped items orbit you."),
            Map.entry("nullstep", "Double-crouch for a short forward teleport (never into walls)."),
            Map.entry("voidwalk", "Falling into the void returns you to solid ground, costs some XP."),
            Map.entry("singularity", "Repeated hits on one target pull enemies in, then blast them out."),
            Map.entry("phase", "Standing still lets your next move phase safely through one wall."),
            Map.entry("gravity_well", "Sneak + attack pulls nearby enemies toward your target."),
            Map.entry("endstep", "Double-jump to mark a spot, double-jump again to return."),
            Map.entry("gaze_aversion", "Endermen can't hurt you."),
            Map.entry("gravity_stability", "Slows your ascent under Levitation."),
            Map.entry("upward_strike", "Launches the hit enemy into the air."),
            Map.entry("dimensional_anchor", "Chance to heavily slow the hit enemy."),
            Map.entry("chorus_piercing", "Arrows keep flying through the first enemy hit."),
            Map.entry("obsidian_shatter", "Faster mining on very hard blocks (obsidian and harder)."),
            Map.entry("shulker_stance", "Reduces damage taken while sneaking."),
            Map.entry("chorus_evasion", "Chance to teleport away and negate incoming damage."),
            Map.entry("void_snipe", "Arrows snap instantly to their impact point."),
            Map.entry("ender_gaze", "Arrows steer toward the nearest enemy in flight."),
            Map.entry("shadow_step", "Press V for a short teleport forward (cooldown)."),
            Map.entry("magnetize", "Block/mob drops go straight to your inventory. No Infinity."),
            Map.entry("velocity", "Increases your walking/sprinting speed."),
            Map.entry("lightning_strike", "Chance to call down lightning on the hit enemy."),

            // Skulk
            Map.entry("echolocation", "Sneaking briefly glows nearby entities."),
            Map.entry("resonance", "Taking damage/mining charges a bonus hit with knockback."),
            Map.entry("deep_listener", "Plays a warning sound when hostiles are near."),
            Map.entry("vibrant_mark", "Marks a hit enemy; it glows periodically for a while."),
            Map.entry("wardens_challenge", "Longer you go undamaged, more bonus damage vs a Warden."),
            Map.entry("skulk_adaptation", "Counters Darkness with brief night vision pulses."),
            Map.entry("sonic_cleave", "Bonus damage scaling with the target's armor value."),
            Map.entry("catalyst_absorption", "Instant XP on kill, plus more XP dropped."),
            Map.entry("life_erosion", "The hit enemy heals less for a while."),
            Map.entry("echo", "Warns you (and glows) nearby hostile mobs."),
            Map.entry("last_stand", "Low health triggers a Resistance+Speed buff (cooldown)."),
            Map.entry("silence", "Meant to reduce vibrations from moving - not yet working (no clean hook)."),
            Map.entry("sculkstep", "Meant to hide you from Sculk Sensors - not yet working (no clean hook)."),
            Map.entry("silent_step", "Meant to silence footsteps - not yet working (no clean hook)."),
            Map.entry("silent_touch", "Meant to silence block/item sounds - not yet working (no clean hook)."),

            // Nexus
            Map.entry("reality_anchor", "Double-crouch to save health/hunger/inventory, again to restore."),
            Map.entry("paradox", "Cancels one fatal hit and rewinds your position a few seconds."),
            Map.entry("nexus_resonance", "Other themed enchants on your gear grant a small matching bonus."),
            Map.entry("barrier", "Deflects incoming projectiles near you."),
            Map.entry("time_break", "Chance to heavily slow the hit enemy.")
    );

    public static String get(String id) {
        return BY_ID.get(id);
    }

    private EnchantDescriptions() {}
}
