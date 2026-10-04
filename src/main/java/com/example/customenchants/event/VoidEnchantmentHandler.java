package com.example.customenchants.event;

import com.example.customenchants.enchantment.ModEnchantments;
import com.example.customenchants.util.CooldownStore;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * All 7 "Void" theme enchantments. Phase and Nullstep both reuse the same "find a safe spot,
 * never teleport into a solid block" safety check pattern already used for Shadow Step, rather
 * than true noclip movement (too risky - could trap the player inside blocks).
 */
public class VoidEnchantmentHandler {

    private static final Map<UUID, BlockPos> LAST_SOLID_GROUND = new HashMap<>();
    private static final Map<UUID, Boolean> WAS_SNEAKING = new HashMap<>();
    private static final Map<UUID, Long> LAST_SNEAK_TAP = new HashMap<>();
    private static final Map<UUID, Long> STILL_SINCE = new HashMap<>();
    private static final Map<UUID, Vec3> LAST_POS = new HashMap<>();
    private static final Map<UUID, Integer> HIT_STREAK = new HashMap<>();
    private static final Map<UUID, Long> LAST_HIT_TIME = new HashMap<>();
    private static final Map<UUID, BlockPos> ENDSTEP_ANCHOR = new HashMap<>();

    // ---------------------------------------------------------------- Voidwalk (return from the void)

    @SubscribeEvent
    public void onDamagePre(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        DamageSource source = event.getSource();
        if (!source.is(net.minecraft.world.damagesource.DamageTypes.FELL_OUT_OF_WORLD)) return;
        int lvl = ModEnchantments.levelOnEquipment(player, ModEnchantments.VOIDWALK);
        if (lvl <= 0) return;

        BlockPos safe = LAST_SOLID_GROUND.get(player.getUUID());
        if (safe == null) return;
        event.setNewDamage(0);
        player.teleportTo(safe.getX() + 0.5, safe.getY() + 1, safe.getZ() + 0.5);
        int xpLoss = Math.round(player.totalExperience * 0.15F);
        if (xpLoss > 0) player.giveExperiencePoints(-xpLoss);
        if (player.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.PORTAL, player.getX(), player.getY() + 1, player.getZ(), 30, 0.4, 0.5, 0.4, 0.02);
        }
    }

    // ---------------------------------------------------------------- Gravity Well (sneak+attack pulls nearby enemies)

    @SubscribeEvent
    public void onDamageDealtGravityWell(LivingDamageEvent.Post event) {
        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof ServerPlayer attacker)) return;
        if (!attacker.isShiftKeyDown()) return;
        int lvl = ModEnchantments.levelOn(attacker, ModEnchantments.GRAVITY_WELL, attacker.getMainHandItem());
        if (lvl <= 0) return;

        LivingEntity victim = event.getEntity();
        double radius = 2.0 + lvl;
        AABB box = victim.getBoundingBox().inflate(radius);
        for (LivingEntity nearby : attacker.level().getEntitiesOfClass(LivingEntity.class, box)) {
            if (nearby == attacker || nearby == victim) continue;
            Vec3 pull = victim.position().subtract(nearby.position());
            if (pull.lengthSqr() < 1.0E-4) continue;
            nearby.setDeltaMovement(nearby.getDeltaMovement().add(pull.normalize().scale(0.25)));
            nearby.hurtMarked = true;
        }
        if (attacker.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.PORTAL, victim.getX(), victim.getY() + 1, victim.getZ(), 20, 0.3, 0.3, 0.3, 0.01);
        }
    }

    // ---------------------------------------------------------------- Singularity (hit streak -> pull then burst)

    @SubscribeEvent
    public void onDamageDealtSingularity(LivingDamageEvent.Post event) {
        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof ServerPlayer attacker)) return;
        int lvl = ModEnchantments.levelOn(attacker, ModEnchantments.SINGULARITY, attacker.getMainHandItem());
        if (lvl <= 0) return;
        LivingEntity victim = event.getEntity();
        long now = attacker.level().getGameTime();

        UUID key = victim.getUUID();
        long lastHit = LAST_HIT_TIME.getOrDefault(key, 0L);
        int streak = (now - lastHit < 60) ? HIT_STREAK.getOrDefault(key, 0) + 1 : 1;
        HIT_STREAK.put(key, streak);
        LAST_HIT_TIME.put(key, now);

        double radius = 4.0;
        AABB box = victim.getBoundingBox().inflate(radius);
        if (streak < 5) {
            // Bugfix: this branch pulled nearby mobs but never set hurtMarked, so the server never
            // bothered re-syncing their velocity to clients - the pull was happening, it just wasn't
            // visible, which is almost certainly why this "didn't seem to work". Gravity Well (the
            // enchant this one most resembles) already set hurtMarked correctly; this now matches it.
            boolean anyPulled = false;
            for (LivingEntity nearby : attacker.level().getEntitiesOfClass(LivingEntity.class, box)) {
                if (nearby == attacker || nearby == victim) continue;
                Vec3 pull = victim.position().subtract(nearby.position());
                if (pull.lengthSqr() < 1.0E-4) continue;
                nearby.setDeltaMovement(nearby.getDeltaMovement().add(pull.normalize().scale(0.12)));
                nearby.hurtMarked = true;
                anyPulled = true;
            }
            // small per-hit feedback so the building anomaly is visible before it collapses on streak 5,
            // not just on the final burst
            if (anyPulled && attacker.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.PORTAL, victim.getX(), victim.getY() + 1, victim.getZ(), 4 + streak, 0.15, 0.2, 0.15, 0.01);
            }
        } else {
            for (LivingEntity nearby : attacker.level().getEntitiesOfClass(LivingEntity.class, box)) {
                if (nearby == attacker) continue;
                Vec3 away = nearby.position().subtract(victim.position());
                if (away.lengthSqr() < 1.0E-4) away = new Vec3(1, 0, 0);
                nearby.setDeltaMovement(nearby.getDeltaMovement().add(away.normalize().scale(0.8)).add(0, 0.3, 0));
                nearby.hurtMarked = true;
            }
            HIT_STREAK.put(key, 0);
            if (attacker.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.EXPLOSION, victim.getX(), victim.getY() + 1, victim.getZ(), 1, 0, 0, 0, 0);
            }
        }
    }

    // ---------------------------------------------------------------- per-tick: ground tracking, Event Horizon, Nullstep, Phase, Endstep

    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Pre event) {
        ServerPlayer player = event.getEntity() instanceof ServerPlayer sp ? sp : null;
        if (player == null) return;

        if (player.onGround()) {
            LAST_SOLID_GROUND.put(player.getUUID(), player.blockPosition().immutable());
        }

        applyEventHorizon(player);
        applyNullstep(player);
        applyPhase(player);
        applyEndstep(player);
    }

    private final Map<UUID, Boolean> wasOnGround = new HashMap<>();
    private final Map<UUID, Long> lastJumpTap = new HashMap<>();

    private void applyEndstep(ServerPlayer player) {
        int lvl = ModEnchantments.levelOnEquipment(player, ModEnchantments.ENDSTEP);
        if (lvl <= 0) return;

        boolean onGroundNow = player.onGround();
        boolean wasGround = wasOnGround.getOrDefault(player.getUUID(), true);
        wasOnGround.put(player.getUUID(), onGroundNow);
        boolean justJumped = wasGround && !onGroundNow && player.getDeltaMovement().y > 0.3;
        if (!justJumped) return;

        long now = player.level().getGameTime();
        Long lastTap = lastJumpTap.get(player.getUUID());
        lastJumpTap.put(player.getUUID(), now);
        if (lastTap == null || now - lastTap > 15) return;

        BlockPos anchor = ENDSTEP_ANCHOR.get(player.getUUID());
        if (anchor == null) {
            ENDSTEP_ANCHOR.put(player.getUUID(), player.blockPosition().immutable());
            if (player.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.REVERSE_PORTAL, player.getX(), player.getY() + 1, player.getZ(), 20, 0.3, 0.5, 0.3, 0.02);
            }
        } else {
            player.teleportTo(anchor.getX() + 0.5, anchor.getY(), anchor.getZ() + 0.5);
            ENDSTEP_ANCHOR.remove(player.getUUID());
            if (player.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.PORTAL, player.getX(), player.getY() + 1, player.getZ(), 25, 0.3, 0.5, 0.3, 0.02);
            }
        }
    }

    private void applyEventHorizon(ServerPlayer player) {
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        int lvl = ModEnchantments.levelOn(player, ModEnchantments.EVENT_HORIZON, chest);
        if (lvl <= 0 || !player.isShiftKeyDown()) return;

        double radius = 2.0 + lvl;
        AABB box = player.getBoundingBox().inflate(radius);
        long time = player.level().getGameTime();
        for (ItemEntity item : player.level().getEntitiesOfClass(ItemEntity.class, box)) {
            double dist = item.position().distanceTo(player.position());
            if (dist < 0.5) continue;
            // orbit: tangential velocity around the player instead of a straight pull-in
            Vec3 toPlayer = player.position().subtract(item.position()).normalize();
            Vec3 tangent = new Vec3(-toPlayer.z, 0, toPlayer.x);
            item.setDeltaMovement(item.getDeltaMovement().add(tangent.scale(0.05)).add(toPlayer.scale(0.01)));
        }
    }

    private void applyNullstep(ServerPlayer player) {
        int lvl = ModEnchantments.levelOnEquipment(player, ModEnchantments.NULLSTEP);
        if (lvl <= 0) return;
        handleDoubleSneak(player, "nullstep", 200, () -> {
            Vec3 look = player.getLookAngle();
            Vec3 target = player.position().add(look.scale(4));
            AABB destBox = player.getBoundingBox().move(look.scale(4));
            if (player.level().noCollision(player, destBox)) {
                player.teleportTo(target.x, target.y, target.z);
                player.fallDistance = 0;
                if (player.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.REVERSE_PORTAL, player.getX(), player.getY() + 1, player.getZ(), 15, 0.2, 0.3, 0.2, 0.02);
                }
            }
        });
    }

    private void applyPhase(ServerPlayer player) {
        int lvl = ModEnchantments.levelOnEquipment(player, ModEnchantments.PHASE);
        if (lvl <= 0) return;
        Vec3 pos = player.position();
        Vec3 last = LAST_POS.get(player.getUUID());
        LAST_POS.put(player.getUUID(), pos);
        long now = player.level().getGameTime();

        boolean stayedStill = last != null && last.distanceToSqr(pos) < 0.01;
        if (!stayedStill) {
            STILL_SINCE.put(player.getUUID(), now);
            return;
        }
        long since = STILL_SINCE.getOrDefault(player.getUUID(), now);
        if (now - since < 60) return; // must stand still for ~3s before this arms

        // Armed: if the player is pushing into a wall, let them through to the first safe spot.
        Vec3 look = player.getLookAngle();
        int maxBlocks = 1 + lvl;
        for (int d = 1; d <= maxBlocks + 2; d++) {
            Vec3 candidate = pos.add(look.scale(d));
            AABB box = player.getBoundingBox().move(look.scale(d));
            if (player.level().noCollision(player, box) && d > 1) {
                player.teleportTo(candidate.x, candidate.y, candidate.z);
                STILL_SINCE.put(player.getUUID(), now); // re-arm timer, requires standing still again
                if (player.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.PORTAL, player.getX(), player.getY() + 1, player.getZ(), 15, 0.2, 0.4, 0.2, 0.02);
                }
                return;
            }
        }
    }

    /** Endstep: leaves a return echo at your position after Nullstep teleports you; interact-free -
     *  double-sneak again within the window teleports you back to the marked spot. */
    private void handleDoubleSneak(ServerPlayer player, String mechanic, int windowExpiryTicks, Runnable onDoubleTap) {
        boolean sneakingNow = player.isShiftKeyDown();
        boolean wasSneaking = WAS_SNEAKING.getOrDefault(player.getUUID(), false);
        WAS_SNEAKING.put(player.getUUID(), sneakingNow);
        if (wasSneaking || !sneakingNow) return;

        long now = player.level().getGameTime();
        Long lastTap = LAST_SNEAK_TAP.get(player.getUUID());
        LAST_SNEAK_TAP.put(player.getUUID(), now);
        if (lastTap != null && now - lastTap <= 10) {
            onDoubleTap.run();
        }
    }
}
