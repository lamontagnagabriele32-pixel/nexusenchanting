package com.example.customenchants.event;

import com.example.customenchants.config.Config;
import com.example.customenchants.enchantment.ModEnchantments;
import com.example.customenchants.util.CooldownStore;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * All 7 "Nether" theme enchantments. Same caveats as the rest of the mod: written against the
 * real 1.21.1 API where possible, some mechanics simplified from the original design doc where the
 * full version would need risky/complex world manipulation - each simplification is noted inline
 * and in RIEPILOGO.md.
 */
public class NetherEnchantmentHandler {

    // ---------------------------------------------------------------- shared per-player state

    private static final Map<UUID, Double> HEAT = new HashMap<>();
    private static final Map<UUID, Long> SOULFLARE_PRIMED_UNTIL = new HashMap<>();
    private static final Map<UUID, Long> LAST_SNEAK_TAP = new HashMap<>();
    private static final Map<UUID, Boolean> WAS_SNEAKING = new HashMap<>();
    private static final Map<UUID, BlockPos> RECALL_ANCHOR = new HashMap<>();
    private static final List<SoulFlareMarker> SOUL_FLARES = new ArrayList<>();
    private static final List<CinderstepRevert> CINDER_REVERTS = new ArrayList<>();

    private record SoulFlareMarker(ServerLevel level, Vec3 pos, long expiresAt) {}
    private record CinderstepRevert(ServerLevel level, BlockPos pos, long expiresAt) {}

    // ---------------------------------------------------------------- Soulflare (mark on kill, empower on walk-through)

    @SubscribeEvent
    public void onKillSoulflare(LivingDeathEvent event) {
        if (!Config.ENABLE_SOULFLARE.get()) return;
        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof ServerPlayer player)) return;
        if (!(player.level() instanceof ServerLevel serverLevel)) return;
        int lvl = ModEnchantments.levelOn(player, ModEnchantments.SOULFLARE, player.getMainHandItem());
        if (lvl <= 0) return;
        if (player.getRandom().nextDouble() >= 0.5) return; // not every kill, otherwise it's too spammy

        long now = serverLevel.getGameTime();
        SOUL_FLARES.add(new SoulFlareMarker(serverLevel, event.getEntity().position(), now + Config.SOULFLARE_MARKER_LIFETIME_TICKS.get()));
        serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, event.getEntity().getX(), event.getEntity().getY() + 0.5, event.getEntity().getZ(), 10, 0.2, 0.3, 0.2, 0.02);
    }

    // ---------------------------------------------------------------- Magmaheart charge on taking damage near lava/magma

    @SubscribeEvent
    public void onDamageTakenMagmaheart(LivingDamageEvent.Post event) {
        if (!Config.ENABLE_MAGMAHEART.get()) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        int lvl = ModEnchantments.levelOnEquipment(player, ModEnchantments.MAGMAHEART);
        if (lvl <= 0) return;
        if (!isNearLavaOrMagma(player)) return;

        double stored = HEAT.getOrDefault(player.getUUID(), 0.0);
        stored = Math.min(Config.MAGMAHEART_MAX_HEAT.get(), stored + event.getNewDamage() * Config.MAGMAHEART_STORE_RATIO.get());
        HEAT.put(player.getUUID(), stored);
    }

    /** Hellbound: on fire/lava damage, once per cooldown, negate it entirely and grant brief immunity. */
    @SubscribeEvent
    public void onDamagePreHellboundAndAbsorb(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        DamageSource source = event.getSource();
        boolean fireLike = source.is(net.minecraft.tags.DamageTypeTags.IS_FIRE);

        if (Config.ENABLE_HELLBOUND.get() && fireLike) {
            int lvl = ModEnchantments.levelOnEquipment(player, ModEnchantments.HELLBOUND);
            long now = player.level().getGameTime();
            if (lvl > 0 && !CooldownStore.isOnCooldown(player, "hellbound", now)) {
                event.setNewDamage(0);
                player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, Config.HELLBOUND_IMMUNITY_TICKS.get(), 0, false, true));
                CooldownStore.setCooldown(player, "hellbound", now, Config.HELLBOUND_COOLDOWN_TICKS.get());
            }
        }
    }

    // ---------------------------------------------------------------- attacker-side: Soulflare consumption, Magmaheart release

    @SubscribeEvent
    public void onDamageDealt(LivingDamageEvent.Post event) {
        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof ServerPlayer attacker)) return;
        LivingEntity victim = event.getEntity();
        long now = attacker.level().getGameTime();

        if (Config.ENABLE_SOULFLARE.get() && SOULFLARE_PRIMED_UNTIL.getOrDefault(attacker.getUUID(), 0L) > now) {
            victim.setRemainingFireTicks(Math.max(victim.getRemainingFireTicks(), Config.SOULFLARE_BURN_TICKS.get()));
            SOULFLARE_PRIMED_UNTIL.remove(attacker.getUUID());
            if (attacker.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, victim.getX(), victim.getY() + 1, victim.getZ(), 10, 0.2, 0.3, 0.2, 0.02);
            }
        }

        if (Config.ENABLE_MAGMAHEART.get()) {
            double stored = HEAT.getOrDefault(attacker.getUUID(), 0.0);
            if (stored > 0) {
                victim.hurt(attacker.damageSources().magic(), (float) stored);
                HEAT.put(attacker.getUUID(), 0.0);
                if (attacker.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.LAVA, victim.getX(), victim.getY() + 1, victim.getZ(), 8, 0.3, 0.3, 0.3, 0.02);
                }
            }
        }
    }

    // ---------------------------------------------------------------- Ashbound: survive death in the Nether once

    @SubscribeEvent
    public void onDeathAshbound(LivingDeathEvent event) {
        if (!Config.ENABLE_ASHBOUND.get()) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.level().dimension() != net.minecraft.world.level.Level.NETHER) return;
        int lvl = ModEnchantments.levelOnEquipment(player, ModEnchantments.ASHBOUND);
        if (lvl <= 0) return;
        long now = player.level().getGameTime();
        if (CooldownStore.isOnCooldown(player, "ashbound", now)) return;

        // Simplified from the original design: grants near-total damage immunity + speed +
        // invisibility for a few seconds instead of true "phase through terrain", which would risk
        // trapping the player inside blocks when the effect ends.
        event.setCanceled(true);
        player.setHealth(Math.max(1.0F, player.getMaxHealth() * 0.2F));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, Config.ASHBOUND_DURATION_TICKS.get(), 4, false, true));
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, Config.ASHBOUND_DURATION_TICKS.get(), 0, false, true));
        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, Config.ASHBOUND_DURATION_TICKS.get(), 0, false, true));
        CooldownStore.setCooldown(player, "ashbound", now, Config.ASHBOUND_COOLDOWN_TICKS.get());
        if (player.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.SOUL, player.getX(), player.getY() + 1, player.getZ(), 30, 0.4, 0.5, 0.4, 0.02);
        }
    }

    // ---------------------------------------------------------------- Pyroclasm: shockwave on landing in the Nether

    @SubscribeEvent
    public void onFallPyroclasm(LivingFallEvent event) {
        if (!Config.ENABLE_PYROCLASM.get()) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.level().dimension() != net.minecraft.world.level.Level.NETHER) return;
        if (event.getDistance() < Config.PYROCLASM_MIN_FALL_DISTANCE.get()) return;
        ItemStack boots = player.getItemBySlot(EquipmentSlot.FEET);
        int lvl = ModEnchantments.levelOn(player, ModEnchantments.PYROCLASM, boots);
        if (lvl <= 0) return;

        double radius = 2.0 + lvl;
        AABB box = player.getBoundingBox().inflate(radius);
        for (LivingEntity nearby : player.level().getEntitiesOfClass(LivingEntity.class, box)) {
            if (nearby == player) continue;
            Vec3 away = nearby.position().subtract(player.position());
            if (away.lengthSqr() < 1.0E-4) away = new Vec3(1, 0, 0);
            away = away.normalize().scale(0.6).add(0, 0.35, 0);
            nearby.setDeltaMovement(nearby.getDeltaMovement().add(away));
            nearby.hurtMarked = true;
        }
        player.clearFire();
        if (player.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.LAVA, player.getX(), player.getY(), player.getZ(), 20, radius * 0.3, 0.2, radius * 0.3, 0.02);
        }
        // Note: the original design also wanted this to "destroy weak blocks" in the radius - left
        // out on purpose, breaking blocks reliably/safely from an AoE effect needs a lot more care
        // (loot tables, tool requirements, protection mods) than fits here.
    }

    // ---------------------------------------------------------------- per-tick: Cinderstep, Infernal Recall, Soulflare pickup, cleanup

    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Pre event) {
        ServerPlayer player = event.getEntity() instanceof ServerPlayer sp ? sp : null;
        if (player == null) return;

        applyCinderstep(player);
        applyInfernalRecall(player);
        checkSoulflarePickup(player);
        processExpiredCinderRevert(player.level() instanceof ServerLevel sl ? sl : null);
    }

    private void applyCinderstep(ServerPlayer player) {
        if (!Config.ENABLE_CINDERSTEP.get()) return;
        ItemStack boots = player.getItemBySlot(EquipmentSlot.FEET);
        int lvl = ModEnchantments.levelOn(player, ModEnchantments.CINDERSTEP, boots);
        if (lvl <= 0) return;
        if (!(player.level() instanceof ServerLevel level)) return;

        // Bridge a small area around (and slightly ahead of) the player's feet each tick, like
        // vanilla Frost Walker does - converting only the single tile directly underfoot reacted
        // too late (the player had often already started falling/taking damage by the time it
        // fired), and requiring a lava SOURCE block specifically meant it silently did nothing
        // over most natural lava lakes, which are mostly flowing tiles at the edges.
        int radius = 1 + lvl / 2; // level 1-2 -> radius 1 (3x3), level 3 -> radius 2 (5x5)
        BlockPos feet = player.blockPosition();
        long now = level.getGameTime();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                BlockPos pos = feet.offset(dx, -1, dz);
                BlockState state = level.getBlockState(pos);
                if (!state.getFluidState().is(FluidTags.LAVA)) continue;
                level.setBlockAndUpdate(pos, Blocks.OBSIDIAN.defaultBlockState());
                long expiry = now + Config.CINDERSTEP_DURATION_PER_LEVEL.get() * lvl;
                CINDER_REVERTS.add(new CinderstepRevert(level, pos.immutable(), expiry));
            }
        }
    }

    private void processExpiredCinderRevert(ServerLevel level) {
        if (level == null || CINDER_REVERTS.isEmpty()) return;
        long now = level.getGameTime();
        CINDER_REVERTS.removeIf(revert -> {
            if (revert.level() != level || now < revert.expiresAt()) return false;
            if (revert.level().getBlockState(revert.pos()).is(Blocks.OBSIDIAN)) {
                revert.level().setBlockAndUpdate(revert.pos(), Blocks.LAVA.defaultBlockState());
            }
            return true;
        });
    }

    private void applyInfernalRecall(ServerPlayer player) {
        if (!Config.ENABLE_INFERNAL_RECALL.get()) return;
        int lvl = ModEnchantments.levelOnEquipment(player, ModEnchantments.INFERNAL_RECALL);
        if (lvl <= 0) return;

        boolean sneakingNow = player.isShiftKeyDown();
        boolean wasSneaking = WAS_SNEAKING.getOrDefault(player.getUUID(), false);
        WAS_SNEAKING.put(player.getUUID(), sneakingNow);
        if (wasSneaking || !sneakingNow) return; // only act on the moment sneak is first pressed

        long now = player.level().getGameTime();
        Long lastTap = LAST_SNEAK_TAP.get(player.getUUID());
        LAST_SNEAK_TAP.put(player.getUUID(), now);
        if (lastTap == null || now - lastTap > Config.INFERNAL_RECALL_DOUBLE_TAP_WINDOW.get()) return;

        BlockPos anchor = RECALL_ANCHOR.get(player.getUUID());
        if (anchor == null) {
            RECALL_ANCHOR.put(player.getUUID(), player.blockPosition().immutable());
            player.displayClientMessage(net.minecraft.network.chat.Component.literal("Infernal Recall: anchor set"), true);
            if (player.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, player.getX(), player.getY() + 1, player.getZ(), 20, 0.3, 0.5, 0.3, 0.02);
            }
        } else {
            player.teleportTo(anchor.getX() + 0.5, anchor.getY(), anchor.getZ() + 0.5);
            RECALL_ANCHOR.remove(player.getUUID());
            player.displayClientMessage(net.minecraft.network.chat.Component.literal("Infernal Recall: returned"), true);
            if (player.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.REVERSE_PORTAL, player.getX(), player.getY() + 1, player.getZ(), 25, 0.3, 0.5, 0.3, 0.02);
            }
        }
    }

    private void checkSoulflarePickup(ServerPlayer player) {
        if (!Config.ENABLE_SOULFLARE.get() || SOUL_FLARES.isEmpty()) return;
        long now = player.level().getGameTime();
        SOUL_FLARES.removeIf(marker -> marker.level() == player.level() && now > marker.expiresAt());
        SOUL_FLARES.removeIf(marker -> {
            if (marker.level() != player.level()) return false;
            if (marker.pos().distanceToSqr(player.position()) > 1.5 * 1.5) return false;
            SOULFLARE_PRIMED_UNTIL.put(player.getUUID(), now + Config.SOULFLARE_PRIMED_WINDOW_TICKS.get());
            if (player.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.SOUL, player.getX(), player.getY() + 1, player.getZ(), 12, 0.3, 0.4, 0.3, 0.02);
            }
            return true;
        });
    }

    private boolean isNearLavaOrMagma(ServerPlayer player) {
        BlockPos pos = player.blockPosition();
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
            BlockState state = player.level().getBlockState(p);
            if (state.getFluidState().is(FluidTags.LAVA) || state.is(Blocks.MAGMA_BLOCK)) return true;
        }
        return false;
    }
}
