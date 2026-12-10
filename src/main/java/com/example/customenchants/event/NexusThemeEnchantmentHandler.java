package com.example.customenchants.event;

import com.example.customenchants.config.Config;
import com.example.customenchants.enchantment.ModEnchantmentPool;
import com.example.customenchants.enchantment.ModEnchantments;
import com.example.customenchants.util.CooldownStore;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class NexusThemeEnchantmentHandler {

    private record AnchorState(float health, int foodLevel, List<ItemStack> inventorySnapshot, long expiresAt) {}

    private static final Map<UUID, AnchorState> ANCHORS = new HashMap<>();
    private static final Map<UUID, Deque<PositionSnapshot>> POSITION_HISTORY = new HashMap<>();

    private static final String ANCHOR_DATA_KEY = "nexus_enchanting_reality_anchor";

    private record PositionSnapshot(ResourceKey<Level> dimension, long tick, Vec3 pos) {}

    // ---------------------------------------------------------------- Paradox (cheat fatal damage once, rewind position)

    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
    public void onDamagePreParadox(LivingDamageEvent.Pre event) {
        if (!Config.ENABLE_PARADOX.get()) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        int lvl = ModEnchantments.levelOnEquipment(player, ModEnchantments.PARADOX);
        if (lvl <= 0) return;
        if (event.getNewDamage() < player.getHealth() + player.getAbsorptionAmount()) return;

        long now = player.level().getGameTime();
        if (CooldownStore.isOnCooldown(player, "paradox", now)) return;

        Deque<PositionSnapshot> history = POSITION_HISTORY.get(player.getUUID());
        PositionSnapshot rewindTo = null;
        if (history != null) {
            for (PositionSnapshot snap : history) {
                if (snap.dimension().equals(player.level().dimension()) && now - snap.tick() >= 60) {
                    var level = player.serverLevel();
                    var block = net.minecraft.core.BlockPos.containing(snap.pos());
                    if (level.hasChunkAt(block) && level.getWorldBorder().isWithinBounds(block)
                            && level.getBlockState(block.below()).isFaceSturdy(level, block.below(), net.minecraft.core.Direction.UP)
                            && level.noCollision(player, player.getBoundingBox().move(snap.pos().subtract(player.position())))) {
                        rewindTo = snap;
                        break;
                    }
                }
            }
        }

        event.setNewDamage(0);
        if (rewindTo != null) {
            player.teleportTo(rewindTo.pos().x, rewindTo.pos().y, rewindTo.pos().z);
            player.resetFallDistance();
        }
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 4, false, true));
        CooldownStore.setCooldown(player, "paradox", now, 36000);
        if (player.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.REVERSE_PORTAL, player.getX(), player.getY() + 1, player.getZ(), 40, 0.4, 0.6, 0.4, 0.03);
        }
    }

    // ---------------------------------------------------------------- per-tick: position history, Reality Anchor, Nexus Resonance

    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Pre event) {
        ServerPlayer player = event.getEntity() instanceof ServerPlayer sp ? sp : null;
        if (player == null) return;

        trackPositionHistory(player);
        applyNexusResonance(player);
        applyBarrier(player);
    }

    private void applyBarrier(ServerPlayer player) {
        if (!Config.ENABLE_BARRIER.get()) return;
        int lvl = ModEnchantments.levelOnEquipment(player, ModEnchantments.BARRIER);
        if (lvl <= 0 || player.tickCount % 5 != 0) return;
        double radius = 2.0 + lvl;
        var box = player.getBoundingBox().inflate(radius);
        for (net.minecraft.world.entity.projectile.Projectile projectile :
                player.level().getEntitiesOfClass(net.minecraft.world.entity.projectile.Projectile.class, box)) {
            if (projectile.getOwner() == player) continue;
            Vec3 away = projectile.position().subtract(player.getBoundingBox().getCenter());
            Vec3 velocity = projectile.getDeltaMovement();
            if (away.lengthSqr() < 1.0E-4 || velocity.dot(away) >= 0) continue;
            projectile.setDeltaMovement(away.normalize().scale(velocity.length()));
            projectile.hurtMarked = true;
        }
    }

    private void trackPositionHistory(ServerPlayer player) {
        boolean hasParadox = Config.ENABLE_PARADOX.get()
                && ModEnchantments.levelOnEquipment(player, ModEnchantments.PARADOX) > 0;
        if (!hasParadox) {
            POSITION_HISTORY.remove(player.getUUID());
            return;
        }
        Deque<PositionSnapshot> history = POSITION_HISTORY.computeIfAbsent(player.getUUID(), k -> new ArrayDeque<>());
        long now = player.level().getGameTime();
        if (player.onGround()) history.addFirst(new PositionSnapshot(player.level().dimension(), now, player.position()));
        while (!history.isEmpty() && (now < history.getLast().tick() || now - history.getLast().tick() > 120)) {
            history.removeLast();
        } // ~6 seconds at 20 ticks/s
    }

    public static void tryRealityAnchor(ServerPlayer player) {
        if (!Config.ENABLE_REALITY_ANCHOR.get()) return;
        int lvl = ModEnchantments.levelOnEquipment(player, ModEnchantments.REALITY_ANCHOR);
        if (lvl <= 0) return;

        long now = player.level().getGameTime();

        // Load anchor from persistent data if not in memory
        AnchorState existing = ANCHORS.get(player.getUUID());
        if (existing == null) {
            existing = loadAnchorFromPlayer(player);
            if (existing != null) {
                ANCHORS.put(player.getUUID(), existing);
            }
        }

        // Check cooldown - prevent both save and restore during cooldown
        if (CooldownStore.isOnCooldown(player, "reality_anchor", now)) {
            long remaining = CooldownStore.getRemainingCooldown(player, "reality_anchor", now);
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                    "enchantment.nexus_enchanting.reality_anchor.cooldown", remaining / 20), true);
            return;
        }

        // Prevent multiple overlapping saved states - if we have a valid anchor, must restore first
        if (existing != null && now <= existing.expiresAt()) {
            // Restore existing anchor
            player.setHealth(existing.health());
            player.getFoodData().setFoodLevel(existing.foodLevel());
            restoreInventoryOrder(player.getInventory().items, existing.inventorySnapshot());
            ANCHORS.remove(player.getUUID());
            clearAnchorFromPlayer(player);
            if (player.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1, player.getZ(), 30, 0.4, 0.6, 0.4, 0.03);
            }
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable("enchantment.nexus_enchanting.reality_anchor.restored"), true);
            // Set cooldown after restore
            CooldownStore.setCooldown(player, "reality_anchor", now, Config.REALITY_ANCHOR_COOLDOWN_TICKS.get());
        } else {
            // Save new anchor state (only if no valid existing anchor or it expired)
            List<ItemStack> snapshot = new ArrayList<>();
            for (ItemStack stack : player.getInventory().items) snapshot.add(stack.copy());
            AnchorState newState = new AnchorState(player.getHealth(), player.getFoodData().getFoodLevel(), snapshot, now + 20L * 60 * 5);
            ANCHORS.put(player.getUUID(), newState);
            saveAnchorToPlayer(player, newState);
            if (player.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1, player.getZ(), 20, 0.3, 0.5, 0.3, 0.02);
            }
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable("enchantment.nexus_enchanting.reality_anchor.saved"), true);
            // Also set cooldown on save to prevent rapid save/restore cycles
            CooldownStore.setCooldown(player, "reality_anchor", now, Config.REALITY_ANCHOR_COOLDOWN_TICKS.get());
        }
    }

    private static AnchorState loadAnchorFromPlayer(ServerPlayer player) {
        var tag = player.getPersistentData();
        if (!tag.contains(ANCHOR_DATA_KEY, net.minecraft.nbt.Tag.TAG_COMPOUND)) return null;
        var compound = tag.getCompound(ANCHOR_DATA_KEY);
        float health = compound.getFloat("health");
        int food = compound.getInt("food");
        long expiresAt = compound.getLong("expiresAt");
        List<ItemStack> inventory = new ArrayList<>();
        var list = compound.getList("inventory", net.minecraft.nbt.Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            var itemTag = list.getCompound(i);
            ItemStack stack = ItemStack.parseOptional(player.registryAccess(), itemTag);
            inventory.add(stack);
        }
        return new AnchorState(health, food, inventory, expiresAt);
    }

    private static void saveAnchorToPlayer(ServerPlayer player, AnchorState state) {
        var compound = new CompoundTag();
        compound.putFloat("health", state.health());
        compound.putInt("food", state.foodLevel());
        compound.putLong("expiresAt", state.expiresAt());
        var list = new ListTag();
        for (ItemStack stack : state.inventorySnapshot()) {
            list.add(stack.saveOptional(player.registryAccess()));
        }
        compound.put("inventory", list);
        player.getPersistentData().put(ANCHOR_DATA_KEY, compound);
    }

    private static void clearAnchorFromPlayer(ServerPlayer player) {
        player.getPersistentData().remove(ANCHOR_DATA_KEY);
    }

    private static void restoreInventoryOrder(List<ItemStack> inventory, List<ItemStack> snapshot) {
        // Match against the items currently owned. The snapshot cannot recreate transferred or consumed items.
        boolean[] placed = new boolean[inventory.size()];
        for (int slot = 0; slot < Math.min(inventory.size(), snapshot.size()); slot++) {
            ItemStack wanted = snapshot.get(slot);
            if (ItemStack.matches(inventory.get(slot), wanted)) {
                placed[slot] = true;
                continue;
            }
            if (wanted.isEmpty()) continue;
            for (int source = 0; source < inventory.size(); source++) {
                if (!placed[source] && ItemStack.matches(inventory.get(source), wanted)) {
                    Collections.swap(inventory, slot, source);
                    placed[slot] = true;
                    break;
                }
            }
        }
    }

    private void applyNexusResonance(ServerPlayer player) {
        if (!Config.ENABLE_NEXUS_RESONANCE.get()) return;
        int level = ModEnchantments.levelOnEquipment(player, ModEnchantments.NEXUS_RESONANCE);
        if (level <= 0 || player.tickCount % 40 != 0) return;

        if (hasEquippedTheme(player, ModEnchantmentPool.OCEAN)) {
            player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 60, 0, true, false));
        }
        if (hasEquippedTheme(player, ModEnchantmentPool.NETHER)) {
            player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 60, 0, true, false));
        }
        if (hasEquippedTheme(player, ModEnchantmentPool.VOID)) {
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0, true, false));
        }
        if (hasEquippedTheme(player, ModEnchantmentPool.SKULK)) {
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 60, 0, true, false));
        }
    }

    private static boolean hasEquippedTheme(ServerPlayer player, int theme) {
        var pool = ModEnchantmentPool.forIndex(theme);
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            for (var enchantment : player.getItemBySlot(slot).getEnchantments().keySet()) {
                if (enchantment.value().matchingSlot(slot) && enchantment.unwrapKey().filter(pool::contains).isPresent()) {
                    return true;
                }
            }
        }
        return false;
    }
}
