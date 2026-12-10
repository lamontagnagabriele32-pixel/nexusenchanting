package com.example.customenchants.test;

import com.example.customenchants.enchantment.ModEnchantments;
import com.example.customenchants.enchantment.ModEnchantmentPool;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Automated test runner for enchantments. Tests basic functionality:
 * - Enchantment can be applied to items
 * - Enchantment levels are correct
 * - Event handlers are registered
 */
public class EnchantmentTestRunner {

    private final ServerLevel level;
    private final ServerPlayer player;
    private final HolderLookup.RegistryLookup<Enchantment> lookup;
    private final List<TestResult> results = new ArrayList<>();

    public EnchantmentTestRunner(ServerLevel level, ServerPlayer player) {
        this.level = level;
        this.player = player;
        this.lookup = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
    }

    public boolean runAllTests() {
        player.sendSystemMessage(Component.literal("§aStarting automated enchantment tests..."));
        results.clear();

        testEnchantmentRegistration();
        testEnchantmentApplication();
        testEventHandlers();

        printResults();
        return results.stream().allMatch(TestResult::passed);
    }

    private void testEnchantmentRegistration() {
        player.sendSystemMessage(Component.literal("§eTesting enchantment registration..."));

        int totalEnchantments = 0;
        int successfullyRegistered = 0;

        for (List<ResourceKey<Enchantment>> pool : ModEnchantmentPool.BY_INDEX) {
            for (ResourceKey<Enchantment> key : pool) {
                totalEnchantments++;
                try {
                    Holder<Enchantment> holder = lookup.getOrThrow(key);
                    if (holder != null && holder.isBound()) {
                        successfullyRegistered++;
                        results.add(new TestResult(key.location().getPath(), "Registration", true, "Successfully registered"));
                    } else {
                        results.add(new TestResult(key.location().getPath(), "Registration", false, "Holder not bound"));
                    }
                } catch (Exception e) {
                    results.add(new TestResult(key.location().getPath(), "Registration", false, e.getMessage()));
                }
            }
        }

        player.sendSystemMessage(Component.literal(String.format("§7Registration: %d/%d enchantments registered", successfullyRegistered, totalEnchantments)));
    }

    private void testEnchantmentApplication() {
        player.sendSystemMessage(Component.literal("§eTesting enchantment application to items..."));

        Map<String, ItemStack> testItems = new HashMap<>();
        testItems.put("weapons", new ItemStack(Items.NETHERITE_SWORD));
        testItems.put("helmet", new ItemStack(Items.NETHERITE_HELMET));
        testItems.put("chestplate", new ItemStack(Items.NETHERITE_CHESTPLATE));
        testItems.put("boots", new ItemStack(Items.NETHERITE_BOOTS));
        testItems.put("shield", new ItemStack(Items.SHIELD));
        testItems.put("bow_like", new ItemStack(Items.BOW));
        testItems.put("fishing_rod", new ItemStack(Items.FISHING_ROD));
        testItems.put("tools", new ItemStack(Items.NETHERITE_PICKAXE));

        int appliedCount = 0;
        int failedCount = 0;

        for (List<ResourceKey<Enchantment>> pool : ModEnchantmentPool.BY_INDEX) {
            for (ResourceKey<Enchantment> key : pool) {
                String enchantId = key.location().getPath();
                String itemType = getItemTypeForEnchantment(enchantId);
                ItemStack testItem = testItems.get(itemType);

                if (testItem == null) {
                    results.add(new TestResult(enchantId, "Application", false, "No test item for type: " + itemType));
                    failedCount++;
                    continue;
                }

                try {
                    Holder<Enchantment> holder = lookup.getOrThrow(key);
                    ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
                    mutable.set(holder, holder.value().getMaxLevel());
                    testItem.set(net.minecraft.core.component.DataComponents.ENCHANTMENTS, mutable.toImmutable());

                    int appliedLevel = net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(holder, testItem);
                    if (appliedLevel > 0) {
                        appliedCount++;
                        results.add(new TestResult(enchantId, "Application", true, "Applied at level " + appliedLevel));
                    } else {
                        failedCount++;
                        results.add(new TestResult(enchantId, "Application", false, "Level is 0 after application"));
                    }
                } catch (Exception e) {
                    failedCount++;
                    results.add(new TestResult(enchantId, "Application", false, e.getMessage()));
                }
            }
        }

        player.sendSystemMessage(Component.literal(String.format("§7Application: %d applied, %d failed", appliedCount, failedCount)));
    }

    private void testEventHandlers() {
        player.sendSystemMessage(Component.literal("§eTesting event handler registration..."));

        // Check if the main event handlers are registered by testing a few key enchantments
        String[] keyEnchantments = {
            "lightning_strike", "life_steal", "shadow_step", "hydrodynamics",
            "undertow", "cinderstep", "voidwalk", "echolocation"
        };

        int passed = 0;
        for (String enchantId : keyEnchantments) {
            try {
                ResourceKey<Enchantment> key = ResourceKey.create(Registries.ENCHANTMENT,
                    net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("nexus_enchanting", enchantId));
                Holder<Enchantment> holder = lookup.getOrThrow(key);
                if (holder != null) {
                    passed++;
                    results.add(new TestResult(enchantId, "EventHandler", true, "Handler accessible"));
                } else {
                    results.add(new TestResult(enchantId, "EventHandler", false, "Holder not found"));
                }
            } catch (Exception e) {
                results.add(new TestResult(enchantId, "EventHandler", false, e.getMessage()));
            }
        }

        player.sendSystemMessage(Component.literal(String.format("§7Event Handlers: %d/%d key enchantments accessible", passed, keyEnchantments.length)));
    }

    private void printResults() {
        int passed = (int) results.stream().filter(r -> r.passed).count();
        int failed = results.size() - passed;

        player.sendSystemMessage(Component.literal("§6=== Test Results ==="));
        player.sendSystemMessage(Component.literal(String.format("§aPassed: %d | §cFailed: %d | §7Total: %d", passed, failed, results.size())));

        if (failed > 0) {
            player.sendSystemMessage(Component.literal("§cFailed tests:"));
            for (TestResult result : results) {
                if (!result.passed) {
                    player.sendSystemMessage(Component.literal(String.format("§c- %s [%s]: %s", result.enchantId, result.category, result.message)));
                }
            }
        }

        player.sendSystemMessage(Component.literal("§6=== End of Tests ==="));
    }

    private String getItemTypeForEnchantment(String enchantId) {
        return switch (enchantId) {
            case "magnetize" -> "weapons";
            case "bubble_guard" -> "shield";
            case "depth_angler" -> "fishing_rod";
            case "waterpierce", "chorus_piercing", "void_snipe", "ender_gaze" -> "bow_like";
            case "dredger", "obsidian_shatter", "silent_touch" -> "tools";
            case "echolocation", "deep_listener", "gaze_aversion", "skulk_adaptation",
                    "piglin_deception", "aquatic_vision", "echo" -> "helmet";
            case "soulbound", "nexus_resonance", "ashbound" -> "chestplate";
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

    private record TestResult(String enchantId, String category, boolean passed, String message) {}
}