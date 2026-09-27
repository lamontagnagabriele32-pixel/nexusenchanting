package com.example.customenchants.event;

import com.example.customenchants.config.Config;
import com.example.customenchants.enchantment.ModEnchantments;
import com.example.customenchants.particle.ModParticles;
import com.example.customenchants.util.CooldownStore;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.UUID;

/**
 * Central home for every enchantment mechanic that cannot be expressed through a vanilla
 * data-driven enchantment "effect component" alone (percentage procs, teleports, timed buffs...).
 * Each method independently re-checks Config.ENABLE_* so mechanics can be toggled without touching
 * the enchantment definition itself. Covers the 15 shipped enchantments only (no audio anywhere -
 * every effect is visual via particles and/or vanilla mob effects).
 */
public class EnchantmentEventHandler {

    private static final UUID VELOCITY_MODIFIER_ID = UUID.fromString("6f3e2c2a-6e77-4e2a-9a2e-000000000001");

    // ---------------------------------------------------------------- combat: attacker-side procs

    @SubscribeEvent
    public void onDamageDealt(LivingDamageEvent.Post event) {
        DamageSource source = event.getSource();
        LivingEntity victim = event.getEntity();
        if (!(source.getEntity() instanceof LivingEntity attacker)) return;

        ItemStack weapon = attacker.getMainHandItem();
        long now = attacker.level().getGameTime();

        // Lightning Strike
        if (Config.ENABLE_LIGHTNING_STRIKE.get()) {
            int lvl = ModEnchantments.levelOn(attacker, ModEnchantments.LIGHTNING_STRIKE, weapon);
            if (lvl > 0 && attacker.level() instanceof ServerLevel serverLevel
                    && !CooldownStore.isOnCooldownPair(attacker.getUUID(), victim.getUUID(), "lightning_strike", now)) {
                double chance = switch (lvl) {
                    case 1 -> Config.LIGHTNING_STRIKE_CHANCE_1.get();
                    case 2 -> Config.LIGHTNING_STRIKE_CHANCE_2.get();
                    default -> Config.LIGHTNING_STRIKE_CHANCE_3.get();
                };
                if (attacker.getRandom().nextDouble() < chance) {
                    LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(serverLevel);
                    if (bolt != null) {
                        bolt.moveTo(victim.getX(), victim.getY(), victim.getZ());
                        bolt.setVisualOnly(false);
                        bolt.setCause(attacker instanceof ServerPlayer sp ? sp : null);
                        serverLevel.addFreshEntity(bolt);
                        serverLevel.sendParticles(ModParticles.LIGHTNING_SPARK.get(), victim.getX(), victim.getY() + 1, victim.getZ(), 20, 0.3, 0.5, 0.3, 0.02);
                        CooldownStore.setCooldownPair(attacker.getUUID(), victim.getUUID(), "lightning_strike", now, Config.LIGHTNING_STRIKE_COOLDOWN_TICKS.get());
                    }
                }
            }
        }

        // Life Steal
        if (Config.ENABLE_LIFE_STEAL.get()) {
            int lvl = ModEnchantments.levelOn(attacker, ModEnchantments.LIFE_STEAL, weapon);
            if (lvl > 0) {
                double percent = switch (lvl) {
                    case 1 -> Config.LIFE_STEAL_PERCENT_1.get();
                    case 2 -> Config.LIFE_STEAL_PERCENT_2.get();
                    default -> Config.LIFE_STEAL_PERCENT_3.get();
                };
                float healAmount = (float) (event.getNewDamage() * percent);
                if (healAmount > 0 && attacker.getHealth() < attacker.getMaxHealth()) {
                    attacker.heal(healAmount);
                    if (attacker.level() instanceof ServerLevel sl) {
                        sl.sendParticles(ModParticles.LIFE_DRAIN.get(), attacker.getX(), attacker.getY() + 1, attacker.getZ(), 8, 0.3, 0.3, 0.3, 0.01);
                    }
                }
            }
        }

        // Time Break
        if (Config.ENABLE_TIME_BREAK.get()) {
            int lvl = ModEnchantments.levelOn(attacker, ModEnchantments.TIME_BREAK, weapon);
            if (lvl > 0) {
                double chance = switch (lvl) {
                    case 1 -> Config.TIME_BREAK_CHANCE_1.get();
                    case 2 -> Config.TIME_BREAK_CHANCE_2.get();
                    default -> Config.TIME_BREAK_CHANCE_3.get();
                };
                if (attacker.getRandom().nextDouble() < chance) {
                    int duration = switch (lvl) {
                        case 1 -> Config.TIME_BREAK_DURATION_1.get();
                        case 2 -> Config.TIME_BREAK_DURATION_2.get();
                        default -> Config.TIME_BREAK_DURATION_3.get();
                    };
                    victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, duration, lvl, false, true));
                    if (attacker.level() instanceof ServerLevel sl) {
                        sl.sendParticles(ModParticles.TEMPORAL_RIFT.get(), victim.getX(), victim.getY() + 1, victim.getZ(), 30, 0.4, 0.5, 0.4, 0.01);
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public void onCriticalHit(net.neoforged.neoforge.event.entity.player.CriticalHitEvent event) {
        if (!Config.ENABLE_CRITICAL_FORCE.get()) return;
        if (!event.isVanillaCritical()) return; // only boost hits that were already a natural critical
        ItemStack weapon = event.getEntity().getMainHandItem();
        int lvl = ModEnchantments.levelOn(event.getEntity(), ModEnchantments.CRITICAL_FORCE, weapon);
        if (lvl <= 0) return;
        event.setDamageMultiplier(event.getDamageMultiplier() + (float) (lvl * Config.CRITICAL_FORCE_BONUS_PER_LEVEL.get()));
    }

    // ---------------------------------------------------------------- per-tick effects (attributes, regen, last stand)

    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Pre event) {
        ServerPlayer player = event.getEntity() instanceof ServerPlayer sp ? sp : null;
        if (player == null) return;
        long now = player.level().getGameTime();

        applyVelocity(player);
        applyHydrodynamics(player);
        applyRegeneration(player);
        applyLastStand(player, now);
        applyAquaticVision(player);
        applyEcho(player);
    }

    private void applyVelocity(ServerPlayer player) {
        if (!Config.ENABLE_VELOCITY.get()) return;
        ItemStack boots = player.getItemBySlot(EquipmentSlot.FEET);
        int lvl = ModEnchantments.levelOn(player, ModEnchantments.VELOCITY, boots);
        setOrClearModifier(player, Attributes.MOVEMENT_SPEED, VELOCITY_MODIFIER_ID, "nexus_enchanting:velocity",
                lvl > 0 ? lvl * Config.VELOCITY_BONUS_PER_LEVEL.get() : 0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
    }

    private void applyHydrodynamics(ServerPlayer player) {
        if (!Config.ENABLE_HYDRODYNAMICS.get()) return;
        ItemStack boots = player.getItemBySlot(EquipmentSlot.FEET);
        int lvl = ModEnchantments.levelOn(player, ModEnchantments.HYDRODYNAMICS, boots);
        if (lvl <= 0 || !player.isInWater()) return;

        // Swimming speed doesn't respond much to the generic movement_speed attribute in vanilla,
        // so this boosts the actual horizontal swim velocity directly each tick instead - much more
        // noticeable in practice.
        net.minecraft.world.phys.Vec3 delta = player.getDeltaMovement();
        double horizontalSq = delta.x * delta.x + delta.z * delta.z;
        if (horizontalSq < 1.0E-5) return;
        double boost = 1.0 + lvl * Config.HYDRODYNAMICS_BONUS_PER_LEVEL.get();
        player.setDeltaMovement(delta.x * boost, delta.y, delta.z * boost);
    }

    private void setOrClearModifier(ServerPlayer player, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute,
                                     UUID id, String name, double amount, AttributeModifier.Operation op) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) return;
        net.minecraft.resources.ResourceLocation resId = net.minecraft.resources.ResourceLocation.parse(name);
        AttributeModifier existing = instance.getModifier(resId);
        if (amount <= 0) {
            if (existing != null) instance.removeModifier(resId);
            return;
        }
        if (existing != null && existing.amount() == amount) return;
        if (existing != null) instance.removeModifier(resId);
        instance.addTransientModifier(new AttributeModifier(resId, amount, op));
    }

    private void applyRegeneration(ServerPlayer player) {
        if (!Config.ENABLE_REGENERATION.get()) return;
        int lvl = ModEnchantments.levelOnEquipment(player, ModEnchantments.REGENERATION);
        if (lvl <= 0) return;
        // invulnerableTime resets to 0 once the post-hit grace period elapses; used here as a
        // simple, self-correcting proxy for "not recently damaged" rather than a dedicated timer.
        if (player.invulnerableTime == 0 && player.tickCount % 40 == 0 && player.getHealth() < player.getMaxHealth()) {
            player.heal(0.5F * lvl);
        }
    }

    private void applyLastStand(ServerPlayer player, long now) {
        if (!Config.ENABLE_LAST_STAND.get()) return;
        int lvl = ModEnchantments.levelOnEquipment(player, ModEnchantments.LAST_STAND);
        if (lvl <= 0) return;
        boolean low = player.getHealth() <= player.getMaxHealth() * Config.LAST_STAND_HEALTH_THRESHOLD.get();
        if (low && !CooldownStore.isOnCooldown(player, "last_stand", now)) {
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, Config.LAST_STAND_DURATION_TICKS.get(), Math.min(2, lvl) - 1, false, true));
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, Config.LAST_STAND_DURATION_TICKS.get(), Math.min(2, lvl) - 1, false, true));
            CooldownStore.setCooldown(player, "last_stand", now, Config.LAST_STAND_COOLDOWN_TICKS.get());
        }
    }

    private void applyAquaticVision(ServerPlayer player) {
        if (!Config.ENABLE_AQUATIC_VISION.get()) return;
        int lvl = ModEnchantments.levelOnEquipment(player, ModEnchantments.AQUATIC_VISION);
        if (lvl > 0 && player.isUnderWater()) {
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 220, 0, true, false));
            player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 220, 0, true, false));
        }
    }

    private void applyEcho(ServerPlayer player) {
        if (!Config.ENABLE_ECHO.get()) return;
        int lvl = ModEnchantments.levelOnEquipment(player, ModEnchantments.ECHO);
        if (lvl <= 0 || player.tickCount % 20 != 0) return;
        double range = lvl * Config.ECHO_RANGE_PER_LEVEL.get();
        var box = player.getBoundingBox().inflate(range);
        var hostiles = player.level().getEntitiesOfClass(net.minecraft.world.entity.monster.Monster.class, box).stream()
                .filter(m -> m.isAlive() && m.distanceToSqr(player) <= range * range).toList();
        if (!hostiles.isEmpty() && player.level() instanceof ServerLevel sl) {
            for (var mob : hostiles) {
                // Was particles-only before, which was easy to miss entirely - Glowing makes it
                // obvious the enchantment actually did something.
                mob.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                        net.minecraft.world.effect.MobEffects.GLOWING, 30, 0, false, false));
            }
            sl.sendParticles(ParticleTypes.NOTE, player.getX(), player.getY() + 2, player.getZ(), 1, 0, 0, 0, 0);
            sl.sendParticles(ModParticles.VOID_MOTE.get(), player.getX(), player.getY() + 1.5, player.getZ(), 6, range * 0.1, 0.2, range * 0.1, 0.01);
        }
    }

    // ---------------------------------------------------------------- soulbound (death XP retention)

    @SubscribeEvent
    public void onPlayerDeath(net.neoforged.neoforge.event.entity.living.LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!Config.ENABLE_SOULBOUND.get()) return;
        int lvl = ModEnchantments.levelOnEquipment(player, ModEnchantments.SOULBOUND);
        if (lvl <= 0) return;
        double keepPercent = Math.min(1.0, lvl * Config.SOULBOUND_XP_KEPT_PER_LEVEL.get());
        int kept = (int) Math.round(player.totalExperience * keepPercent);
        player.getPersistentData().putInt("nexus_enchanting_soulbound_xp", kept);
        // Also remember the percent so the XP-drop event below can shrink the orbs that spill on
        // the ground by the same fraction - without this, the player got the "kept" XP back AND
        // could still walk over and pick up the full set of dropped orbs, ending up with more XP
        // than they died with.
        player.getPersistentData().putFloat("nexus_enchanting_soulbound_keep_percent", (float) keepPercent);
    }

    @SubscribeEvent
    public void onExperienceDropSoulbound(net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent event) {
        if (!Config.ENABLE_SOULBOUND.get()) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        float keepPercent = player.getPersistentData().getFloat("nexus_enchanting_soulbound_keep_percent");
        if (keepPercent <= 0) return;
        event.setDroppedExperience((int) Math.round(event.getDroppedExperience() * (1.0 - keepPercent)));
    }

    @SubscribeEvent
    public void onPlayerClone(PlayerEvent.Clone event) {
        // Respawning creates a brand new ServerPlayer instance - PlayerRespawnEvent's getEntity()
        // is that NEW instance, so persistent data stashed on the OLD (dead) instance in
        // onPlayerDeath above would already be gone by then. PlayerEvent.Clone is the one that
        // actually gives us both the old and the new instance, specifically for this purpose.
        if (!event.isWasDeath()) return;
        int kept = event.getOriginal().getPersistentData().getInt("nexus_enchanting_soulbound_xp");
        if (kept > 0) {
            event.getEntity().giveExperiencePoints(kept);
        }
    }

    // ---------------------------------------------------------------- Magnetize (block + mob drops straight to inventory)

    @SubscribeEvent
    public void onBlockDrops(net.neoforged.neoforge.event.level.BlockDropsEvent event) {
        if (!Config.ENABLE_MAGNETIZE.get()) return;
        if (!(event.getBreaker() instanceof ServerPlayer player)) return;
        int lvl = ModEnchantments.levelOn(player, ModEnchantments.MAGNETIZE, player.getMainHandItem());
        if (lvl <= 0) return;
        insertDropsIntoInventory(player, event.getDrops());
    }

    @SubscribeEvent
    public void onLivingDrops(net.neoforged.neoforge.event.entity.living.LivingDropsEvent event) {
        if (!Config.ENABLE_MAGNETIZE.get()) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        int lvl = ModEnchantments.levelOn(player, ModEnchantments.MAGNETIZE, player.getMainHandItem());
        if (lvl <= 0) return;
        insertDropsIntoInventory(player, event.getDrops());
    }

    /**
     * Tries to move each drop straight into the player's inventory. Whatever doesn't fit is left on
     * the ItemEntity (with its stack shrunk to just the leftover) so it still drops normally instead
     * of being duplicated or silently lost.
     */
    private void insertDropsIntoInventory(ServerPlayer player, java.util.Collection<net.minecraft.world.entity.item.ItemEntity> drops) {
        java.util.Iterator<net.minecraft.world.entity.item.ItemEntity> it = drops.iterator();
        while (it.hasNext()) {
            net.minecraft.world.entity.item.ItemEntity itemEntity = it.next();
            ItemStack stack = itemEntity.getItem().copy();
            int before = stack.getCount();
            if (before <= 0) continue;
            player.getInventory().add(stack);
            int remaining = stack.getCount();
            if (remaining >= before) continue; // nothing was added, leave the drop as-is
            if (remaining <= 0) {
                it.remove();
            } else {
                itemEntity.setItem(stack);
            }
        }
    }
}
