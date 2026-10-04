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
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The 9 extra "one-liner" Nether enchantments from the design doc (originally marked as drafts
 * needing a rename, implemented as-named on request). Kept in their own file since the main
 * NetherEnchantmentHandler was already sizeable.
 *
 * Honest simplifications:
 * - Soul Fire Aspect: vanilla's on-fire body overlay is always the orange texture regardless of
 *   fire source (there's no generic hook to recolor it blue for an arbitrary entity without a
 *   renderer mixin), so this can't be fixed at the texture level. What WAS fixable, and is now
 *   fixed: soul-fire-colored particles used to only burst once on the initial hit, making the
 *   effect barely noticeable; now the victim keeps emitting SOUL_FIRE_FLAME particles every few
 *   ticks for the whole burn duration via a tagged entity-tick check, so the soul-fire look is
 *   continuously visible even though the body texture itself stays vanilla orange.
 * - Core Destruction: there's no clean event to cancel a Slime's split-on-death outright, so this
 *   marks the kill position/time and then removes small Slime/MagmaCube children as soon as they
 *   join the level near that mark (EntityJoinLevelEvent) instead of waiting for the next player
 *   tick to sweep them up - this makes the split much less visible than before, though the children
 *   may still exist for a single tick before being discarded (a hard engine limit, not a bug).
 * - Wither Protection: implemented as periodic partial healing while Wither is active (approximates
 *   "reduces damage frequency") rather than truly shortening the vanilla effect's duration.
 */
public class NetherExtraEnchantmentHandler {

    private static final Map<UUID, Integer> HELLFIRE_STACKS = new HashMap<>();
    private static final Map<UUID, Long> HELLFIRE_LAST_HIT = new HashMap<>();
    private static final Map<UUID, Integer> AEGIS_STACKS = new HashMap<>();
    private static final Map<UUID, Long> AEGIS_LAST_HIT = new HashMap<>();
    private static final UUID AEGIS_MODIFIER_ID = UUID.fromString("6f3e2c2a-6e77-4e2a-9a2e-000000000005");
    private static final java.util.List<PendingNoSplit> NO_SPLIT = new java.util.ArrayList<>();

    private record PendingNoSplit(net.minecraft.world.level.Level level, net.minecraft.world.phys.Vec3 pos, long expiresAt) {}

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
            int lvl = ModEnchantments.levelOn(attacker, ModEnchantments.HELLBANE, attacker.getMainHandItem());
            if (lvl > 0 && victim.fireImmune()) {
                event.setNewDamage(event.getNewDamage() * (1.0F + 0.2F * lvl));
            }
        }
    }

    // ---------------------------------------------------------------- attacker-side: Soul Fire Aspect, Core Destruction mark,
    // Hellfire stacking, Infernal Barrage, Obsidian Aegis charge trigger

    @SubscribeEvent
    public void onDamageDealt(LivingDamageEvent.Post event) {
        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof ServerPlayer attacker)) return;
        LivingEntity victim = event.getEntity();
        ItemStack weapon = attacker.getMainHandItem();
        long now = attacker.level().getGameTime();

        int soulFireLvl = ModEnchantments.levelOn(attacker, ModEnchantments.SOUL_FIRE_ASPECT, weapon);
        if (soulFireLvl > 0) {
            int fireTicks = 60 * soulFireLvl;
            victim.setRemainingFireTicks(Math.max(victim.getRemainingFireTicks(), fireTicks));
            victim.hurt(attacker.damageSources().magic(), 2.0F * soulFireLvl);
            // mark so the entity-tick handler below keeps emitting soul-fire-colored particles for
            // as long as this burn lasts, instead of a single easy-to-miss burst
            victim.getPersistentData().putLong(SOUL_FIRE_TAG, now + fireTicks);
            if (attacker.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, victim.getX(), victim.getY() + 1, victim.getZ(), 12, 0.25, 0.35, 0.25, 0.03);
            }
        }

        int coreLvl = ModEnchantments.levelOn(attacker, ModEnchantments.CORE_DESTRUCTION, weapon);
        if (coreLvl > 0 && (victim instanceof net.minecraft.world.entity.monster.Slime)) {
            NO_SPLIT.add(new PendingNoSplit(attacker.level(), victim.position(), now + 10));
        }

        int hellfireLvl = ModEnchantments.levelOn(attacker, ModEnchantments.HELLFIRE, weapon);
        if (hellfireLvl > 0) {
            long lastHit = HELLFIRE_LAST_HIT.getOrDefault(attacker.getUUID(), 0L);
            int stacks = (now - lastHit < 100) ? Math.min(10 * hellfireLvl, HELLFIRE_STACKS.getOrDefault(attacker.getUUID(), 0) + 1) : 1;
            HELLFIRE_STACKS.put(attacker.getUUID(), stacks);
            HELLFIRE_LAST_HIT.put(attacker.getUUID(), now);
            // Bumped up from 0.3F/stack (barely noticeable) after reports it was hard to tell if
            // this enchant was doing anything at all.
            if (stacks > 1) {
                victim.hurt(attacker.damageSources().magic(), 0.6F * stacks);
                if (attacker.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.FLAME, victim.getX(), victim.getY() + 1, victim.getZ(), 2 + stacks, 0.2, 0.3, 0.2, 0.01);
                }
            }
        }

        int barrageLvl = ModEnchantments.levelOn(attacker, ModEnchantments.INFERNAL_BARRAGE, weapon);
        if (barrageLvl > 0 && !event.getSource().is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION)) {
            if (attacker.getRandom().nextDouble() < 0.12 * barrageLvl) {
                victim.hurt(attacker.damageSources().mobAttack(attacker), (float) event.getNewDamage() * 0.5F);
                // visible indicator for the automatic second hit, requested after reports that it
                // was impossible to tell whether this had actually triggered
                if (attacker.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.FLAME, victim.getX(), victim.getY() + 1.1, victim.getZ(), 10, 0.25, 0.3, 0.25, 0.04);
                    sl.sendParticles(ParticleTypes.CRIT, victim.getX(), victim.getY() + 1.1, victim.getZ(), 6, 0.2, 0.25, 0.2, 0.1);
                }
            }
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
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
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

    // ---------------------------------------------------------------- per-tick: Pyro Mending, Wither Protection, stack decay, Obsidian Aegis attribute, no-split cleanup

    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Pre event) {
        ServerPlayer player = event.getEntity() instanceof ServerPlayer sp ? sp : null;
        if (player == null) return;

        applyWitherProtection(player);
        applyObsidianAegisAttribute(player);
        decayStacks(player);
        cleanupNoSplit(player.level() instanceof ServerLevel sl ? sl : null);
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
        int stacks = AEGIS_STACKS.getOrDefault(player.getUUID(), 0);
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

    /** Catches small Slime/MagmaCube children the instant they join the level near a Core
     *  Destruction kill, instead of waiting for the next player-tick sweep - makes the split much
     *  less visible than before (it can still exist for a single tick; that's an engine limit). */
    @SubscribeEvent
    public void onSlimeChildSpawn(EntityJoinLevelEvent event) {
        if (NO_SPLIT.isEmpty()) return;
        if (!(event.getEntity() instanceof net.minecraft.world.entity.monster.Slime slime)) return;
        if (slime.getSize() >= 4) return;
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        long now = level.getGameTime();
        for (PendingNoSplit pending : NO_SPLIT) {
            if (pending.level() != level) continue;
            if (now > pending.expiresAt()) continue;
            if (pending.pos().closerThan(slime.position(), 1.5)) {
                net.minecraft.world.item.Item lootItem = slime instanceof net.minecraft.world.entity.monster.MagmaCube
                        ? net.minecraft.world.item.Items.MAGMA_CREAM
                        : net.minecraft.world.item.Items.SLIME_BALL;
                if (level.random.nextFloat() < 0.5F) {
                    net.minecraft.world.entity.item.ItemEntity drop = new net.minecraft.world.entity.item.ItemEntity(
                            level, slime.getX(), slime.getY(), slime.getZ(), new ItemStack(lootItem));
                    level.addFreshEntity(drop);
                }
                event.setCanceled(true);
                return;
            }
        }
    }

    private void cleanupNoSplit(ServerLevel level) {
        if (level == null || NO_SPLIT.isEmpty()) return;
        long now = level.getGameTime();
        java.util.Iterator<PendingNoSplit> it = NO_SPLIT.iterator();
        while (it.hasNext()) {
            PendingNoSplit pending = it.next();
            if (pending.level() != level) continue;
            if (now > pending.expiresAt()) {
                it.remove();
                continue;
            }
            for (net.minecraft.world.entity.monster.Slime slime : level.getEntitiesOfClass(
                    net.minecraft.world.entity.monster.Slime.class, new net.minecraft.world.phys.AABB(pending.pos(), pending.pos()).inflate(1.5))) {
                if (slime.getSize() < 4) {
                    // Discarding a child slime skips its normal death/loot handling entirely, so
                    // grant the equivalent drop by hand before removing it instead of the player
                    // just losing that loot outright.
                    net.minecraft.world.item.Item lootItem = slime instanceof net.minecraft.world.entity.monster.MagmaCube
                            ? net.minecraft.world.item.Items.MAGMA_CREAM
                            : net.minecraft.world.item.Items.SLIME_BALL;
                    if (level.random.nextFloat() < 0.5F) {
                        net.minecraft.world.entity.item.ItemEntity drop = new net.minecraft.world.entity.item.ItemEntity(
                                level, slime.getX(), slime.getY(), slime.getZ(), new ItemStack(lootItem));
                        level.addFreshEntity(drop);
                    }
                    slime.discard();
                }
            }
        }
    }
}
