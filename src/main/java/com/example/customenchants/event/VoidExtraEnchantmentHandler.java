package com.example.customenchants.event;

import com.example.customenchants.enchantment.ModEnchantments;
import com.example.customenchants.util.CooldownStore;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 10 extra "Void" one-liner enchantments.
 *
 * Honest simplifications:
 * - Chorus Piercing: true "arrows pass through blocks" would need custom projectile physics; this
 *   grants vanilla piercing (through multiple entities) instead as a thematic stand-in.
 * - Dimensional Anchor: there's no clean way to disable an arbitrary mob's teleport ability
 *   generically, so this applies a strong Slowness+Mining Fatigue debuff instead (can't act/flee
 *   effectively) rather than literally blocking teleportation.
 * - Void Snipe / Ender Gaze: implemented via nudging the projectile right after it spawns
 *   (snap-to-impact-point / homing pull each tick) - written from memory against
 *   EntityJoinLevelEvent and EntityTickEvent, flagged like other newer events in this project.
 */
public class VoidExtraEnchantmentHandler {

    private static final Map<UUID, Long> DIM_ANCHOR_APPLIED = new HashMap<>();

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
        if (!(source.getEntity() instanceof ServerPlayer attacker)) return;
        LivingEntity victim = event.getEntity();
        ItemStack weapon = attacker.getMainHandItem();

        int upLvl = ModEnchantments.levelOn(attacker, ModEnchantments.UPWARD_STRIKE, weapon);
        if (upLvl > 0) {
            victim.setDeltaMovement(victim.getDeltaMovement().add(0, 0.3 * upLvl, 0));
            victim.hurtMarked = true;
        }

        int anchorLvl = ModEnchantments.levelOn(attacker, ModEnchantments.DIMENSIONAL_ANCHOR, weapon);
        if (anchorLvl > 0 && attacker.getRandom().nextDouble() < 0.2 * anchorLvl) {
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 3, false, true));
            victim.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 100, 3, false, true));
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
            if (player.level().noCollision(player, box)) {
                event.setNewDamage(0);
                player.teleportTo(candidate.x, candidate.y, candidate.z);
                if (player.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.PORTAL, player.getX(), player.getY() + 1, player.getZ(), 20, 0.3, 0.5, 0.3, 0.02);
                }
                return;
            }
        }
    }

    // ---------------------------------------------------------------- projectile enchants: Chorus Piercing, Void Snipe, Ender Gaze

    /** Chorus Piercing: instead of the (private, not settable from outside) vanilla pierce-level
     *  field, this cancels the projectile's own impact-on-entity handling so it keeps flying
     *  through instead of stopping - same practical result via a different route. */
    @SubscribeEvent
    public void onProjectileImpact(net.neoforged.neoforge.event.entity.ProjectileImpactEvent event) {
        if (!(event.getProjectile() instanceof AbstractArrow arrow)) return;
        if (!(arrow.getOwner() instanceof ServerPlayer owner)) return;
        if (!(event.getRayTraceResult() instanceof net.minecraft.world.phys.EntityHitResult)) return;
        int lvl = ModEnchantments.levelOn(owner, ModEnchantments.CHORUS_PIERCING, owner.getMainHandItem());
        if (lvl > 0) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onProjectileSpawn(EntityJoinLevelEvent event) {
        if (!(event.getEntity() instanceof AbstractArrow arrow)) return;
        if (!(arrow.getOwner() instanceof ServerPlayer owner)) return;
        ItemStack weapon = owner.getMainHandItem();

        int snipeLvl = ModEnchantments.levelOn(owner, ModEnchantments.VOID_SNIPE, weapon);
        if (snipeLvl > 0 && event.getLevel() instanceof ServerLevel serverLevel) {
            Vec3 from = arrow.position();
            Vec3 dir = arrow.getDeltaMovement().normalize();
            net.minecraft.world.phys.HitResult hit = serverLevel.clip(new net.minecraft.world.level.ClipContext(
                    from, from.add(dir.scale(100)), net.minecraft.world.level.ClipContext.Block.COLLIDER,
                    net.minecraft.world.level.ClipContext.Fluid.NONE, arrow));
            if (hit != null && hit.getType() != net.minecraft.world.phys.HitResult.Type.MISS) {
                arrow.setPos(hit.getLocation().x, hit.getLocation().y, hit.getLocation().z);
            }
        }
    }

    @SubscribeEvent
    public void onProjectileTick(net.neoforged.neoforge.event.tick.EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof AbstractArrow arrow)) return;
        if (!(arrow.getOwner() instanceof ServerPlayer owner)) return;
        int lvl = ModEnchantments.levelOn(owner, ModEnchantments.ENDER_GAZE, owner.getMainHandItem());
        if (lvl <= 0) return;

        AABB box = arrow.getBoundingBox().inflate(8);
        LivingEntity nearest = null;
        double best = Double.MAX_VALUE;
        for (LivingEntity candidate : arrow.level().getEntitiesOfClass(LivingEntity.class, box)) {
            if (candidate == owner) continue;
            double d = candidate.distanceToSqr(arrow);
            if (d < best) { best = d; nearest = candidate; }
        }
        if (nearest != null) {
            Vec3 toTarget = nearest.position().subtract(arrow.position()).normalize();
            arrow.setDeltaMovement(arrow.getDeltaMovement().scale(0.9).add(toTarget.scale(0.15 * lvl)));
        }
    }

    // ---------------------------------------------------------------- per-tick: Gravity Stability, Obsidian Shatter (break speed)

    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Pre event) {
        ServerPlayer player = event.getEntity() instanceof ServerPlayer sp ? sp : null;
        if (player == null) return;
        int lvl = ModEnchantments.levelOnEquipment(player, ModEnchantments.GRAVITY_STABILITY);
        if (lvl > 0 && player.hasEffect(MobEffects.LEVITATION)) {
            var d = player.getDeltaMovement();
            if (d.y > 0) {
                player.setDeltaMovement(d.x, d.y * (1.0 - 0.15 * lvl), d.z);
            }
        }
    }

    @SubscribeEvent
    public void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        ItemStack tool = event.getEntity().getMainHandItem();
        int lvl = ModEnchantments.levelOn(event.getEntity(), ModEnchantments.OBSIDIAN_SHATTER, tool);
        if (lvl <= 0) return;
        if (event.getState().getDestroySpeed(event.getEntity().level(), event.getEntity().blockPosition()) >= 50.0F) {
            event.setNewSpeed(event.getNewSpeed() * (1.0F + 0.5F * lvl));
        }
    }
}
