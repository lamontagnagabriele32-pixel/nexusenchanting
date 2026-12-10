package com.example.customenchants.event;

import com.example.customenchants.enchantment.ModEnchantments;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.event.entity.player.ItemFishedEvent;

public class OceanExtraEnchantmentHandler {

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onShieldBlock(LivingShieldBlockEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || !event.getOriginalBlock() || !event.getBlocked() || event.getBlockedDamage() <= 0
                || !player.isEyeInFluid(FluidTags.WATER)) {
            return;
        }

        int level = ModEnchantments.levelOn(player, ModEnchantments.BUBBLE_GUARD, player.getUseItem());
        if (level > 0) {
            player.setAirSupply(Math.min(player.getMaxAirSupply(), player.getAirSupply() + 30 * level));
        }
    }

    // ---------------------------------------------------------------- Depth Angler: better treasure odds while fishing deep

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onFished(ItemFishedEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ItemStack rod = player.getMainHandItem();
        if (!rod.is(net.minecraft.world.item.Items.FISHING_ROD)) {
            rod = player.getOffhandItem();
        }
        int lvl = ModEnchantments.levelOn(player, ModEnchantments.DEPTH_ANGLER, rod);
        if (lvl <= 0) return;

        FishingHook hook = event.getHookEntity();
        BlockPos.MutableBlockPos cursor = hook.blockPosition().mutable();
        int waterDepth = 0;
        if (!player.level().getFluidState(cursor).is(FluidTags.WATER)) {
            cursor.move(0, -1, 0);
        }
        while (waterDepth < 30 && player.level().getFluidState(cursor).is(FluidTags.WATER)) {
            waterDepth++;
            cursor.move(0, -1, 0);
        }

        double bonusChance = Math.min(0.6, (waterDepth / 6.0) * 0.12 * lvl);
        if (player.getRandom().nextDouble() < bonusChance) {
            ItemStack treasure = new ItemStack(net.minecraft.world.item.Items.NAUTILUS_SHELL);
            if (!player.addItem(treasure)) player.drop(treasure, false);
        }
    }

    // ---------------------------------------------------------------- Sinking Strike: pushes hit victims downward in water

    @SubscribeEvent
    public void onDamageDealt(LivingDamageEvent.Post event) {
        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof ServerPlayer attacker)
                || source.getDirectEntity() != attacker || event.getNewDamage() <= 0) return;
        LivingEntity victim = event.getEntity();
        if (!victim.isInWater()) return;
        int lvl = ModEnchantments.levelOn(attacker, ModEnchantments.SINKING_STRIKE, attacker.getMainHandItem());
        if (lvl <= 0) return;
        victim.setDeltaMovement(victim.getDeltaMovement().add(0, -0.35 * lvl, 0));
        victim.hurtMarked = true;
    }
}
