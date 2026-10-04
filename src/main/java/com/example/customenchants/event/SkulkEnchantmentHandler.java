package com.example.customenchants.event;

import com.example.customenchants.enchantment.ModEnchantments;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * All 7 "Skulk" theme enchantments. Silence and Sculkstep are both about hiding from vibration
 * detection (Sculk Sensors / Wardens) - vanilla has no clean event hook for that without a Mixin,
 * same limitation already flagged for Silent Step earlier in the project. Both are registered and
 * their OTHER stated effects (where any) work, but the "hide from vibrations" part is not actually
 * wired up - see RIEPILOGO.md.
 *
 * Vibrant Mark was reworked on request: it used to apply on ANY hit, giving the player no control
 * over when they committed to marking a target. It now only marks on a deliberate crouch+melee hit
 * or a crouch+bow-shot (the arrow is tagged with the crouch state at the moment it's fired, since
 * the player may not still be crouching by the time it lands).
 *
 * Warden's Challenge bugfix: the "time since you last took damage" tracker defaulted to game-time
 * 0 for anyone who simply hadn't been hit yet this session, which made undamagedTicks instantly
 * read as the full 600-tick cap (since "now" is always far larger than 0) - i.e. it handed out the
 * maximum bonus from the very first hit regardless of how long the player had actually been fighting
 * unhurt, rather than building up over time as intended. Fixed by initializing the tracker the first
 * time a player with the enchantment is ever ticked, instead of leaving it at the Java-default 0.
 */
public class SkulkEnchantmentHandler {

    private static final Map<UUID, Integer> RESONANCE_CHARGE = new HashMap<>();
    private static final Map<UUID, Long> MARK_EXPIRES = new HashMap<>();
    private static final Map<UUID, UUID> MARKED_TARGET = new HashMap<>();
    private static final Map<UUID, Long> LAST_DAMAGE_TAKEN = new HashMap<>();
    private static final String SNEAK_SHOT_TAG = "nexus_enchanting_vibrant_mark_sneak_shot";

    // ---------------------------------------------------------------- Resonance (charge on hurt/mine, release on attack)

    @SubscribeEvent
    public void onPlayerHurtChargesResonance(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        chargeResonanceIfEquipped(player);
    }

    @SubscribeEvent
    public void onBlockBreakChargesResonance(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player)) return;
        chargeResonanceIfEquipped(player);
    }

    private void chargeResonanceIfEquipped(ServerPlayer player) {
        int lvl = ModEnchantments.levelOn(player, ModEnchantments.RESONANCE, player.getMainHandItem());
        if (lvl <= 0) return;
        int charge = RESONANCE_CHARGE.getOrDefault(player.getUUID(), 0);
        RESONANCE_CHARGE.put(player.getUUID(), Math.min(3 * lvl, charge + 1));
    }

    @SubscribeEvent
    public void onDamageDealt(LivingDamageEvent.Post event) {
        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof ServerPlayer attacker)) return;
        LivingEntity victim = event.getEntity();
        long now = attacker.level().getGameTime();

        // Resonance release
        int lvl = ModEnchantments.levelOn(attacker, ModEnchantments.RESONANCE, attacker.getMainHandItem());
        int charge = RESONANCE_CHARGE.getOrDefault(attacker.getUUID(), 0);
        if (lvl > 0 && charge > 0) {
            victim.hurt(attacker.damageSources().magic(), 1.0F * charge);
            Vec3PushAway(attacker, victim, 0.15 * charge);
            RESONANCE_CHARGE.put(attacker.getUUID(), 0);
            if (attacker.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.SONIC_BOOM, victim.getX(), victim.getY() + 1, victim.getZ(), 1, 0, 0, 0, 0);
            }
        }

        // Vibrant Mark - only on a deliberate crouch+melee hit or a crouch+bow-shot that lands
        int markLvl = ModEnchantments.levelOn(attacker, ModEnchantments.VIBRANT_MARK, attacker.getMainHandItem());
        if (markLvl > 0) {
            boolean directMeleeHit = source.getDirectEntity() == attacker;
            boolean qualifies = (directMeleeHit && attacker.isShiftKeyDown())
                    || (source.getDirectEntity() instanceof AbstractArrow arrow
                        && arrow.getPersistentData().getBoolean(SNEAK_SHOT_TAG));
            if (qualifies) {
                MARKED_TARGET.put(attacker.getUUID(), victim.getUUID());
                MARK_EXPIRES.put(attacker.getUUID(), now + 200L * markLvl);
                if (attacker.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.SCULK_SOUL, victim.getX(), victim.getY() + 1, victim.getZ(), 10, 0.3, 0.4, 0.3, 0.02);
                }
            }
        }

        // Warden's Challenge
        if (victim instanceof Warden) {
            int wLvl = ModEnchantments.levelOn(attacker, ModEnchantments.WARDENS_CHALLENGE, attacker.getMainHandItem());
            if (wLvl > 0) {
                LAST_DAMAGE_TAKEN.putIfAbsent(attacker.getUUID(), now);
                long lastHurt = LAST_DAMAGE_TAKEN.get(attacker.getUUID());
                long undamagedTicks = Math.min(600, now - lastHurt);
                float bonus = (float) (undamagedTicks / 100.0);
                if (bonus > 0) {
                    victim.hurt(attacker.damageSources().magic(), bonus);
                    if (attacker.level() instanceof ServerLevel sl) {
                        sl.sendParticles(ParticleTypes.SONIC_BOOM, victim.getX(), victim.getY() + 1, victim.getZ(), 1, 0, 0, 0, 0);
                    }
                    attacker.displayClientMessage(net.minecraft.network.chat.Component.literal(
                            "Warden's Challenge: +" + String.format("%.1f", bonus) + " damage"), true);
                }
            }
        }
    }

    /** Tags an arrow with whether its owner was sneaking at the moment it was fired, so Vibrant
     *  Mark can require a deliberate crouch+bow-shot even though the player may no longer be
     *  sneaking by the time the arrow actually lands. */
    @SubscribeEvent
    public void onArrowSpawnTagsSneakShot(EntityJoinLevelEvent event) {
        if (!(event.getEntity() instanceof AbstractArrow arrow)) return;
        if (!(arrow.getOwner() instanceof ServerPlayer owner)) return;
        if (ModEnchantments.levelOn(owner, ModEnchantments.VIBRANT_MARK, owner.getMainHandItem()) <= 0) return;
        if (owner.isShiftKeyDown()) {
            arrow.getPersistentData().putBoolean(SNEAK_SHOT_TAG, true);
        }
    }

    @SubscribeEvent
    public void onDamageTakenTracksUndamagedTime(LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            LAST_DAMAGE_TAKEN.put(player.getUUID(), player.level().getGameTime());
        }
    }

    private void Vec3PushAway(ServerPlayer attacker, LivingEntity victim, double strength) {
        net.minecraft.world.phys.Vec3 dir = victim.position().subtract(attacker.position());
        if (dir.lengthSqr() < 1.0E-4) return;
        victim.setDeltaMovement(victim.getDeltaMovement().add(dir.normalize().scale(strength)));
        victim.hurtMarked = true;
    }

    // ---------------------------------------------------------------- per-tick: Echolocation, Vibrant Mark refresh

    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Pre event) {
        ServerPlayer player = event.getEntity() instanceof ServerPlayer sp ? sp : null;
        if (player == null) return;

        applyEcholocation(player);
        applyDeepListener(player);
        refreshVibrantMark(player);
    }

    private void applyEcholocation(ServerPlayer player) {
        ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
        int lvl = ModEnchantments.levelOn(player, ModEnchantments.ECHOLOCATION, helmet);
        if (lvl <= 0 || !player.isShiftKeyDown() || player.tickCount % 30 != 0) return;

        double radius = 6.0 + lvl * 3;
        AABB box = player.getBoundingBox().inflate(radius);
        for (LivingEntity nearby : player.level().getEntitiesOfClass(LivingEntity.class, box)) {
            if (nearby == player) continue;
            nearby.addEffect(new MobEffectInstance(MobEffects.GLOWING, 40, 0, false, false));
        }
        if (player.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.SONIC_BOOM, player.getX(), player.getY() + 1, player.getZ(), 1, 0, 0, 0, 0);
        }
    }

    private void applyDeepListener(ServerPlayer player) {
        ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
        int lvl = ModEnchantments.levelOnEquipment(player, ModEnchantments.DEEP_LISTENER);
        if (lvl <= 0 || player.tickCount % 60 != 0) return;

        double radius = 16.0;
        AABB box = player.getBoundingBox().inflate(radius);
        for (Monster hostile : player.level().getEntitiesOfClass(Monster.class, box)) {
            if (!hostile.isAlive()) continue;
            // this mod has no sound system (removed on request) - the "audio cue" from the design
            // doc is represented as a small directional particle ping at the hostile's position
            // instead of a sound.
            if (player.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.SCULK_SOUL, hostile.getX(), hostile.getY() + 1, hostile.getZ(), 1, 0, 0.1, 0, 0.0);
            }
        }
    }

    private void refreshVibrantMark(ServerPlayer player) {
        UUID targetId = MARKED_TARGET.get(player.getUUID());
        if (targetId == null) return;
        long expires = MARK_EXPIRES.getOrDefault(player.getUUID(), 0L);
        if (player.level().getGameTime() > expires) {
            MARKED_TARGET.remove(player.getUUID());
            return;
        }
        if (player.tickCount % 20 != 0) return;
        for (LivingEntity entity : player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(64))) {
            if (entity.getUUID().equals(targetId)) {
                entity.addEffect(new MobEffectInstance(MobEffects.GLOWING, 30, 0, false, false));
                break;
            }
        }
    }
}
