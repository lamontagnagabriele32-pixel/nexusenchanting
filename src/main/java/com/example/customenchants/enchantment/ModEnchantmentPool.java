package com.example.customenchants.enchantment;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.enchantment.Enchantment;

import java.util.List;

/**
 * One pool of enchantments per physical enchanting table - exactly the 5 themes from the design
 * document (Ocean, Nether, Void, Skulk, Nexus). There is no separate "Arcane"/generic table: the
 * handful of original enchantments that predate the theming document (Lightning Strike, Shadow
 * Step, Magnetize...) have been folded into whichever of the 5 themes fits them best instead of
 * living on their own table.
 */
public final class ModEnchantmentPool {

    public static final int OCEAN = 0;
    public static final int NETHER = 1;
    public static final int VOID = 2;
    public static final int SKULK = 3;
    public static final int NEXUS = 4;

    public static final List<ResourceKey<Enchantment>> OCEAN_POOL = List.of(
            ModEnchantments.UNDERTOW,
            ModEnchantments.TIDAL_STEP,
            ModEnchantments.DEPTHBOUND,
            ModEnchantments.LEVIATHANS_WAKE,
            ModEnchantments.DREDGER,
            ModEnchantments.ABYSSAL_BOND,
            ModEnchantments.SALTBLOOD,
            ModEnchantments.WATERPIERCE,
            ModEnchantments.BUBBLE_GUARD,
            ModEnchantments.DEPTH_ANGLER,
            ModEnchantments.UPSTREAM,
            ModEnchantments.SINKING_STRIKE,
            ModEnchantments.HYDRODYNAMICS,
            ModEnchantments.AQUATIC_VISION
    );

    public static final List<ResourceKey<Enchantment>> NETHER_POOL = List.of(
            ModEnchantments.CINDERSTEP,
            ModEnchantments.HELLBOUND,
            ModEnchantments.SOULFLARE,
            ModEnchantments.MAGMAHEART,
            ModEnchantments.INFERNAL_RECALL,
            ModEnchantments.PYROCLASM,
            ModEnchantments.ASHBOUND,
            ModEnchantments.PIGLIN_DECEPTION,
            ModEnchantments.HELLBANE,
            ModEnchantments.SOUL_FIRE_ASPECT,
            ModEnchantments.CORE_DESTRUCTION,
            ModEnchantments.WITHER_PROTECTION,
            ModEnchantments.PYRO_MENDING,
            ModEnchantments.HELLFIRE,
            ModEnchantments.OBSIDIAN_AEGIS,
            ModEnchantments.INFERNAL_BARRAGE,
            // folded in from the old "Arcane" set - fire/aggression/soul themed
            ModEnchantments.LIFE_STEAL,
            ModEnchantments.CRITICAL_FORCE,
            ModEnchantments.SOULBOUND,
            ModEnchantments.REGENERATION
    );

    public static final List<ResourceKey<Enchantment>> VOID_POOL = List.of(
            ModEnchantments.EVENT_HORIZON,
            ModEnchantments.NULLSTEP,
            ModEnchantments.VOIDWALK,
            ModEnchantments.SINGULARITY,
            ModEnchantments.PHASE,
            ModEnchantments.GRAVITY_WELL,
            ModEnchantments.ENDSTEP,
            ModEnchantments.GAZE_AVERSION,
            ModEnchantments.GRAVITY_STABILITY,
            ModEnchantments.UPWARD_STRIKE,
            ModEnchantments.DIMENSIONAL_ANCHOR,
            ModEnchantments.CHORUS_PIERCING,
            ModEnchantments.OBSIDIAN_SHATTER,
            ModEnchantments.SHULKER_STANCE,
            ModEnchantments.CHORUS_EVASION,
            ModEnchantments.VOID_SNIPE,
            ModEnchantments.ENDER_GAZE,
            // folded in from the old "Arcane" set - teleport/gravity/momentum themed
            ModEnchantments.SHADOW_STEP,
            ModEnchantments.MAGNETIZE,
            ModEnchantments.VELOCITY,
            ModEnchantments.LIGHTNING_STRIKE
    );

    public static final List<ResourceKey<Enchantment>> SKULK_POOL = List.of(
            ModEnchantments.ECHOLOCATION,
            ModEnchantments.SILENCE,
            ModEnchantments.RESONANCE,
            ModEnchantments.DEEP_LISTENER,
            ModEnchantments.SCULKSTEP,
            ModEnchantments.VIBRANT_MARK,
            ModEnchantments.WARDENS_CHALLENGE,
            ModEnchantments.SKULK_ADAPTATION,
            ModEnchantments.SILENT_STEP,
            ModEnchantments.SONIC_CLEAVE,
            ModEnchantments.CATALYST_ABSORPTION,
            ModEnchantments.SILENT_TOUCH,
            ModEnchantments.LIFE_EROSION,
            // folded in from the old "Arcane" set - detection/stand-your-ground themed
            ModEnchantments.ECHO,
            ModEnchantments.LAST_STAND
    );

    public static final List<ResourceKey<Enchantment>> NEXUS_POOL = List.of(
            ModEnchantments.REALITY_ANCHOR,
            ModEnchantments.PARADOX,
            ModEnchantments.NEXUS_RESONANCE,
            ModEnchantments.BARRIER,
            // folded in from the old "Arcane" set - literally about bending time
            ModEnchantments.TIME_BREAK
    );

    /** All pools indexed exactly like the OCEAN/NETHER/VOID/SKULK/NEXUS constants above - keep in sync. */
    public static final List<List<ResourceKey<Enchantment>>> BY_INDEX = List.of(OCEAN_POOL, NETHER_POOL, VOID_POOL, SKULK_POOL, NEXUS_POOL);

    public static List<ResourceKey<Enchantment>> forIndex(int index) {
        return BY_INDEX.get(index);
    }

    private ModEnchantmentPool() {}
}
