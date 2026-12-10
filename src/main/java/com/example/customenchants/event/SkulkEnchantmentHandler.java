package com.example.customenchants.event;

import com.example.customenchants.enchantment.ModEnchantments;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.neoforge.event.VanillaGameEvent;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class SkulkEnchantmentHandler {

    private static final Map<UUID, Integer> RESONANCE_CHARGE = new HashMap<>();
    private static final Map<UUID, Long> MARK_EXPIRES = new HashMap<>();
    private static final Map<UUID, UUID> MARKED_TARGET = new HashMap<>();
    private static final Map<UUID, Long> LAST_DAMAGE_TAKEN = new HashMap<>();
    private static final String SNEAK_SHOT_TAG = "nexus_enchanting_vibrant_mark_sneak_shot";
    private static final Map<UUID, Long> DEEP_LISTENER_COOLDOWN = new HashMap<>();

    @SubscribeEvent
    public void onVibration(VanillaGameEvent event) {
        if (!(event.getCause() instanceof ServerPlayer player)) return;
        Holder<GameEvent> vibration = event.getVanillaEvent();
        if (vibration == GameEvent.STEP || vibration == GameEvent.HIT_GROUND
                || vibration == GameEvent.SWIM || vibration == GameEvent.SPLASH) {
            var boots = player.getItemBySlot(EquipmentSlot.FEET);
            boolean dampened = ModEnchantments.levelOn(player, ModEnchantments.SILENCE, boots) > 0
                    || vibration == GameEvent.STEP && ModEnchantments.levelOn(player, ModEnchantments.SILENT_STEP, boots) > 0;
            if (!dampened && ModEnchantments.levelOn(player, ModEnchantments.SCULKSTEP, boots) > 0) {
                var ground = player.level().getBlockState(player.getOnPos());
                dampened = ground.is(Blocks.SCULK) || ground.is(Blocks.SCULK_VEIN)
                        || ground.is(Blocks.SCULK_SENSOR) || ground.is(Blocks.CALIBRATED_SCULK_SENSOR)
                        || ground.is(Blocks.SCULK_CATALYST) || ground.is(Blocks.SCULK_SHRIEKER);
            }
            if (dampened) event.setCanceled(true);
        } else if (vibration == GameEvent.BLOCK_DESTROY || vibration == GameEvent.BLOCK_CHANGE
                || vibration == GameEvent.BLOCK_PLACE || vibration == GameEvent.BLOCK_OPEN
                || vibration == GameEvent.BLOCK_CLOSE || vibration == GameEvent.BLOCK_ACTIVATE
                || vibration == GameEvent.BLOCK_DEACTIVATE || vibration == GameEvent.CONTAINER_OPEN
                || vibration == GameEvent.CONTAINER_CLOSE || vibration == GameEvent.ITEM_INTERACT_START
                || vibration == GameEvent.ITEM_INTERACT_FINISH) {
            if (ModEnchantments.levelOn(player, ModEnchantments.SILENT_TOUCH, player.getMainHandItem()) > 0) {
                event.setCanceled(true);
            }
        }
    }

    // ---------------------------------------------------------------- Resonance (charge on hurt/mine, release on attack)

    @SubscribeEvent
    public void onPlayerHurtChargesResonance(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getNewDamage() <= 0) return;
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

        // Vibrant Mark - only on a deliberate crouch+melee hit or a crouch+bow-shot that lands
        ItemStack markWeapon = source.getDirectEntity() instanceof AbstractArrow arrow
                ? arrow.getWeaponItem() : attacker.getMainHandItem();
        int markLvl = ModEnchantments.levelOn(attacker, ModEnchantments.VIBRANT_MARK, markWeapon);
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

    }

    @SubscribeEvent
    public void onCombatBonuses(LivingDamageEvent.Pre event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer attacker)
                || event.getSource().getDirectEntity() != attacker || event.getNewDamage() <= 0) return;

        LivingEntity victim = event.getEntity();
        long now = attacker.level().getGameTime();

        // Resonance release
        int lvl = ModEnchantments.levelOn(attacker, ModEnchantments.RESONANCE, attacker.getMainHandItem());
        int charge = RESONANCE_CHARGE.getOrDefault(attacker.getUUID(), 0);
        if (lvl > 0 && charge > 0) {
            event.setNewDamage(event.getNewDamage() + charge);
            Vec3PushAway(attacker, victim, 0.15 * charge);
            RESONANCE_CHARGE.remove(attacker.getUUID());
            if (attacker.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.SONIC_BOOM, victim.getX(), victim.getY() + 1, victim.getZ(), 1, 0, 0, 0, 0);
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
                    event.setNewDamage(event.getNewDamage() + bonus);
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
        if (event.loadedFromDisk() || !(event.getEntity() instanceof AbstractArrow arrow)) return;
        if (!(arrow.getOwner() instanceof ServerPlayer owner)) return;
        if (ModEnchantments.levelOn(owner, ModEnchantments.VIBRANT_MARK, arrow.getWeaponItem()) <= 0) return;
        if (owner.isShiftKeyDown()) {
            arrow.getPersistentData().putBoolean(SNEAK_SHOT_TAG, true);
        }
    }

    @SubscribeEvent
    public void onDamageTakenTracksUndamagedTime(LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getNewDamage() > 0) {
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

        if (ModEnchantments.levelOn(player, ModEnchantments.WARDENS_CHALLENGE, player.getMainHandItem()) > 0) {
            LAST_DAMAGE_TAKEN.putIfAbsent(player.getUUID(), player.level().getGameTime());
        }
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

        // Cooldown to avoid spamming sounds when multiple enemies are detected
        long now = player.level().getGameTime();
        Long lastAlert = DEEP_LISTENER_COOLDOWN.get(player.getUUID());
        if (lastAlert != null && now - lastAlert < 100) return; // 5 second cooldown

        double radius = 16.0;
        AABB box = player.getBoundingBox().inflate(radius);
        java.util.List<Monster> hostiles = player.level().getEntitiesOfClass(Monster.class, box).stream()
                .filter(LivingEntity::isAlive)
                .toList();

        if (hostiles.isEmpty()) return;

        // Play alert sound to the player using a proper sound packet
        // Use level.playSound with the player as the exclusion to play for everyone nearby
        // but we want it only for this player, so use playNotifySound or direct packet
        player.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(
                net.minecraft.core.Holder.direct(net.minecraft.sounds.SoundEvents.WARDEN_HEARTBEAT),
                SoundSource.PLAYERS,
                player.getX(), player.getY(), player.getZ(),
                0.7F, 1.0F,
                player.level().getRandom().nextLong()
        ));

        // Also play a subtle directional particle ping at each hostile's position
        if (player.level() instanceof ServerLevel sl) {
            for (Monster hostile : hostiles) {
                sl.sendParticles(ParticleTypes.SCULK_SOUL, hostile.getX(), hostile.getY() + 1, hostile.getZ(), 3, 0.2, 0.2, 0.2, 0.01);
            }
        }

        DEEP_LISTENER_COOLDOWN.put(player.getUUID(), now);
    }

    private void refreshVibrantMark(ServerPlayer player) {
        UUID targetId = MARKED_TARGET.get(player.getUUID());
        if (targetId == null) return;
        long expires = MARK_EXPIRES.getOrDefault(player.getUUID(), 0L);
        if (player.level().getGameTime() > expires) {
            MARKED_TARGET.remove(player.getUUID());
            MARK_EXPIRES.remove(player.getUUID());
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
