package com.example.customenchants.event;

import com.example.customenchants.enchantment.ModEnchantments;
import com.example.customenchants.util.CooldownStore;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The 3 "Nexus" theme enchantments that had a full design in the doc (the other 2 numbered slots
 * in that section were empty). Nexus Resonance is heavily simplified from "senses OTHER enchanted
 * items nearby in the world" (very complex to scan generically) down to "senses which OTHER themes
 * are on your OWN equipped gear" - still thematically matches "combining with other domains", just
 * scoped to the player instead of the whole world.
 */
public class NexusThemeEnchantmentHandler {

    private record AnchorState(float health, int foodLevel, java.util.List<ItemStack> inventorySnapshot, long expiresAt) {}

    private static final Map<UUID, AnchorState> ANCHORS = new HashMap<>();
    private static final Map<UUID, Boolean> WAS_SNEAKING = new HashMap<>();
    private static final Map<UUID, Long> LAST_SNEAK_TAP = new HashMap<>();
    private static final Map<UUID, Deque<PositionSnapshot>> POSITION_HISTORY = new HashMap<>();

    private record PositionSnapshot(long tick, Vec3 pos) {}

    // ---------------------------------------------------------------- Paradox (cheat fatal damage once, rewind position)

    @SubscribeEvent
    public void onDamagePreParadox(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        int lvl = ModEnchantments.levelOnEquipment(player, ModEnchantments.PARADOX);
        if (lvl <= 0) return;
        if (player.getHealth() - event.getNewDamage() > 0) return; // not fatal, nothing to do

        long now = player.level().getGameTime();
        if (CooldownStore.isOnCooldown(player, "paradox", now)) return;

        Deque<PositionSnapshot> history = POSITION_HISTORY.get(player.getUUID());
        PositionSnapshot rewindTo = null;
        if (history != null) {
            for (PositionSnapshot snap : history) {
                if (now - snap.tick() >= 60) { rewindTo = snap; break; }
            }
        }

        event.setNewDamage(0);
        if (rewindTo != null) {
            player.teleportTo(rewindTo.pos().x, rewindTo.pos().y, rewindTo.pos().z);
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
        applyRealityAnchor(player);
        applyNexusResonance(player);
        applyBarrier(player);
    }

    private void applyBarrier(ServerPlayer player) {
        int lvl = ModEnchantments.levelOnEquipment(player, ModEnchantments.BARRIER);
        if (lvl <= 0 || player.tickCount % 5 != 0) return;
        double radius = 2.0 + lvl;
        var box = player.getBoundingBox().inflate(radius);
        for (net.minecraft.world.entity.projectile.Projectile projectile :
                player.level().getEntitiesOfClass(net.minecraft.world.entity.projectile.Projectile.class, box)) {
            if (projectile.getOwner() == player) continue;
            Vec3 away = projectile.position().subtract(player.position());
            if (away.lengthSqr() < 1.0E-4) away = new Vec3(1, 0, 0);
            projectile.setDeltaMovement(away.normalize().scale(projectile.getDeltaMovement().length()));
        }
    }

    private void trackPositionHistory(ServerPlayer player) {
        boolean hasParadox = ModEnchantments.levelOnEquipment(player, ModEnchantments.PARADOX) > 0;
        if (!hasParadox) return;
        Deque<PositionSnapshot> history = POSITION_HISTORY.computeIfAbsent(player.getUUID(), k -> new ArrayDeque<>());
        long now = player.level().getGameTime();
        history.addFirst(new PositionSnapshot(now, player.position()));
        while (history.size() > 120) history.removeLast(); // ~6 seconds at 20 ticks/s
    }

    private void applyRealityAnchor(ServerPlayer player) {
        int lvl = ModEnchantments.levelOnEquipment(player, ModEnchantments.REALITY_ANCHOR);
        if (lvl <= 0) return;

        boolean sneakingNow = player.isShiftKeyDown();
        boolean wasSneaking = WAS_SNEAKING.getOrDefault(player.getUUID(), false);
        WAS_SNEAKING.put(player.getUUID(), sneakingNow);
        if (wasSneaking || !sneakingNow) return;

        long now = player.level().getGameTime();
        Long lastTap = LAST_SNEAK_TAP.get(player.getUUID());
        LAST_SNEAK_TAP.put(player.getUUID(), now);
        if (lastTap == null || now - lastTap > 15) return;

        AnchorState existing = ANCHORS.get(player.getUUID());
        if (existing == null || now > existing.expiresAt()) {
            java.util.List<ItemStack> snapshot = new java.util.ArrayList<>();
            for (ItemStack stack : player.getInventory().items) snapshot.add(stack.copy());
            ANCHORS.put(player.getUUID(), new AnchorState(player.getHealth(), player.getFoodData().getFoodLevel(), snapshot, now + 20L * 60 * 5));
            if (player.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1, player.getZ(), 20, 0.3, 0.5, 0.3, 0.02);
            }
        } else {
            player.setHealth(existing.health());
            player.getFoodData().setFoodLevel(existing.foodLevel());
            for (int i = 0; i < player.getInventory().items.size() && i < existing.inventorySnapshot().size(); i++) {
                player.getInventory().items.set(i, existing.inventorySnapshot().get(i).copy());
            }
            ANCHORS.remove(player.getUUID());
            if (player.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1, player.getZ(), 30, 0.4, 0.6, 0.4, 0.03);
            }
        }
    }

    private void applyNexusResonance(ServerPlayer player) {
        int lvl = ModEnchantments.levelOnEquipment(player, ModEnchantments.NEXUS_RESONANCE);
        if (lvl <= 0 || player.tickCount % 40 != 0) return;

        boolean hasOcean = anyEquipped(player, ModEnchantments.HYDRODYNAMICS, ModEnchantments.UNDERTOW, ModEnchantments.SALTBLOOD);
        boolean hasNether = anyEquipped(player, ModEnchantments.CINDERSTEP, ModEnchantments.HELLBOUND, ModEnchantments.ASHBOUND);
        boolean hasVoid = anyEquipped(player, ModEnchantments.EVENT_HORIZON, ModEnchantments.PHASE, ModEnchantments.VOIDWALK);
        boolean hasSkulk = anyEquipped(player, ModEnchantments.ECHOLOCATION, ModEnchantments.RESONANCE, ModEnchantments.VIBRANT_MARK);

        if (hasOcean) player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 60, 0, true, false));
        if (hasNether) player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 60, 0, true, false));
        if (hasVoid) player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0, true, false));
        if (hasSkulk) player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 60, 0, true, false));
    }

    @SafeVarargs
    private final boolean anyEquipped(ServerPlayer player, net.minecraft.resources.ResourceKey<net.minecraft.world.item.enchantment.Enchantment>... keys) {
        for (var key : keys) {
            if (ModEnchantments.levelOnEquipment(player, key) > 0) return true;
        }
        return false;
    }
}
