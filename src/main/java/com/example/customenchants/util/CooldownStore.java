package com.example.customenchants.util;

import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Lightweight server-side cooldown tracker keyed by (entityUUID, mechanicId) -> tick when it expires.
 * Used for mechanics that are not plain item-use cooldowns (Shadow Step, Lightning Strike per-target,
 * Last Stand, Miner Rush buff decay...). Cleared entries are lazily evicted on access.
 */
public final class CooldownStore {

    private static final Map<String, Long> COOLDOWNS = new HashMap<>();

    private CooldownStore() {}

    private static String keyFor(UUID uuid, String mechanic) {
        return uuid + ":" + mechanic;
    }

    public static boolean isOnCooldown(LivingEntity entity, String mechanic, long currentGameTime) {
        Long expiry = COOLDOWNS.get(keyFor(entity.getUUID(), mechanic));
        return expiry != null && currentGameTime < expiry;
    }

    public static void setCooldown(LivingEntity entity, String mechanic, long currentGameTime, int durationTicks) {
        COOLDOWNS.put(keyFor(entity.getUUID(), mechanic), currentGameTime + durationTicks);
    }

    /** Per-target cooldown, e.g. Lightning Strike should not re-trigger on the same victim every tick. */
    public static boolean isOnCooldownPair(UUID a, UUID b, String mechanic, long currentGameTime) {
        Long expiry = COOLDOWNS.get(a + ":" + b + ":" + mechanic);
        return expiry != null && currentGameTime < expiry;
    }

    public static void setCooldownPair(UUID a, UUID b, String mechanic, long currentGameTime, int durationTicks) {
        COOLDOWNS.put(a + ":" + b + ":" + mechanic, currentGameTime + durationTicks);
    }

    public static void clearEntity(UUID uuid) {
        COOLDOWNS.keySet().removeIf(k -> k.startsWith(uuid.toString()));
    }

    public static long getRemainingCooldown(LivingEntity entity, String mechanic, long currentGameTime) {
        Long expiry = COOLDOWNS.get(keyFor(entity.getUUID(), mechanic));
        if (expiry == null) return 0;
        return Math.max(0, expiry - currentGameTime);
    }
}
