package com.example.customenchants.event;

import com.example.customenchants.config.Config;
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
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * All 7 "Ocean" theme enchantments live here, kept separate from EnchantmentEventHandler just to
 * avoid that file growing unwieldy. Same caveats as the rest of the mod: written from memory
 * against the real 1.21.1 NeoForge API where possible.
 */
public class OceanEnchantmentHandler {

    private static final UUID DEPTHBOUND_KB_MODIFIER_ID = UUID.fromString("6f3e2c2a-6e77-4e2a-9a2e-000000000004");
    private static final Map<UUID, Boolean> WAS_SPRINTING = new HashMap<>();

    // ---------------------------------------------------------------- Undertow (pull victim on hit underwater)

    @SubscribeEvent
    public void onDamageDealt(LivingDamageEvent.Post event) {
        DamageSource source = event.getSource();
        LivingEntity victim = event.getEntity();
        if (!(source.getEntity() instanceof LivingEntity attacker)
                || source.getDirectEntity() != attacker || event.getNewDamage() <= 0) return;

        if (Config.ENABLE_UNDERTOW.get() && victim.isInWater()) {
            ItemStack weapon = attacker.getMainHandItem();
            int lvl = ModEnchantments.levelOn(attacker, ModEnchantments.UNDERTOW, weapon);
            if (lvl > 0) {
                pushEntity(victim, attacker.position().subtract(victim.position()), Config.UNDERTOW_PULL_PER_LEVEL.get() * lvl);
            }
        }

        if (Config.ENABLE_ABYSSAL_BOND.get() && attacker.isUnderWater()) {
            int lvl = ModEnchantments.levelOn(attacker, ModEnchantments.ABYSSAL_BOND, attacker.getMainHandItem());
            if (lvl > 0) {
                int light = attacker.level().getMaxLocalRawBrightness(attacker.blockPosition());
                double extra = Config.ABYSSAL_BOND_KNOCKBACK_BONUS.get() * (15 - Math.min(15, light)) / 15.0;
                pushEntity(victim, victim.position().subtract(attacker.position()), extra);
            }
        }
    }

    /**
     * Applies an extra push to an entity and makes sure it actually reaches the client - setting
     * deltaMovement alone can be invisible for player-controlled entities unless hurtMarked is set,
     * since that's the flag the entity-tracking system checks to sync velocity back to the entity's
     * own controlling player (not just other observers).
     */
    private void pushEntity(LivingEntity entity, Vec3 direction, double strength) {
        if (direction.lengthSqr() < 1.0E-4 || strength <= 0) return;
        Vec3 scaled = direction.normalize().scale(strength);
        entity.setDeltaMovement(entity.getDeltaMovement().add(scaled.x, scaled.y * 0.3, scaled.z));
        entity.hurtMarked = true;
        if (entity instanceof ServerPlayer sp) {
            sp.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(sp));
        }
    }

    // ---------------------------------------------------------------- Saltblood (glow nearby aquatic mobs when hurt submerged)

    @SubscribeEvent
    public void onPlayerHurtSaltblood(LivingDamageEvent.Post event) {
        if (!Config.ENABLE_SALTBLOOD.get()) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!player.isUnderWater()) return;
        int lvl = ModEnchantments.levelOnEquipment(player, ModEnchantments.SALTBLOOD);
        if (lvl <= 0) return;

        double radius = Config.SALTBLOOD_RADIUS.get();
        AABB box = player.getBoundingBox().inflate(radius);
        for (LivingEntity nearby : player.level().getEntitiesOfClass(LivingEntity.class, box)) {
            if (nearby == player) continue;
            if (!nearby.isInWater()) continue;
            nearby.addEffect(new MobEffectInstance(MobEffects.GLOWING, Config.SALTBLOOD_DURATION_TICKS.get(), 0, false, false));
        }
        if (player.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.BUBBLE, player.getX(), player.getY() + 0.5, player.getZ(), 10, 0.3, 0.3, 0.3, 0.02);
        }
    }

    // ---------------------------------------------------------------- Dredger (pull nearby items when mining underwater)

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onBlockBreakDredger(BlockDropsEvent event) {
        if (!Config.ENABLE_DREDGER.get()) return;
        if (!(event.getBreaker() instanceof ServerPlayer player)) return;
        if (!player.isInWater()) return;
        int lvl = ModEnchantments.levelOn(player, ModEnchantments.DREDGER, event.getTool());
        if (lvl <= 0) return;
        if (player.getRandom().nextDouble() >= lvl * Config.DREDGER_CHANCE_PER_LEVEL.get()) return;

        double radius = lvl * Config.DREDGER_RADIUS_PER_LEVEL.get();
        AABB box = new AABB(event.getPos()).inflate(radius);
        for (var item : event.getDrops()) pullDrop(player, item);
        for (var item : player.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, box)) {
            pullDrop(player, item);
        }
    }

    private static void pullDrop(ServerPlayer player, net.minecraft.world.entity.item.ItemEntity item) {
        Vec3 pull = player.position().subtract(item.position());
        if (pull.lengthSqr() < 1.0E-4) return;
        item.setDeltaMovement(item.getDeltaMovement().add(pull.normalize().scale(0.15)));
        item.hurtMarked = true;
    }

    // ---------------------------------------------------------------- per-tick: Tidal Step, Depthbound, Leviathan's Wake

    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Pre event) {
        ServerPlayer player = event.getEntity() instanceof ServerPlayer sp ? sp : null;
        if (player == null) return;

        applyTidalStep(player);
        applyDepthbound(player);
        applyLeviathansWake(player);
    }

    private void applyTidalStep(ServerPlayer player) {
        if (!Config.ENABLE_TIDAL_STEP.get()) return;
        ItemStack boots = player.getItemBySlot(EquipmentSlot.FEET);
        int lvl = ModEnchantments.levelOn(player, ModEnchantments.TIDAL_STEP, boots);
        boolean sprintingNow = player.isSprinting() && player.isInWater();
        boolean wasSprinting = WAS_SPRINTING.getOrDefault(player.getUUID(), false);
        WAS_SPRINTING.put(player.getUUID(), sprintingNow);
        if (lvl <= 0 || wasSprinting || !sprintingNow) return;

        long now = player.level().getGameTime();
        if (CooldownStore.isOnCooldown(player, "tidal_step", now)) return;

        Vec3 look = player.getLookAngle();
        double burst = Config.TIDAL_STEP_BURST_PER_LEVEL.get() * lvl;
        player.setDeltaMovement(player.getDeltaMovement().add(look.x * burst, 0.05, look.z * burst));
        player.hurtMarked = true;
        CooldownStore.setCooldown(player, "tidal_step", now, Config.TIDAL_STEP_COOLDOWN_TICKS.get());
    }

    private void applyDepthbound(ServerPlayer player) {
        int lvl = Config.ENABLE_DEPTHBOUND.get() ? ModEnchantments.levelOnEquipment(player, ModEnchantments.DEPTHBOUND) : 0;
        AttributeInstance kb = player.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (lvl <= 0 || !player.isUnderWater()) {
            if (kb != null) {
                var resId = net.minecraft.resources.ResourceLocation.parse("nexus_enchanting:depthbound");
                if (kb.getModifier(resId) != null) kb.removeModifier(resId);
            }
            return;
        }

        int seaLevel = player.level().getSeaLevel();
        double depth = Math.max(0, seaLevel - player.getY());

        var resId = net.minecraft.resources.ResourceLocation.parse("nexus_enchanting:depthbound");
        if (kb != null) {
            boolean deepOrMore = depth >= Config.DEPTHBOUND_DEEP_THRESHOLD.get();
            if (deepOrMore && kb.getModifier(resId) == null) {
                kb.addTransientModifier(new AttributeModifier(resId, 0.3, AttributeModifier.Operation.ADD_VALUE));
            } else if (!deepOrMore && kb.getModifier(resId) != null) {
                kb.removeModifier(resId);
            }
        }

        if (depth >= Config.DEPTHBOUND_VERY_DEEP_THRESHOLD.get()) {
            player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 100, 0, true, false));
        }
        if (depth >= Config.DEPTHBOUND_EXTREME_THRESHOLD.get() && player.tickCount % 40 == 0) {
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 240, 0, true, false));
        }
    }

    private void applyLeviathansWake(ServerPlayer player) {
        if (!Config.ENABLE_LEVIATHANS_WAKE.get()) return;
        ItemStack boots = player.getItemBySlot(EquipmentSlot.FEET);
        int lvl = ModEnchantments.levelOn(player, ModEnchantments.LEVIATHANS_WAKE, boots);
        if (lvl <= 0 || !player.isInWater()) return;

        Vec3 velocity = player.getDeltaMovement();
        double horizontalSpeed = Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z);
        if (horizontalSpeed < Config.LEVIATHANS_WAKE_SPEED_THRESHOLD.get()) return;

        double radius = Config.LEVIATHANS_WAKE_RADIUS.get();
        AABB box = player.getBoundingBox().inflate(radius);
        Vec3 travelDir = velocity.normalize();
        Vec3 sideways = new Vec3(-travelDir.z, 0, travelDir.x);

        boolean affectedAnything = false;
        for (LivingEntity nearby : player.level().getEntitiesOfClass(LivingEntity.class, box)) {
            if (nearby == player) continue;
            nearby.setDeltaMovement(nearby.getDeltaMovement().add(sideways.scale(0.1)));
            nearby.hurtMarked = true;
            nearby.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0, false, false));
            affectedAnything = true;
        }
        for (Boat boat : player.level().getEntitiesOfClass(Boat.class, box)) {
            boat.setDeltaMovement(boat.getDeltaMovement().add(travelDir.scale(0.03)));
            boat.hurtMarked = true;
        }
        if (affectedAnything && player.level() instanceof ServerLevel sl && player.tickCount % 10 == 0) {
            sl.sendParticles(ParticleTypes.BUBBLE_COLUMN_UP, player.getX(), player.getY() + 0.3, player.getZ(), 6, 0.4, 0.1, 0.4, 0.02);
            sl.playSound(null, player.blockPosition(), net.minecraft.sounds.SoundEvents.DOLPHIN_SPLASH,
                    net.minecraft.sounds.SoundSource.PLAYERS, 0.5F, 1.0F);
        }
    }
}
