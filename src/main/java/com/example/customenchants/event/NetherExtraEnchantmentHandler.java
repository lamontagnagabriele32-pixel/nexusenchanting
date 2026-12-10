package com.example.customenchants.event;

import com.example.customenchants.enchantment.ModEnchantments;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.MobSplitEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class NetherExtraEnchantmentHandler {

    private static final Map<UUID, Integer> HELLFIRE_STACKS = new HashMap<>();
    private static final Map<UUID, Long> HELLFIRE_LAST_HIT = new HashMap<>();
    private static final Map<UUID, Integer> AEGIS_STACKS = new HashMap<>();
    private static final Map<UUID, Long> AEGIS_LAST_HIT = new HashMap<>();
    private static final UUID AEGIS_MODIFIER_ID = UUID.fromString("6f3e2c2a-6e77-4e2a-9a2e-000000000005");
    private static final String NO_SPLIT_TAG = "nexus_enchanting_core_destruction";

    // ---------------------------------------------------------------- defender-side: Piglin Deception, Hellbane bonus, Wither Protection

    @SubscribeEvent
    public void onDamagePre(LivingDamageEvent.Pre event) {
        LivingEntity victim = event.getEntity();
        DamageSource source = event.getSource();

        if (victim instanceof ServerPlayer player && source.getEntity() instanceof AbstractPiglin) {
            int lvl = ModEnchantments.levelOnEquipment(player, ModEnchantments.PIGLIN_DECEPTION);
            if (lvl > 0) {
                event.setNewDamage(0);
                return;
            }
        }

        if (source.getEntity() instanceof ServerPlayer attacker) {
            ItemStack weapon = attacker.getMainHandItem();
            int lvl = ModEnchantments.levelOn(attacker, ModEnchantments.HELLBANE, weapon);
            if (lvl > 0 && victim.fireImmune()) {
                event.setNewDamage(event.getNewDamage() * (1.0F + 0.2F * lvl));
            }
            if (source.getDirectEntity() != attacker || event.getNewDamage() <= 0) return;

            int soulFire = ModEnchantments.levelOn(attacker, ModEnchantments.SOUL_FIRE_ASPECT, weapon);
            event.setNewDamage(event.getNewDamage() + 2.0F * soulFire);

            int hellfire = ModEnchantments.levelOn(attacker, ModEnchantments.HELLFIRE, weapon);
            if (hellfire > 0) {
                UUID id = attacker.getUUID();
                long now = attacker.level().getGameTime();
                long lastHit = HELLFIRE_LAST_HIT.getOrDefault(id, Long.MIN_VALUE);
                int stacks = lastHit != Long.MIN_VALUE && now - lastHit < 100
                        ? Math.min(10 * hellfire, HELLFIRE_STACKS.getOrDefault(id, 0) + 1) : 1;
                HELLFIRE_STACKS.put(id, stacks);
                HELLFIRE_LAST_HIT.put(id, now);
                if (stacks > 1) event.setNewDamage(event.getNewDamage() + 0.6F * stacks);
            }

            int barrage = ModEnchantments.levelOn(attacker, ModEnchantments.INFERNAL_BARRAGE, weapon);
            if (barrage > 0 && attacker.getRandom().nextDouble() < 0.12 * barrage) {
                // Add the extra damage to this hit so vanilla's hurt cooldown cannot swallow it.
                event.setNewDamage(event.getNewDamage() * 1.5F);
                if (attacker.level() instanceof ServerLevel level) {
                    level.sendParticles(ParticleTypes.FLAME, victim.getX(), victim.getY() + 1.1, victim.getZ(), 10, 0.25, 0.3, 0.25, 0.04);
                    level.sendParticles(ParticleTypes.CRIT, victim.getX(), victim.getY() + 1.1, victim.getZ(), 6, 0.25, 0.3, 0.25, 0.1);
                }
            }
        }
    }

    @SubscribeEvent
    public void onDamageDealt(LivingDamageEvent.Post event) {
        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof ServerPlayer attacker)
                || source.getDirectEntity() != attacker || event.getNewDamage() <= 0) return;

        LivingEntity victim = event.getEntity();
        ItemStack weapon = attacker.getMainHandItem();
        int soulFire = ModEnchantments.levelOn(attacker, ModEnchantments.SOUL_FIRE_ASPECT, weapon);
        if (soulFire > 0) {
            int fireTicks = 60 * soulFire;
            victim.setRemainingFireTicks(Math.max(victim.getRemainingFireTicks(), fireTicks));
            victim.getPersistentData().putLong(SOUL_FIRE_TAG, attacker.level().getGameTime() + fireTicks);
            if (attacker.level() instanceof ServerLevel level) {
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, victim.getX(), victim.getY() + 1, victim.getZ(), 12, 0.25, 0.35, 0.25, 0.03);
            }
        }
        if (ModEnchantments.levelOn(attacker, ModEnchantments.HELLFIRE, weapon) > 0) {
            int stacks = HELLFIRE_STACKS.getOrDefault(attacker.getUUID(), 0);
            if (stacks > 1 && attacker.level() instanceof ServerLevel level) {
                level.sendParticles(ParticleTypes.FLAME, victim.getX(), victim.getY() + 1, victim.getZ(), 2 + stacks, 0.2, 0.3, 0.2, 0.01);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onCoreDestruction(LivingDeathEvent event) {
        if (event.getEntity() instanceof net.minecraft.world.entity.monster.Slime slime
                && event.getSource().getEntity() instanceof ServerPlayer attacker
                && event.getSource().getDirectEntity() == attacker
                && ModEnchantments.levelOn(attacker, ModEnchantments.CORE_DESTRUCTION, attacker.getMainHandItem()) > 0) {
            slime.getPersistentData().putBoolean(NO_SPLIT_TAG, true);
        }
    }

    @SubscribeEvent
    public void onSlimeSplit(MobSplitEvent event) {
        if (event.getParent().getPersistentData().getBoolean(NO_SPLIT_TAG)) {
            event.setCanceled(true);
        }
    }

    private static final String SOUL_FIRE_TAG = "nexus_enchanting_soul_fire_until";

    /** Keeps Soul Fire Aspect's blue particles visible for the whole burn, not just the initial hit. */
    @SubscribeEvent
    public void onEntityTickSoulFireParticles(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity entity)) return;
        var data = entity.getPersistentData();
        if (!data.contains(SOUL_FIRE_TAG)) return;
        long until = data.getLong(SOUL_FIRE_TAG);
        long now = entity.level().getGameTime();
        if (now > until) {
            data.remove(SOUL_FIRE_TAG);
            return;
        }
        if (now % 5 == 0 && entity.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, entity.getX(), entity.getY() + 0.8, entity.getZ(), 2, 0.2, 0.3, 0.2, 0.01);
        }
    }

    @SubscribeEvent
    public void onPlayerHurtObsidianAegis(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getNewDamage() <= 0) return;
        int lvl = ModEnchantments.levelOnEquipment(player, ModEnchantments.OBSIDIAN_AEGIS);
        if (lvl <= 0) return;
        long now = player.level().getGameTime();
        long lastHit = AEGIS_LAST_HIT.getOrDefault(player.getUUID(), 0L);
        int stacks = (now - lastHit < 100) ? Math.min(6 * lvl, AEGIS_STACKS.getOrDefault(player.getUUID(), 0) + 1) : 1;
        AEGIS_STACKS.put(player.getUUID(), stacks);
        AEGIS_LAST_HIT.put(player.getUUID(), now);
        // No visible feedback before this - the armor bonus was only checkable via F3, which made
        // it look like nothing was happening. A small particle + actionbar note fixes that.
        if (player.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.CRIT, player.getX(), player.getY() + 1, player.getZ(), 6, 0.3, 0.3, 0.3, 0.02);
        }
        player.displayClientMessage(net.minecraft.network.chat.Component.literal("Obsidian Aegis: " + stacks + " stack" + (stacks == 1 ? "" : "s")), true);
    }

    // ---------------------------------------------------------------- per-tick: Pyro Mending, Wither Protection, stack decay, Obsidian Aegis attribute

    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Pre event) {
        ServerPlayer player = event.getEntity() instanceof ServerPlayer sp ? sp : null;
        if (player == null) return;

        applyWitherProtection(player);
        applyObsidianAegisAttribute(player);
        decayStacks(player);
    }

    private void applyWitherProtection(ServerPlayer player) {
        int lvl = ModEnchantments.levelOnEquipment(player, ModEnchantments.WITHER_PROTECTION);
        if (lvl <= 0 || !player.hasEffect(MobEffects.WITHER)) return;
        if (player.tickCount % 20 == 0) {
            player.heal(0.5F);
        }
    }

    /** Pyro Mending: repair equipped gear a little whenever fire/lava damage is taken. */
    @SubscribeEvent
    public void onDamageTakenPyroMending(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!event.getSource().is(net.minecraft.tags.DamageTypeTags.IS_FIRE)) return;
        int lvl = ModEnchantments.levelOnEquipment(player, ModEnchantments.PYRO_MENDING);
        if (lvl <= 0) return;
        for (ItemStack stack : player.getInventory().armor) {
            if (stack.isDamaged()) {
                stack.setDamageValue(Math.max(0, stack.getDamageValue() - lvl));
                break;
            }
        }
    }

    private void applyObsidianAegisAttribute(ServerPlayer player) {
        AttributeInstance armor = player.getAttribute(Attributes.ARMOR);
        if (armor == null) return;
        int level = ModEnchantments.levelOnEquipment(player, ModEnchantments.OBSIDIAN_AEGIS);
        int stacks = Math.min(6 * level, AEGIS_STACKS.getOrDefault(player.getUUID(), 0));
        if (level == 0) {
            AEGIS_STACKS.remove(player.getUUID());
            AEGIS_LAST_HIT.remove(player.getUUID());
        }
        var resId = net.minecraft.resources.ResourceLocation.parse("nexus_enchanting:obsidian_aegis");
        AttributeModifier existing = armor.getModifier(resId);
        if (stacks <= 0) {
            if (existing != null) armor.removeModifier(resId);
            return;
        }
        double value = stacks * 0.5;
        if (existing != null && existing.amount() == value) return;
        if (existing != null) armor.removeModifier(resId);
        armor.addTransientModifier(new AttributeModifier(resId, value, AttributeModifier.Operation.ADD_VALUE));
    }

    private void decayStacks(ServerPlayer player) {
        if (player.tickCount % 40 != 0) return;
        UUID id = player.getUUID();
        long now = player.level().getGameTime();

        if (now - HELLFIRE_LAST_HIT.getOrDefault(id, 0L) > 100) {
            HELLFIRE_STACKS.computeIfPresent(id, (k, v) -> Math.max(0, v - 1));
        }
        if (now - AEGIS_LAST_HIT.getOrDefault(id, 0L) > 100) {
            AEGIS_STACKS.computeIfPresent(id, (k, v) -> Math.max(0, v - 1));
        }
    }
}
