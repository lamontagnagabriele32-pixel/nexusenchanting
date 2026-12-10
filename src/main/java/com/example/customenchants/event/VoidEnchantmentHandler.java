package com.example.customenchants.event;

import com.example.customenchants.enchantment.ModEnchantments;
import com.example.customenchants.util.CooldownStore;
import com.example.customenchants.util.ExperienceMath;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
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

    private static final Map<UUID, GlobalPos> LAST_SOLID_GROUND = new HashMap<>();
    private static final Map<UUID, PhaseState> PHASE_STATES = new HashMap<>();
    private static final Map<UUID, HitStreak> SINGULARITY_HITS = new HashMap<>();

    private record PhaseState(ResourceKey<Level> dimension, Vec3 origin, long since) {}
    private record HitStreak(UUID target, int count, long lastHit) {}
    private static final Map<UUID, GlobalPos> ENDSTEP_ANCHOR = new HashMap<>();

    // ---------------------------------------------------------------- Voidwalk (return from the void)

    @SubscribeEvent
    public void onDamagePre(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        DamageSource source = event.getSource();
        if (!source.is(net.minecraft.world.damagesource.DamageTypes.FELL_OUT_OF_WORLD)) return;
        int lvl = ModEnchantments.levelOnEquipment(player, ModEnchantments.VOIDWALK);
        if (lvl <= 0) return;

        var savedGround = LAST_SOLID_GROUND.get(player.getUUID());
        if (savedGround == null || !savedGround.dimension().equals(player.level().dimension())) return;
        BlockPos safe = savedGround.pos();
        if (!player.level().hasChunkAt(safe)
                || player.level().getBlockState(safe.below()).getCollisionShape(player.level(), safe.below()).isEmpty()) return;
        Vec3 landing = Vec3.atBottomCenterOf(safe);
        if (!player.level().noCollision(player, player.getBoundingBox().move(landing.subtract(player.position())))) return;
        event.setNewDamage(0);
        player.teleportTo(landing.x, landing.y, landing.z);
        player.resetFallDistance();
        int xpLoss = Math.round(ExperienceMath.currentPoints(player.experienceLevel, player.experienceProgress) * 0.15F);
        if (xpLoss > 0) player.giveExperiencePoints(-xpLoss);
        if (player.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.PORTAL, player.getX(), player.getY() + 1, player.getZ(), 30, 0.4, 0.5, 0.4, 0.02);
        }
    }

    // ---------------------------------------------------------------- Gravity Well (sneak+attack pulls nearby enemies)

    @SubscribeEvent
    public void onDamageDealtGravityWell(LivingDamageEvent.Post event) {
        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof ServerPlayer attacker) || source.getDirectEntity() != attacker || event.getNewDamage() <= 0) return;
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
        if (!(source.getEntity() instanceof ServerPlayer attacker) || source.getDirectEntity() != attacker || event.getNewDamage() <= 0) return;
        int lvl = ModEnchantments.levelOn(attacker, ModEnchantments.SINGULARITY, attacker.getMainHandItem());
        if (lvl <= 0) return;
        LivingEntity victim = event.getEntity();
        long now = attacker.level().getGameTime();

        UUID key = attacker.getUUID();
        HitStreak previous = SINGULARITY_HITS.get(key);
        int streak = previous != null && previous.target().equals(victim.getUUID())
                && now >= previous.lastHit() && now - previous.lastHit() < 60 ? previous.count() + 1 : 1;
        SINGULARITY_HITS.put(key, new HitStreak(victim.getUUID(), streak, now));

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
            SINGULARITY_HITS.remove(key);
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

        if (player.onGround() && ModEnchantments.levelOnEquipment(player, ModEnchantments.VOIDWALK) > 0) {
            LAST_SOLID_GROUND.put(player.getUUID(), GlobalPos.of(player.level().dimension(), player.blockPosition().immutable()));
        }

        applyEventHorizon(player);
        trackPhase(player);
    }

    public static void tryEndstep(ServerPlayer player) {
        if (ModEnchantments.levelOnEquipment(player, ModEnchantments.ENDSTEP) <= 0) return;
        var anchor = ENDSTEP_ANCHOR.get(player.getUUID());
        if (anchor == null || !anchor.dimension().equals(player.level().dimension())) {
            ENDSTEP_ANCHOR.put(player.getUUID(), GlobalPos.of(player.level().dimension(), player.blockPosition().immutable()));
            if (player.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.REVERSE_PORTAL, player.getX(), player.getY() + 1, player.getZ(), 20, 0.3, 0.5, 0.3, 0.02);
            }
        } else {
            if (!player.level().hasChunkAt(anchor.pos())
                    || !player.level().getWorldBorder().isWithinBounds(anchor.pos())) return;
            Vec3 landing = Vec3.atBottomCenterOf(anchor.pos());
            if (!player.level().noCollision(player, player.getBoundingBox().move(landing.subtract(player.position())))) return;
            player.teleportTo(landing.x, landing.y, landing.z);
            player.resetFallDistance();
            ENDSTEP_ANCHOR.remove(player.getUUID());
            if (player.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.PORTAL, player.getX(), player.getY() + 1, player.getZ(), 25, 0.3, 0.5, 0.3, 0.02);
            }
        }
    }

    private void applyEventHorizon(ServerPlayer player) {
        int lvl = ModEnchantments.levelOnEquipment(player, ModEnchantments.EVENT_HORIZON);
        if (lvl <= 0 || !player.isShiftKeyDown()) return;

        // Run every tick for smoother animation, but with optimized processing
        double radius = 2.0 + lvl;
        AABB box = player.getBoundingBox().inflate(radius);
        Vec3 playerPos = player.position();

        // Limit processing to avoid packet/entity update spam - max 32 items per tick
        int processed = 0;
        final int MAX_PER_TICK = 32;

        for (ItemEntity item : player.level().getEntitiesOfClass(ItemEntity.class, box)) {
            if (processed++ >= MAX_PER_TICK) break;

            double dist = item.position().distanceTo(playerPos);
            if (dist < 0.5) continue;

            // Orbit: tangential velocity around the player instead of a straight pull-in
            Vec3 toPlayer = playerPos.subtract(item.position()).normalize();
            Vec3 tangent = new Vec3(-toPlayer.z, 0, toPlayer.x);

            // Smoother interpolation - combine current velocity with target orbit velocity
            Vec3 currentVel = item.getDeltaMovement();
            // Calculate ideal orbit speed based on level and distance
            double orbitSpeed = 0.06 + lvl * 0.015;
            double pullStrength = 0.015 + lvl * 0.005;
            Vec3 targetVel = tangent.scale(orbitSpeed).add(toPlayer.scale(pullStrength));

            // Use a consistent lerp factor for smoother interpolation (0.25 = 4 ticks to converge)
            double lerpFactor = 0.25;
            item.setDeltaMovement(currentVel.scale(1 - lerpFactor).add(targetVel.scale(lerpFactor)));

            // Add slight vertical bobbing for visual interest
            double heightOffset = Math.sin(player.level().getGameTime() * 0.1 + dist * 0.5) * 0.02;
            item.setDeltaMovement(item.getDeltaMovement().add(0, heightOffset, 0));
        }
    }

    public static void tryNullstep(ServerPlayer player) {
        if (ModEnchantments.levelOnEquipment(player, ModEnchantments.NULLSTEP) <= 0) return;
        long now = player.level().getGameTime();
        if (CooldownStore.isOnCooldown(player, "nullstep", now)) return;
        Vec3 delta = player.getLookAngle().scale(4);
        Vec3 target = player.position().add(delta);
        BlockPos block = BlockPos.containing(target);
        var level = player.serverLevel();
        if (!level.hasChunkAt(block) || !level.getWorldBorder().isWithinBounds(block)
                || !level.noCollision(player, player.getBoundingBox().move(delta))) return;

        player.teleportTo(target.x, target.y, target.z);
        player.resetFallDistance();
        CooldownStore.setCooldown(player, "nullstep", now, 200);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, player.getX(), player.getY() + 1, player.getZ(), 15, 0.2, 0.4, 0.2, 0.02);
    }

    private static void trackPhase(ServerPlayer player) {
        UUID id = player.getUUID();
        if (ModEnchantments.levelOnEquipment(player, ModEnchantments.PHASE) <= 0 || !player.onGround()) {
            PHASE_STATES.remove(id);
            return;
        }
        var level = player.serverLevel();
        var position = player.position();
        var state = PHASE_STATES.get(id);
        if (state == null || !state.dimension().equals(level.dimension()) || state.origin().distanceToSqr(position) > 0.01) {
            PHASE_STATES.put(id, new PhaseState(level.dimension(), position, level.getGameTime()));
        }
    }

    public static void tryPhase(ServerPlayer player) {
        int enchantmentLevel = ModEnchantments.levelOnEquipment(player, ModEnchantments.PHASE);
        if (enchantmentLevel <= 0 || !player.onGround()) return;
        UUID id = player.getUUID();
        var level = player.serverLevel();
        var position = player.position();
        var state = PHASE_STATES.get(id);
        if (state == null || !state.dimension().equals(level.dimension())
                || state.origin().distanceToSqr(position) > 0.01 || level.getGameTime() - state.since() < 60) return;

        Vec3 look = player.getLookAngle().multiply(1, 0, 1).normalize();
        if (look.lengthSqr() == 0) return;
        boolean crossedWall = false;
        for (double distance = 0.25; distance <= enchantmentLevel + 2; distance += 0.25) {
            Vec3 delta = look.scale(distance);
            Vec3 candidate = position.add(delta);
            BlockPos block = BlockPos.containing(candidate);
            if (!level.hasChunkAt(block) || !level.getWorldBorder().isWithinBounds(block)) return;

            if (level.getBlockCollisions(player, player.getBoundingBox().move(delta)).iterator().hasNext()) {
                crossedWall = true;
            } else if (crossedWall) {
                if (!level.getBlockState(block.below()).isFaceSturdy(level, block.below(), net.minecraft.core.Direction.UP)
                        || !level.noCollision(player, player.getBoundingBox().move(delta))) return;
                player.teleportTo(candidate.x, candidate.y, candidate.z);
                player.resetFallDistance();
                PHASE_STATES.remove(id);
                level.sendParticles(ParticleTypes.PORTAL, candidate.x, candidate.y + 1, candidate.z, 15, 0.2, 0.4, 0.2, 0.02);
                return;
            } else if (distance >= 0.75) {
                return;
            }
        }
    }
}
