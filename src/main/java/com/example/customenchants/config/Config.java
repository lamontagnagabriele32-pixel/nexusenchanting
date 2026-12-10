package com.example.customenchants.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Common config: every tunable/balance value, plus a per-enchantment enable switch. Grouped
 * thematically (combat / stealth-defense / movement-sustain) purely for readability - all
 * enchantments live on the single Beyond Enchanting Table, see ModEnchantmentPool.
 */
public final class Config {

    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.DoubleValue LIGHTNING_STRIKE_CHANCE_1;
    public static final ModConfigSpec.DoubleValue LIGHTNING_STRIKE_CHANCE_2;
    public static final ModConfigSpec.DoubleValue LIGHTNING_STRIKE_CHANCE_3;
    public static final ModConfigSpec.IntValue LIGHTNING_STRIKE_COOLDOWN_TICKS;
    public static final ModConfigSpec.DoubleValue LIFE_STEAL_PERCENT_1;
    public static final ModConfigSpec.DoubleValue LIFE_STEAL_PERCENT_2;
    public static final ModConfigSpec.DoubleValue LIFE_STEAL_PERCENT_3;
    public static final ModConfigSpec.DoubleValue CRITICAL_FORCE_BONUS_PER_LEVEL;
    public static final ModConfigSpec.IntValue TIME_BREAK_DURATION_1;
    public static final ModConfigSpec.IntValue TIME_BREAK_DURATION_2;
    public static final ModConfigSpec.IntValue TIME_BREAK_DURATION_3;
    public static final ModConfigSpec.DoubleValue TIME_BREAK_CHANCE_1;
    public static final ModConfigSpec.DoubleValue TIME_BREAK_CHANCE_2;
    public static final ModConfigSpec.DoubleValue TIME_BREAK_CHANCE_3;

    public static final ModConfigSpec.IntValue SHADOW_STEP_DISTANCE_1;
    public static final ModConfigSpec.IntValue SHADOW_STEP_DISTANCE_2;
    public static final ModConfigSpec.IntValue SHADOW_STEP_DISTANCE_3;
    public static final ModConfigSpec.IntValue SHADOW_STEP_COOLDOWN_1;
    public static final ModConfigSpec.IntValue SHADOW_STEP_COOLDOWN_2;
    public static final ModConfigSpec.IntValue SHADOW_STEP_COOLDOWN_3;
    public static final ModConfigSpec.IntValue ECHO_RANGE_PER_LEVEL;
    public static final ModConfigSpec.DoubleValue SOULBOUND_XP_KEPT_PER_LEVEL;
    public static final ModConfigSpec.DoubleValue LAST_STAND_HEALTH_THRESHOLD;
    public static final ModConfigSpec.IntValue LAST_STAND_COOLDOWN_TICKS;
    public static final ModConfigSpec.IntValue LAST_STAND_DURATION_TICKS;
    public static final ModConfigSpec.IntValue REALITY_ANCHOR_COOLDOWN_TICKS;

    public static final ModConfigSpec.DoubleValue HYDRODYNAMICS_BONUS_PER_LEVEL;
    public static final ModConfigSpec.IntValue REGENERATION_NO_DAMAGE_TICKS;
    public static final ModConfigSpec.DoubleValue VELOCITY_BONUS_PER_LEVEL;

    public static final ModConfigSpec.DoubleValue UNDERTOW_PULL_PER_LEVEL;
    public static final ModConfigSpec.DoubleValue TIDAL_STEP_BURST_PER_LEVEL;
    public static final ModConfigSpec.IntValue TIDAL_STEP_COOLDOWN_TICKS;
    public static final ModConfigSpec.IntValue DEPTHBOUND_DEEP_THRESHOLD;
    public static final ModConfigSpec.IntValue DEPTHBOUND_VERY_DEEP_THRESHOLD;
    public static final ModConfigSpec.IntValue DEPTHBOUND_EXTREME_THRESHOLD;
    public static final ModConfigSpec.DoubleValue LEVIATHANS_WAKE_RADIUS;
    public static final ModConfigSpec.DoubleValue LEVIATHANS_WAKE_SPEED_THRESHOLD;
    public static final ModConfigSpec.DoubleValue DREDGER_RADIUS_PER_LEVEL;
    public static final ModConfigSpec.DoubleValue DREDGER_CHANCE_PER_LEVEL;
    public static final ModConfigSpec.DoubleValue ABYSSAL_BOND_KNOCKBACK_BONUS;
    public static final ModConfigSpec.DoubleValue SALTBLOOD_RADIUS;
    public static final ModConfigSpec.IntValue SALTBLOOD_DURATION_TICKS;

    public static final ModConfigSpec.IntValue CINDERSTEP_DURATION_PER_LEVEL;
    public static final ModConfigSpec.IntValue HELLBOUND_COOLDOWN_TICKS;
    public static final ModConfigSpec.IntValue HELLBOUND_IMMUNITY_TICKS;
    public static final ModConfigSpec.IntValue SOULFLARE_MARKER_LIFETIME_TICKS;
    public static final ModConfigSpec.IntValue SOULFLARE_PRIMED_WINDOW_TICKS;
    public static final ModConfigSpec.IntValue SOULFLARE_BURN_TICKS;
    public static final ModConfigSpec.DoubleValue MAGMAHEART_MAX_HEAT;
    public static final ModConfigSpec.DoubleValue MAGMAHEART_STORE_RATIO;
    public static final ModConfigSpec.DoubleValue PYROCLASM_MIN_FALL_DISTANCE;
    public static final ModConfigSpec.IntValue ASHBOUND_DURATION_TICKS;
    public static final ModConfigSpec.IntValue ASHBOUND_COOLDOWN_TICKS;

    public static final ModConfigSpec.BooleanValue ENABLE_LIGHTNING_STRIKE;
    public static final ModConfigSpec.BooleanValue ENABLE_LIFE_STEAL;
    public static final ModConfigSpec.BooleanValue ENABLE_CRITICAL_FORCE;
    public static final ModConfigSpec.BooleanValue ENABLE_TIME_BREAK;
    public static final ModConfigSpec.BooleanValue ENABLE_MAGNETIZE;
    public static final ModConfigSpec.BooleanValue ENABLE_SHADOW_STEP;
    public static final ModConfigSpec.BooleanValue ENABLE_ECHO;
    public static final ModConfigSpec.BooleanValue ENABLE_SOULBOUND;
    public static final ModConfigSpec.BooleanValue ENABLE_LAST_STAND;
    public static final ModConfigSpec.BooleanValue ENABLE_HYDRODYNAMICS;
    public static final ModConfigSpec.BooleanValue ENABLE_AQUATIC_VISION;
    public static final ModConfigSpec.BooleanValue ENABLE_REGENERATION;
    public static final ModConfigSpec.BooleanValue ENABLE_VELOCITY;

    public static final ModConfigSpec.BooleanValue ENABLE_UNDERTOW;
    public static final ModConfigSpec.BooleanValue ENABLE_TIDAL_STEP;
    public static final ModConfigSpec.BooleanValue ENABLE_DEPTHBOUND;
    public static final ModConfigSpec.BooleanValue ENABLE_LEVIATHANS_WAKE;
    public static final ModConfigSpec.BooleanValue ENABLE_DREDGER;
    public static final ModConfigSpec.BooleanValue ENABLE_ABYSSAL_BOND;
    public static final ModConfigSpec.BooleanValue ENABLE_SALTBLOOD;

    public static final ModConfigSpec.BooleanValue ENABLE_CINDERSTEP;
    public static final ModConfigSpec.BooleanValue ENABLE_HELLBOUND;
    public static final ModConfigSpec.BooleanValue ENABLE_SOULFLARE;
    public static final ModConfigSpec.BooleanValue ENABLE_MAGMAHEART;
    public static final ModConfigSpec.BooleanValue ENABLE_INFERNAL_RECALL;
    public static final ModConfigSpec.BooleanValue ENABLE_PYROCLASM;
    public static final ModConfigSpec.BooleanValue ENABLE_ASHBOUND;

    public static final ModConfigSpec.BooleanValue ENABLE_REALITY_ANCHOR;
    public static final ModConfigSpec.BooleanValue ENABLE_PARADOX;
    public static final ModConfigSpec.BooleanValue ENABLE_NEXUS_RESONANCE;
    public static final ModConfigSpec.BooleanValue ENABLE_BARRIER;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();

        b.comment("Combat group: Lightning Strike, Life Steal, Critical Force, Time Break, Magnetize").push("arcane");
        LIGHTNING_STRIKE_CHANCE_1 = b.defineInRange("lightningStrikeChanceLevel1", 0.15, 0, 1);
        LIGHTNING_STRIKE_CHANCE_2 = b.defineInRange("lightningStrikeChanceLevel2", 0.25, 0, 1);
        LIGHTNING_STRIKE_CHANCE_3 = b.defineInRange("lightningStrikeChanceLevel3", 0.40, 0, 1);
        LIGHTNING_STRIKE_COOLDOWN_TICKS = b.defineInRange("lightningStrikeCooldownTicks", 30, 0, 200);
        LIFE_STEAL_PERCENT_1 = b.defineInRange("lifeStealPercentLevel1", 0.05, 0, 1);
        LIFE_STEAL_PERCENT_2 = b.defineInRange("lifeStealPercentLevel2", 0.08, 0, 1);
        LIFE_STEAL_PERCENT_3 = b.defineInRange("lifeStealPercentLevel3", 0.12, 0, 1);
        CRITICAL_FORCE_BONUS_PER_LEVEL = b.defineInRange("criticalForceBonusPerLevel", 0.15, 0, 2);
        TIME_BREAK_DURATION_1 = b.defineInRange("timeBreakDurationTicksLevel1", 30, 0, 400);
        TIME_BREAK_DURATION_2 = b.defineInRange("timeBreakDurationTicksLevel2", 50, 0, 400);
        TIME_BREAK_DURATION_3 = b.defineInRange("timeBreakDurationTicksLevel3", 80, 0, 400);
        TIME_BREAK_CHANCE_1 = b.defineInRange("timeBreakChanceLevel1", 0.20, 0, 1);
        TIME_BREAK_CHANCE_2 = b.defineInRange("timeBreakChanceLevel2", 0.30, 0, 1);
        TIME_BREAK_CHANCE_3 = b.defineInRange("timeBreakChanceLevel3", 0.40, 0, 1);
        b.pop();

        b.comment("Stealth/defense group: Shadow Step, Echo, Soulbound, Last Stand").push("shadow");
        SHADOW_STEP_DISTANCE_1 = b.defineInRange("shadowStepDistanceLevel1", 3, 1, 32);
        SHADOW_STEP_DISTANCE_2 = b.defineInRange("shadowStepDistanceLevel2", 5, 1, 32);
        SHADOW_STEP_DISTANCE_3 = b.defineInRange("shadowStepDistanceLevel3", 7, 1, 32);
        SHADOW_STEP_COOLDOWN_1 = b.defineInRange("shadowStepCooldownTicksLevel1", 200, 0, 6000);
        SHADOW_STEP_COOLDOWN_2 = b.defineInRange("shadowStepCooldownTicksLevel2", 160, 0, 6000);
        SHADOW_STEP_COOLDOWN_3 = b.defineInRange("shadowStepCooldownTicksLevel3", 120, 0, 6000);
        ECHO_RANGE_PER_LEVEL = b.defineInRange("echoRangePerLevel", 6, 1, 64);
        SOULBOUND_XP_KEPT_PER_LEVEL = b.defineInRange("soulboundXpKeptPerLevel", 0.25, 0, 1);
        LAST_STAND_HEALTH_THRESHOLD = b.defineInRange("lastStandHealthThresholdPercent", 0.25, 0, 1);
        LAST_STAND_COOLDOWN_TICKS = b.defineInRange("lastStandCooldownTicks", 1200, 0, 24000);
        LAST_STAND_DURATION_TICKS = b.defineInRange("lastStandDurationTicks", 150, 0, 2000);
        REALITY_ANCHOR_COOLDOWN_TICKS = b.defineInRange("realityAnchorCooldownTicks", 300, 0, 12000);
        b.pop();

        b.comment("Movement/sustain group: Hydrodynamics, Aquatic Vision, Regeneration, Velocity").push("aquatic");
        HYDRODYNAMICS_BONUS_PER_LEVEL = b.defineInRange("hydrodynamicsBonusPerLevel", 0.15, 0, 2);
        REGENERATION_NO_DAMAGE_TICKS = b.defineInRange("regenerationNoDamageTicks", 100, 1, 2000);
        VELOCITY_BONUS_PER_LEVEL = b.defineInRange("velocityBonusPerLevel", 0.10, 0, 2);
        b.pop();

        b.comment("Ocean theme: Undertow, Tidal Step, Depthbound, Leviathan's Wake, Dredger, Abyssal Bond, Saltblood").push("ocean");
        UNDERTOW_PULL_PER_LEVEL = b.defineInRange("undertowPullPerLevel", 0.55, 0, 3);
        TIDAL_STEP_BURST_PER_LEVEL = b.defineInRange("tidalStepBurstPerLevel", 0.35, 0, 3);
        TIDAL_STEP_COOLDOWN_TICKS = b.defineInRange("tidalStepCooldownTicks", 60, 0, 1200);
        DEPTHBOUND_DEEP_THRESHOLD = b.defineInRange("depthboundDeepThreshold", 10, 0, 200);
        DEPTHBOUND_VERY_DEEP_THRESHOLD = b.defineInRange("depthboundVeryDeepThreshold", 25, 0, 200);
        DEPTHBOUND_EXTREME_THRESHOLD = b.defineInRange("depthboundExtremeThreshold", 40, 0, 200);
        LEVIATHANS_WAKE_RADIUS = b.defineInRange("leviathansWakeRadius", 3.0, 0, 16);
        LEVIATHANS_WAKE_SPEED_THRESHOLD = b.defineInRange("leviathansWakeSpeedThreshold", 0.05, 0, 2);
        DREDGER_RADIUS_PER_LEVEL = b.defineInRange("dredgerRadiusPerLevel", 2.0, 0, 16);
        DREDGER_CHANCE_PER_LEVEL = b.defineInRange("dredgerChancePerLevel", 0.20, 0, 1);
        ABYSSAL_BOND_KNOCKBACK_BONUS = b.defineInRange("abyssalBondKnockbackBonus", 0.9, 0, 3);
        SALTBLOOD_RADIUS = b.defineInRange("saltbloodRadius", 12.0, 0, 64);
        SALTBLOOD_DURATION_TICKS = b.defineInRange("saltbloodDurationTicks", 100, 0, 1200);
        b.pop();

        b.comment("Nether theme: Cinderstep, Hellbound, Soulflare, Magmaheart, Infernal Recall, Pyroclasm, Ashbound").push("nether");
        CINDERSTEP_DURATION_PER_LEVEL = b.defineInRange("cinderstepDurationTicksPerLevel", 60, 1, 600);
        HELLBOUND_COOLDOWN_TICKS = b.defineInRange("hellboundCooldownTicks", 2400, 0, 24000);
        HELLBOUND_IMMUNITY_TICKS = b.defineInRange("hellboundImmunityTicks", 100, 0, 1200);
        SOULFLARE_MARKER_LIFETIME_TICKS = b.defineInRange("soulflareMarkerLifetimeTicks", 200, 20, 2000);
        SOULFLARE_PRIMED_WINDOW_TICKS = b.defineInRange("soulflarePrimedWindowTicks", 200, 20, 2000);
        SOULFLARE_BURN_TICKS = b.defineInRange("soulflareBurnTicks", 80, 0, 1200);
        MAGMAHEART_MAX_HEAT = b.defineInRange("magmaheartMaxHeat", 12.0, 0, 60);
        MAGMAHEART_STORE_RATIO = b.defineInRange("magmaheartStoreRatio", 0.5, 0, 1);
        PYROCLASM_MIN_FALL_DISTANCE = b.defineInRange("pyroclasmMinFallDistance", 5.0, 1, 50);
        ASHBOUND_DURATION_TICKS = b.defineInRange("ashboundDurationTicks", 100, 20, 1200);
        ASHBOUND_COOLDOWN_TICKS = b.defineInRange("ashboundCooldownTicks", 24000, 0, 100000);
        b.pop();

        b.comment("Master switches - disable any enchantment mechanic without removing the enchantment itself").push("enabled");
        ENABLE_LIGHTNING_STRIKE = b.define("lightningStrike", true);
        ENABLE_LIFE_STEAL = b.define("lifeSteal", true);
        ENABLE_CRITICAL_FORCE = b.define("criticalForce", true);
        ENABLE_TIME_BREAK = b.define("timeBreak", true);
        ENABLE_MAGNETIZE = b.define("magnetize", true);
        ENABLE_SHADOW_STEP = b.define("shadowStep", true);
        ENABLE_ECHO = b.define("echo", true);
        ENABLE_SOULBOUND = b.define("soulbound", true);
        ENABLE_LAST_STAND = b.define("lastStand", true);
        ENABLE_HYDRODYNAMICS = b.define("hydrodynamics", true);
        ENABLE_AQUATIC_VISION = b.define("aquaticVision", true);
        ENABLE_REGENERATION = b.define("regeneration", true);
        ENABLE_VELOCITY = b.define("velocity", true);
        ENABLE_UNDERTOW = b.define("undertow", true);
        ENABLE_TIDAL_STEP = b.define("tidalStep", true);
        ENABLE_DEPTHBOUND = b.define("depthbound", true);
        ENABLE_LEVIATHANS_WAKE = b.define("leviathansWake", true);
        ENABLE_DREDGER = b.define("dredger", true);
        ENABLE_ABYSSAL_BOND = b.define("abyssalBond", true);
        ENABLE_SALTBLOOD = b.define("saltblood", true);

        ENABLE_CINDERSTEP = b.define("cinderstep", true);
        ENABLE_HELLBOUND = b.define("hellbound", true);
        ENABLE_SOULFLARE = b.define("soulflare", true);
        ENABLE_MAGMAHEART = b.define("magmaheart", true);
        ENABLE_INFERNAL_RECALL = b.define("infernalRecall", true);
        ENABLE_PYROCLASM = b.define("pyroclasm", true);
        ENABLE_ASHBOUND = b.define("ashbound", true);
        b.pop();

        b.comment("Nexus theme: Reality Anchor, Paradox, Nexus Resonance, Barrier, Time Break").push("nexus");
        ENABLE_REALITY_ANCHOR = b.define("realityAnchor", true);
        ENABLE_PARADOX = b.define("paradox", true);
        ENABLE_NEXUS_RESONANCE = b.define("nexusResonance", true);
        ENABLE_BARRIER = b.define("barrier", true);
        // ENABLE_TIME_BREAK is defined in the master switches section above
        b.pop();

        SPEC = b.build();
    }
}
