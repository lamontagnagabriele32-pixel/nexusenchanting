package com.example.customenchants.event;

import com.example.customenchants.enchantment.ModEnchantments;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class SkulkExtraEnchantmentHandler {

    private static final Map<UUID, Long> EROSION_MARK_EXPIRES = new HashMap<>();

    // ---------------------------------------------------------------- Skulk Adaptation (counter Darkness)

    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Pre event) {
        ServerPlayer player = event.getEntity() instanceof ServerPlayer sp ? sp : null;
        if (player == null) return;
        int lvl = ModEnchantments.levelOnEquipment(player, ModEnchantments.SKULK_ADAPTATION);
        if (lvl > 0 && player.hasEffect(MobEffects.DARKNESS) && (lvl >= 2 || player.tickCount % 40 == 0)) {
            player.removeEffect(MobEffects.DARKNESS);
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 60, 0, true, false));
        }
    }

    // ---------------------------------------------------------------- Sonic Cleave, Catalyst Absorption, Life Erosion mark

    @SubscribeEvent
    public void onDamageDealt(LivingDamageEvent.Post event) {
        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof ServerPlayer attacker)
                || source.getDirectEntity() != attacker || event.getNewDamage() <= 0) return;
        LivingEntity victim = event.getEntity();
        ItemStack weapon = attacker.getMainHandItem();

        int erosionLvl = ModEnchantments.levelOn(attacker, ModEnchantments.LIFE_EROSION, weapon);
        if (erosionLvl > 0) {
            EROSION_MARK_EXPIRES.put(victim.getUUID(), attacker.level().getGameTime() + 100L * erosionLvl);
        }
    }

    @SubscribeEvent
    public void onSonicCleave(LivingDamageEvent.Pre event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer attacker)
                || event.getSource().getDirectEntity() != attacker || event.getNewDamage() <= 0) return;
        int level = ModEnchantments.levelOn(attacker, ModEnchantments.SONIC_CLEAVE, attacker.getMainHandItem());
        if (level > 0) {
            float armor = (float) event.getEntity().getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR);
            event.setNewDamage(event.getNewDamage() + armor * 0.15F * level);
        }
    }

    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
    public void onKillCatalystAbsorption(LivingDeathEvent event) {
        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof ServerPlayer attacker) || source.getDirectEntity() != attacker
                || event.getEntity() instanceof net.minecraft.world.entity.player.Player) return;
        int lvl = ModEnchantments.levelOn(attacker, ModEnchantments.CATALYST_ABSORPTION, attacker.getMainHandItem());
        if (lvl <= 0) return;
        attacker.giveExperiencePoints(3 * lvl);
    }

    @SubscribeEvent
    public void onExperienceDrop(net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent event) {
        if (event.getAttackingPlayer() == null || event.getEntity() instanceof net.minecraft.world.entity.player.Player) return;
        int lvl = ModEnchantments.levelOn(event.getAttackingPlayer(), ModEnchantments.CATALYST_ABSORPTION, event.getAttackingPlayer().getMainHandItem());
        if (lvl <= 0) return;
        event.setDroppedExperience((int) (event.getDroppedExperience() * (1.0 + 0.25 * lvl)));
    }

    /** Life Erosion: while a victim is marked, any healing they'd receive is reduced. */
    @SubscribeEvent
    public void onHeal(LivingHealEvent event) {
        Long expires = EROSION_MARK_EXPIRES.get(event.getEntity().getUUID());
        if (expires == null || event.getEntity().level().getGameTime() > expires) return;
        event.setAmount(event.getAmount() * 0.4F);
    }
}
