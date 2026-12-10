package com.example.customenchants.event;

import com.example.customenchants.enchantment.ModEnchantments;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

public class VoidExtraEnchantmentHandler {

    private static final String ANCHOR_TAG = "nexus_enchanting_anchored_until";

    // ---------------------------------------------------------------- Gaze Aversion (negate Enderman damage)

    @SubscribeEvent
    public void onDamagePre(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!(event.getSource().getEntity() instanceof EnderMan)) return;
        int lvl = ModEnchantments.levelOnEquipment(player, ModEnchantments.GAZE_AVERSION);
        if (lvl > 0) event.setNewDamage(0);
    }

    // ---------------------------------------------------------------- Upward Strike, Dimensional Anchor, Shulker Stance, Sonic-like extras

    @SubscribeEvent
    public void onDamageDealt(LivingDamageEvent.Post event) {
        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof ServerPlayer attacker) || source.getDirectEntity() != attacker || event.getNewDamage() <= 0) return;
        LivingEntity victim = event.getEntity();
        ItemStack weapon = attacker.getMainHandItem();

        int upLvl = ModEnchantments.levelOn(attacker, ModEnchantments.UPWARD_STRIKE, weapon);
        if (upLvl > 0) {
            victim.setDeltaMovement(victim.getDeltaMovement().add(0, 0.3 * upLvl, 0));
            victim.hurtMarked = true;
        }

        int anchorLvl = ModEnchantments.levelOn(attacker, ModEnchantments.DIMENSIONAL_ANCHOR, weapon);
        if (anchorLvl > 0 && attacker.getRandom().nextDouble() < 0.2 * anchorLvl) {
            long until = attacker.level().getGameTime() + 60L + 40L * anchorLvl;
            victim.getPersistentData().putLong(ANCHOR_TAG, until);
            if (attacker.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.FALLING_OBSIDIAN_TEAR, victim.getX(), victim.getY() + 1.2, victim.getZ(), 10, 0.25, 0.3, 0.25, 0.01);
            }
        }
    }

    /** Dimensional Anchor's real effect: block any teleport the anchored entity tries to perform
     *  (ender pearl, chorus fruit, or an Enderman's own AI-driven teleport) while the tag is active. */
    @SubscribeEvent
    public void onAnchoredTeleportAttempt(EntityTeleportEvent event) {
        var data = event.getEntity().getPersistentData();
        if (!data.contains(ANCHOR_TAG)) return;
        long until = data.getLong(ANCHOR_TAG);
        if (event.getEntity().level().getGameTime() > until) {
            data.remove(ANCHOR_TAG);
            return;
        }
        event.setCanceled(true);
        if (event.getEntity().level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.SMOKE, event.getEntity().getX(), event.getEntity().getY() + 1, event.getEntity().getZ(), 8, 0.2, 0.3, 0.2, 0.02);
        }
    }

    @SubscribeEvent
    public void onDamagePreShulkerStance(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isShiftKeyDown()) return;
        int lvl = ModEnchantments.levelOnEquipment(player, ModEnchantments.SHULKER_STANCE);
        if (lvl <= 0) return;
        event.setNewDamage(event.getNewDamage() * (1.0F - 0.1F * lvl));
    }

    @SubscribeEvent
    public void onDamagePreChorusEvasion(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        int lvl = ModEnchantments.levelOnEquipment(player, ModEnchantments.CHORUS_EVASION);
        if (lvl <= 0 || player.getRandom().nextDouble() > 0.15 * lvl) return;

        for (int i = 0; i < 6; i++) {
            double dx = (player.getRandom().nextDouble() - 0.5) * 10;
            double dz = (player.getRandom().nextDouble() - 0.5) * 10;
            Vec3 candidate = player.position().add(dx, 0, dz);
            AABB box = player.getBoundingBox().move(dx, 0, dz);
            var landing = net.minecraft.core.BlockPos.containing(candidate);
            var level = player.serverLevel();
            if (level.hasChunkAt(landing) && level.getWorldBorder().isWithinBounds(landing)
                    && level.getBlockState(landing.below()).isFaceSturdy(level, landing.below(), net.minecraft.core.Direction.UP)
                    && level.noCollision(player, box)) {
                event.setNewDamage(0);
                player.teleportTo(candidate.x, candidate.y, candidate.z);
                if (player.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.PORTAL, player.getX(), player.getY() + 1, player.getZ(), 20, 0.3, 0.5, 0.3, 0.02);
                }
                return;
            }
        }
    }

    @SubscribeEvent
    public void onProjectileSpawn(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() || !(event.getLevel() instanceof ServerLevel level)
                || !(event.getEntity() instanceof AbstractArrow arrow)
                || !(arrow.getOwner() instanceof ServerPlayer owner)
                || ModEnchantments.levelOn(owner, ModEnchantments.VOID_SNIPE, arrow.getWeaponItem()) <= 0) return;

        Vec3 from = arrow.position();
        Vec3 direction = arrow.getDeltaMovement().normalize();
        if (direction.lengthSqr() == 0) return;
        Vec3 rangeEnd = from.add(direction.scale(100));
        var block = level.clip(new net.minecraft.world.level.ClipContext(from, rangeEnd,
                net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, arrow));
        Vec3 blockEnd = block.getLocation();
        var target = ProjectileUtil.getEntityHitResult(level, arrow, from, blockEnd,
                new AABB(from, blockEnd).inflate(1.0), candidate -> candidate instanceof LivingEntity living
                        && living.isAlive() && !living.isSpectator() && candidate != owner && candidate.isPickable());
        if (target == null && block.getType() == HitResult.Type.MISS) return;

        Vec3 impact = target == null ? blockEnd : target.getLocation();
        double distance = from.distanceTo(impact);
        if (distance > 0.3) {
            Vec3 approach = from.add(direction.scale(distance - 0.3));
            arrow.setPos(approach.x, approach.y, approach.z);
        }
        for (int i = 0; i <= 8; i++) {
            Vec3 trail = from.lerp(impact, i / 8.0);
            level.sendParticles(ParticleTypes.END_ROD, trail.x, trail.y, trail.z, 3, 0.15, 0.15, 0.15, 0.02);
        }
        level.playSound(null, net.minecraft.core.BlockPos.containing(impact), SoundEvents.ENDERMAN_TELEPORT,
                SoundSource.PLAYERS, 1.0F, 0.7F);
    }

    public static void applyEnderGaze(AbstractArrow arrow) {
        if (arrow.isRemoved() || arrow.getWeaponItem() == null || !arrow.getWeaponItem().isEnchanted()
                || !(arrow.getOwner() instanceof ServerPlayer owner)) return;
        int level = ModEnchantments.levelOn(owner, ModEnchantments.ENDER_GAZE, arrow.getWeaponItem());
        if (level <= 0) return;

        Vec3 movement = arrow.getDeltaMovement();
        double speed = movement.length();
        if (speed < 0.05) return;
        Vec3 forward = movement.scale(1.0 / speed);
        LivingEntity nearest = null;
        double best = 64.0;
        for (LivingEntity candidate : arrow.level().getEntitiesOfClass(LivingEntity.class, arrow.getBoundingBox().inflate(8))) {
            if (candidate == owner || candidate.isSpectator() || !candidate.isAlive()
                    || owner.isAlliedTo(candidate)) continue;
            Vec3 offset = candidate.getBoundingBox().getCenter().subtract(arrow.position());
            double distance = offset.lengthSqr();
            if (distance < best && offset.dot(forward) > 0) {
                best = distance;
                nearest = candidate;
            }
        }
        if (nearest != null) {
            Vec3 toTarget = nearest.getBoundingBox().getCenter().subtract(arrow.position()).normalize();
            arrow.setDeltaMovement(forward.lerp(toTarget, Math.min(0.35, 0.12 * level)).normalize().scale(speed));
        }
    }

    @SubscribeEvent
    public void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        ItemStack tool = event.getEntity().getMainHandItem();
        int lvl = ModEnchantments.levelOn(event.getEntity(), ModEnchantments.OBSIDIAN_SHATTER, tool);
        if (lvl <= 0) return;
        if (event.getState().getDestroySpeed(event.getEntity().level(), event.getPosition().orElseGet(event.getEntity()::blockPosition)) >= 50.0F) {
            event.setNewSpeed(event.getNewSpeed() * (1.0F + 0.5F * lvl));
        }
    }
}
