package com.example.customenchants.datagen;

import com.example.customenchants.CustomEnchantsMod;
import com.example.customenchants.block.ModBlocks;
import com.example.customenchants.item.ModItems;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.LanguageProvider;

/**
 * Demonstrates the datagen path for translations (en_us). The it_it.json shipped in
 * src/main/resources/assets was hand-authored for full linguistic control.
 */
public class ModLanguageProvider extends LanguageProvider {

    public ModLanguageProvider(PackOutput output) {
        super(output, CustomEnchantsMod.MODID, "en_us");
    }

    @Override
    protected void addTranslations() {
        add(ModItems.OCEAN_CRYSTAL.get(), "Ocean Crystal");
        add(ModBlocks.OCEAN_ENCHANTING_TABLE.get(), "Arcane Enchanting Table");
        add(ModBlocks.NETHER_ENCHANTING_TABLE.get(), "Nether Enchanting Table");
        add(ModBlocks.VOID_ENCHANTING_TABLE.get(), "Void Enchanting Table");
        add(ModBlocks.SKULK_ENCHANTING_TABLE.get(), "Skulk Enchanting Table");
        add(ModBlocks.NEXUS_ENCHANTING_TABLE.get(), "Nexus Enchanting Table");

        add("enchantment.nexus_enchanting.lightning_strike", "Lightning Strike");
        add("enchantment.nexus_enchanting.life_steal", "Life Steal");
        add("enchantment.nexus_enchanting.critical_force", "Critical Force");
        add("enchantment.nexus_enchanting.time_break", "Time Break");
        add("enchantment.nexus_enchanting.magnetize", "Magnetize");
        add("enchantment.nexus_enchanting.shadow_step", "Shadow Step");
        add("enchantment.nexus_enchanting.echo", "Echo");
        add("enchantment.nexus_enchanting.soulbound", "Soulbound");
        add("enchantment.nexus_enchanting.last_stand", "Last Stand");
        add("enchantment.nexus_enchanting.hydrodynamics", "Hydrodynamics");
        add("enchantment.nexus_enchanting.aquatic_vision", "Aquatic Vision");
        add("enchantment.nexus_enchanting.regeneration", "Regeneration");
        add("enchantment.nexus_enchanting.velocity", "Velocity");
        add("enchantment.nexus_enchanting.cinderstep", "Cinderstep");
        add("enchantment.nexus_enchanting.hellbound", "Hellbound");
        add("enchantment.nexus_enchanting.soulflare", "Soulflare");
        add("enchantment.nexus_enchanting.magmaheart", "Magmaheart");
        add("enchantment.nexus_enchanting.infernal_recall", "Infernal Recall");
        add("enchantment.nexus_enchanting.pyroclasm", "Pyroclasm");
        add("enchantment.nexus_enchanting.ashbound", "Ashbound");
        add("enchantment.nexus_enchanting.piglin_deception", "Piglin Deception");
        add("enchantment.nexus_enchanting.hellbane", "Hellbane");
        add("enchantment.nexus_enchanting.soul_fire_aspect", "Soul Fire Aspect");
        add("enchantment.nexus_enchanting.core_destruction", "Core Destruction");
        add("enchantment.nexus_enchanting.wither_protection", "Wither Protection");
        add("enchantment.nexus_enchanting.pyro_mending", "Pyro Mending");
        add("enchantment.nexus_enchanting.hellfire", "Hellfire");
        add("enchantment.nexus_enchanting.obsidian_aegis", "Obsidian Aegis");
        add("enchantment.nexus_enchanting.infernal_barrage", "Infernal Barrage");
        add("enchantment.nexus_enchanting.event_horizon", "Event Horizon");
        add("enchantment.nexus_enchanting.nullstep", "Nullstep");
        add("enchantment.nexus_enchanting.voidwalk", "Voidwalk");
        add("enchantment.nexus_enchanting.singularity", "Singularity");
        add("enchantment.nexus_enchanting.phase", "Phase");
        add("enchantment.nexus_enchanting.gravity_well", "Gravity Well");
        add("enchantment.nexus_enchanting.endstep", "Endstep");
        add("enchantment.nexus_enchanting.echolocation", "Echolocation");
        add("enchantment.nexus_enchanting.silence", "Silence");
        add("enchantment.nexus_enchanting.resonance", "Resonance");
        add("enchantment.nexus_enchanting.deep_listener", "Deep Listener");
        add("enchantment.nexus_enchanting.sculkstep", "Sculkstep");
        add("enchantment.nexus_enchanting.vibrant_mark", "Vibrant Mark");
        add("enchantment.nexus_enchanting.wardens_challenge", "Warden's Challenge");
        add("enchantment.nexus_enchanting.reality_anchor", "Reality Anchor");
        add("enchantment.nexus_enchanting.paradox", "Paradox");
        add("enchantment.nexus_enchanting.nexus_resonance", "Nexus Resonance");
        add("enchantment.nexus_enchanting.waterpierce", "Waterpierce");
        add("enchantment.nexus_enchanting.bubble_guard", "Bubble Guard");
        add("enchantment.nexus_enchanting.depth_angler", "Depth Angler");
        add("enchantment.nexus_enchanting.upstream", "Upstream");
        add("enchantment.nexus_enchanting.sinking_strike", "Sinking Strike");
        add("enchantment.nexus_enchanting.gaze_aversion", "Gaze Aversion");
        add("enchantment.nexus_enchanting.gravity_stability", "Gravity Stability");
        add("enchantment.nexus_enchanting.upward_strike", "Upward Strike");
        add("enchantment.nexus_enchanting.dimensional_anchor", "Dimensional Anchor");
        add("enchantment.nexus_enchanting.chorus_piercing", "Chorus Piercing");
        add("enchantment.nexus_enchanting.obsidian_shatter", "Obsidian Shatter");
        add("enchantment.nexus_enchanting.shulker_stance", "Shulker Stance");
        add("enchantment.nexus_enchanting.chorus_evasion", "Chorus Evasion");
        add("enchantment.nexus_enchanting.void_snipe", "Void Snipe");
        add("enchantment.nexus_enchanting.ender_gaze", "Ender Gaze");
        add("enchantment.nexus_enchanting.skulk_adaptation", "Skulk Adaptation");
        add("enchantment.nexus_enchanting.silent_step", "Silent Step");
        add("enchantment.nexus_enchanting.sonic_cleave", "Sonic Cleave");
        add("enchantment.nexus_enchanting.catalyst_absorption", "Catalyst Absorption");
        add("enchantment.nexus_enchanting.silent_touch", "Silent Touch");
        add("enchantment.nexus_enchanting.life_erosion", "Life Erosion");
        add("enchantment.nexus_enchanting.barrier", "Barrier");
        add("enchantment.nexus_enchanting.undertow", "Undertow");
        add("enchantment.nexus_enchanting.tidal_step", "Tidal Step");
        add("enchantment.nexus_enchanting.depthbound", "Depthbound");
        add("enchantment.nexus_enchanting.leviathans_wake", "Leviathan's Wake");
        add("enchantment.nexus_enchanting.dredger", "Dredger");
        add("enchantment.nexus_enchanting.abyssal_bond", "Abyssal Bond");
        add("enchantment.nexus_enchanting.saltblood", "Saltblood");
        add("key.categories.nexus_enchanting", "Nexus Enchanting");
        add("key.nexus_enchanting.shadow_step", "Shadow Step");
    }
}
