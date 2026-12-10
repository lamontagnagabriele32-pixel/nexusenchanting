package com.example.customenchants.event;

import com.example.customenchants.block.ModBlocks;
import com.example.customenchants.config.Config;
import com.example.customenchants.enchantment.ModEnchantments;
import com.example.customenchants.util.CooldownStore;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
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
import net.minecraft.world.level.block.LiquidBlock;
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
    private static final Map<UUID, GlobalPos> RECALL_ANCHOR = new HashMap<>();
    private static final List<SoulFlareMarker> SOUL_FLARES = new ArrayList<>();

    private record SoulFlareMarker(ServerLevel level, Vec3 pos, long expiresAt) {}

    // ---------------------------------------------------------------- Soulflare (mark on kill, empower on walk-through)

    @SubscribeEvent
    public void onKillSoulflare(LivingDeathEvent event) {
        if (!Config.ENABLE_SOULFLARE.get()) return;
        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof ServerPlayer player) || source.getDirectEntity() != player) return;
        ServerLevel serverLevel = player.serverLevel();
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
        if (!(source.getEntity() instanceof ServerPlayer attacker)
                || source.getDirectEntity() != attacker || event.getNewDamage() <= 0) return;
        LivingEntity victim = event.getEntity();
        long now = attacker.level().getGameTime();

        if (Config.ENABLE_SOULFLARE.get() && SOULFLARE_PRIMED_UNTIL.getOrDefault(attacker.getUUID(), 0L) > now) {
            victim.setRemainingFireTicks(Math.max(victim.getRemainingFireTicks(), Config.SOULFLARE_BURN_TICKS.get()));
            SOULFLARE_PRIMED_UNTIL.remove(attacker.getUUID());
            if (attacker.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, victim.getX(), victim.getY() + 1, victim.getZ(), 10, 0.2, 0.3, 0.2, 0.02);
            }
        }

    }

    @SubscribeEvent
    public void onMagmaheartAttack(LivingDamageEvent.Pre event) {
        if (!Config.ENABLE_MAGMAHEART.get() || event.getNewDamage() <= 0
                || !(event.getSource().getEntity() instanceof ServerPlayer attacker)
                || event.getSource().getDirectEntity() != attacker
                || ModEnchantments.levelOnEquipment(attacker, ModEnchantments.MAGMAHEART) <= 0) return;

        Double stored = HEAT.remove(attacker.getUUID());
        if (stored == null || stored <= 0) return;
        event.setNewDamage(event.getNewDamage() + stored.floatValue());
        LivingEntity victim = event.getEntity();
        if (attacker.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.LAVA, victim.getX(), victim.getY() + 1, victim.getZ(), 8, 0.3, 0.3, 0.3, 0.02);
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
        checkSoulflarePickup(player);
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
        var crust = ModBlocks.CINDERSTEP_CRUST.get();
        int delay = Config.CINDERSTEP_DURATION_PER_LEVEL.get() * lvl;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                BlockPos pos = feet.offset(dx, -1, dz);
                if (!level.hasChunkAt(pos)) continue;
                BlockState state = level.getBlockState(pos);
                if (state.is(Blocks.LAVA) && level.setBlockAndUpdate(pos,
                        crust.defaultBlockState().setValue(LiquidBlock.LEVEL, state.getValue(LiquidBlock.LEVEL)))) {
                    level.scheduleTick(pos, crust, delay);
                }
            }
        }
    }

    public static void tryInfernalRecall(ServerPlayer player) {
        if (!Config.ENABLE_INFERNAL_RECALL.get()) return;
        int lvl = ModEnchantments.levelOnEquipment(player, ModEnchantments.INFERNAL_RECALL);
        if (lvl <= 0) return;

        GlobalPos anchor = RECALL_ANCHOR.get(player.getUUID());
        if (anchor == null || !anchor.dimension().equals(player.level().dimension())) {
            RECALL_ANCHOR.put(player.getUUID(), GlobalPos.of(player.level().dimension(), player.blockPosition()));
            player.displayClientMessage(net.minecraft.network.chat.Component.literal("Infernal Recall: anchor set"), true);
            if (player.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, player.getX(), player.getY() + 1, player.getZ(), 20, 0.3, 0.5, 0.3, 0.02);
            }
        } else {
            Vec3 landing = Vec3.atBottomCenterOf(anchor.pos());
            if (!player.level().hasChunkAt(anchor.pos()) || !player.level().getWorldBorder().isWithinBounds(anchor.pos())
                    || !player.level().noCollision(player, player.getBoundingBox().move(landing.subtract(player.position())))) return;
            player.teleportTo(landing.x, landing.y, landing.z);
            player.resetFallDistance();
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
