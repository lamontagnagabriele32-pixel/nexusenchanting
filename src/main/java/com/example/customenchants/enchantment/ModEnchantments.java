package com.example.customenchants.enchantment;

import com.example.customenchants.CustomEnchantsMod;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/**
 * All custom enchantments are DATA DRIVEN: their real definitions (max level, cost,
 * supported items, slots...) live as datapack JSON under
 * data/nexus_enchanting/enchantment/&lt;id&gt;.json (see /src/main/resources).
 *
 * This class only holds the {@link ResourceKey}s used to reference them from Java code
 * (event handlers, menus, tooltips) since NeoForge 1.21.1 enchantments are looked up
 * through the level's registry access rather than constructed directly.
 */
public final class ModEnchantments {

    private ModEnchantments() {}

    // All 15 enchantments live on the single Beyond Enchanting Table pool (see ModEnchantmentPool).
    public static final ResourceKey<Enchantment> LIGHTNING_STRIKE = key("lightning_strike");
    public static final ResourceKey<Enchantment> LIFE_STEAL = key("life_steal");
    public static final ResourceKey<Enchantment> CRITICAL_FORCE = key("critical_force");

    public static final ResourceKey<Enchantment> SHADOW_STEP = key("shadow_step");
    public static final ResourceKey<Enchantment> ECHO = key("echo");
    public static final ResourceKey<Enchantment> SOULBOUND = key("soulbound");

    public static final ResourceKey<Enchantment> HYDRODYNAMICS = key("hydrodynamics");
    public static final ResourceKey<Enchantment> AQUATIC_VISION = key("aquatic_vision");
    public static final ResourceKey<Enchantment> REGENERATION = key("regeneration");

    public static final ResourceKey<Enchantment> TIME_BREAK = key("time_break");
    public static final ResourceKey<Enchantment> VELOCITY = key("velocity");

    // --- Ocean theme ---
    public static final ResourceKey<Enchantment> UNDERTOW = key("undertow");
    public static final ResourceKey<Enchantment> TIDAL_STEP = key("tidal_step");
    public static final ResourceKey<Enchantment> DEPTHBOUND = key("depthbound");
    public static final ResourceKey<Enchantment> LEVIATHANS_WAKE = key("leviathans_wake");
    public static final ResourceKey<Enchantment> DREDGER = key("dredger");
    public static final ResourceKey<Enchantment> ABYSSAL_BOND = key("abyssal_bond");
    public static final ResourceKey<Enchantment> SALTBLOOD = key("saltblood");

    // --- Nether theme ---
    public static final ResourceKey<Enchantment> CINDERSTEP = key("cinderstep");
    public static final ResourceKey<Enchantment> HELLBOUND = key("hellbound");
    public static final ResourceKey<Enchantment> SOULFLARE = key("soulflare");
    public static final ResourceKey<Enchantment> MAGMAHEART = key("magmaheart");
    public static final ResourceKey<Enchantment> INFERNAL_RECALL = key("infernal_recall");
    public static final ResourceKey<Enchantment> PYROCLASM = key("pyroclasm");
    public static final ResourceKey<Enchantment> ASHBOUND = key("ashbound");

    // --- Nether theme (extra one-liners) ---
    public static final ResourceKey<Enchantment> PIGLIN_DECEPTION = key("piglin_deception");
    public static final ResourceKey<Enchantment> HELLBANE = key("hellbane");
    public static final ResourceKey<Enchantment> SOUL_FIRE_ASPECT = key("soul_fire_aspect");
    public static final ResourceKey<Enchantment> CORE_DESTRUCTION = key("core_destruction");
    public static final ResourceKey<Enchantment> WITHER_PROTECTION = key("wither_protection");
    public static final ResourceKey<Enchantment> PYRO_MENDING = key("pyro_mending");
    public static final ResourceKey<Enchantment> HELLFIRE = key("hellfire");
    public static final ResourceKey<Enchantment> OBSIDIAN_AEGIS = key("obsidian_aegis");
    public static final ResourceKey<Enchantment> INFERNAL_BARRAGE = key("infernal_barrage");

    // --- Void theme ---
    public static final ResourceKey<Enchantment> EVENT_HORIZON = key("event_horizon");
    public static final ResourceKey<Enchantment> NULLSTEP = key("nullstep");
    public static final ResourceKey<Enchantment> VOIDWALK = key("voidwalk");
    public static final ResourceKey<Enchantment> SINGULARITY = key("singularity");
    public static final ResourceKey<Enchantment> PHASE = key("phase");
    public static final ResourceKey<Enchantment> GRAVITY_WELL = key("gravity_well");
    public static final ResourceKey<Enchantment> ENDSTEP = key("endstep");

    // --- Skulk theme ---
    public static final ResourceKey<Enchantment> ECHOLOCATION = key("echolocation");
    public static final ResourceKey<Enchantment> SILENCE = key("silence");
    public static final ResourceKey<Enchantment> RESONANCE = key("resonance");
    public static final ResourceKey<Enchantment> DEEP_LISTENER = key("deep_listener");
    public static final ResourceKey<Enchantment> SCULKSTEP = key("sculkstep");
    public static final ResourceKey<Enchantment> VIBRANT_MARK = key("vibrant_mark");
    public static final ResourceKey<Enchantment> WARDENS_CHALLENGE = key("wardens_challenge");

    // --- Nexus theme ---
    public static final ResourceKey<Enchantment> REALITY_ANCHOR = key("reality_anchor");
    public static final ResourceKey<Enchantment> PARADOX = key("paradox");
    public static final ResourceKey<Enchantment> NEXUS_RESONANCE = key("nexus_resonance");

    // --- Ocean theme (extra one-liners; "Hydrodynamics" renamed to Waterpierce, already used) ---
    public static final ResourceKey<Enchantment> WATERPIERCE = key("waterpierce");
    public static final ResourceKey<Enchantment> BUBBLE_GUARD = key("bubble_guard");
    public static final ResourceKey<Enchantment> DEPTH_ANGLER = key("depth_angler");
    public static final ResourceKey<Enchantment> UPSTREAM = key("upstream");
    public static final ResourceKey<Enchantment> SINKING_STRIKE = key("sinking_strike");

    // --- Void theme (extra one-liners) ---
    public static final ResourceKey<Enchantment> GAZE_AVERSION = key("gaze_aversion");
    public static final ResourceKey<Enchantment> GRAVITY_STABILITY = key("gravity_stability");
    public static final ResourceKey<Enchantment> UPWARD_STRIKE = key("upward_strike");
    public static final ResourceKey<Enchantment> DIMENSIONAL_ANCHOR = key("dimensional_anchor");
    public static final ResourceKey<Enchantment> CHORUS_PIERCING = key("chorus_piercing");
    public static final ResourceKey<Enchantment> OBSIDIAN_SHATTER = key("obsidian_shatter");
    public static final ResourceKey<Enchantment> SHULKER_STANCE = key("shulker_stance");
    public static final ResourceKey<Enchantment> CHORUS_EVASION = key("chorus_evasion");
    public static final ResourceKey<Enchantment> VOID_SNIPE = key("void_snipe");
    public static final ResourceKey<Enchantment> ENDER_GAZE = key("ender_gaze");

    // --- Skulk theme (extra one-liners) ---
    public static final ResourceKey<Enchantment> SKULK_ADAPTATION = key("skulk_adaptation");
    public static final ResourceKey<Enchantment> SILENT_STEP = key("silent_step");
    public static final ResourceKey<Enchantment> SONIC_CLEAVE = key("sonic_cleave");
    public static final ResourceKey<Enchantment> CATALYST_ABSORPTION = key("catalyst_absorption");
    public static final ResourceKey<Enchantment> SILENT_TOUCH = key("silent_touch");
    public static final ResourceKey<Enchantment> LIFE_EROSION = key("life_erosion");

    // --- Nexus theme (extra one-liner; "Time Break" skipped, duplicates the existing enchant) ---
    public static final ResourceKey<Enchantment> BARRIER = key("barrier");
    public static final ResourceKey<Enchantment> LAST_STAND = key("last_stand");
    public static final ResourceKey<Enchantment> MAGNETIZE = key("magnetize");

    private static ResourceKey<Enchantment> key(String path) {
        return ResourceKey.create(net.minecraft.core.registries.Registries.ENCHANTMENT,
                ResourceLocation.fromNamespaceAndPath(CustomEnchantsMod.MODID, path));
    }

    /** Looks up an enchantment level on a stack, resolving the Holder through the entity's registry access. */
    public static int levelOn(LivingEntity entity, ResourceKey<Enchantment> key, ItemStack stack) {
        if (stack == null || !stack.isEnchanted()) return 0;
        HolderLookup.RegistryLookup<Enchantment> lookup =
                entity.level().registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
        Holder<Enchantment> holder = lookup.getOrThrow(key);
        return EnchantmentHelper.getItemEnchantmentLevel(holder, stack);
    }

    /** Looks up the highest level of an enchantment across an entity's equipped gear (e.g. armor pieces). */
    public static int levelOnEquipment(LivingEntity entity, ResourceKey<Enchantment> key) {
        HolderLookup.RegistryLookup<Enchantment> lookup =
                entity.level().registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
        Holder<Enchantment> holder = lookup.getOrThrow(key);
        int best = 0;
        for (var slot : net.minecraft.world.entity.EquipmentSlot.values()) {
            if (holder.value().matchingSlot(slot)) {
                ItemStack stack = entity.getItemBySlot(slot);
                best = Math.max(best, EnchantmentHelper.getItemEnchantmentLevel(holder, stack));
            }
        }
        return best;
    }
}
