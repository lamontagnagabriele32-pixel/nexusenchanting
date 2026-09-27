package com.example.customenchants.event;

import com.example.customenchants.enchantment.ModEnchantments;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.ItemFishedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * 5 extra "Ocean" one-liner enchantments. "Hydrodynamics" from the doc's one-liner list is
 * renamed Waterpierce here since that name was already used by a fully-implemented enchantment
 * earlier in the project (swim speed), and this one-liner is a different effect (projectiles
 * unaffected by water). Bubble Guard needs an actual shield-block event I'm not 100% sure of the
 * exact name/fields for - flagged like other similar cases in this project.
 *
 * Second pass after bug reports: Waterpierce now tags the arrow ONCE at spawn (persistent data)
 * instead of re-checking the shooter's currently-held item every tick - the player may have
 * already swapped away from the bow by the time the arrow is mid-flight, which made the old check
 * unreliable. Depth Angler now measures the actual water column depth under the fishing bobber
 * (the old version used the PLAYER's own Y, which is usually at/above the surface since you fish
 * from land or a boat - depth was almost always ~0, so the bonus chance was too, which is the
 * likely reason it looked broken). Sinking Strike's pull is stronger. Upstream now cancels the
 * actual fluid flow vector instead of a blanket velocity damp, which is a more direct match for
 * "prevents being pushed by flowing water" and stops it from also fighting normal swimming.
 */
public class OceanExtraEnchantmentHandler {

    private static final String WATERPIERCE_TAG = "nexus_enchanting_waterpierce";

    // ---------------------------------------------------------------- Waterpierce: boosts arrows/tridents while wet

    @SubscribeEvent
    public void onProjectileSpawn(EntityJoinLevelEvent event) {
        if (!(event.getEntity() instanceof AbstractArrow arrow)) return;
        if (!(arrow.getOwner() instanceof ServerPlayer owner)) return;
        int lvl = ModEnchantments.levelOn(owner, ModEnchantments.WATERPIERCE, owner.getMainHandItem());
        if (lvl > 0) {
            arrow.getPersistentData().putInt(WATERPIERCE_TAG, lvl);
        }
    }

    @SubscribeEvent
    public void onProjectileTick(net.neoforged.neoforge.event.tick.EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Projectile projectile)) return;
        if (!projectile.isInWater()) return;
        int lvl = projectile.getPersistentData().getInt(WATERPIERCE_TAG);
        if (lvl <= 0) return;
        // Water normally saps a lot of a projectile's speed each tick; this claws some of it back.
        projectile.setDeltaMovement(projectile.getDeltaMovement().scale(1.0 + 0.25 * lvl));
    }

    // ---------------------------------------------------------------- Depth Angler: better treasure odds while fishing deep

    @SubscribeEvent
    public void onFished(ItemFishedEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ItemStack rod = player.getMainHandItem();
        int lvl = ModEnchantments.levelOn(player, ModEnchantments.DEPTH_ANGLER, rod);
        if (lvl <= 0) return;

        FishingHook hook = event.getHookEntity();
        BlockPos.MutableBlockPos cursor = hook.blockPosition().mutable();
        int waterDepth = 0;
        while (waterDepth < 30 && player.level().getFluidState(cursor).is(FluidTags.WATER)) {
            waterDepth++;
            cursor.move(0, -1, 0);
        }

        double bonusChance = Math.min(0.6, (waterDepth / 6.0) * 0.12 * lvl);
        if (player.getRandom().nextDouble() < bonusChance) {
            player.getInventory().add(new ItemStack(net.minecraft.world.item.Items.NAUTILUS_SHELL));
        }
    }

    // ---------------------------------------------------------------- Sinking Strike: pushes hit victims downward in water

    @SubscribeEvent
    public void onDamageDealt(LivingDamageEvent.Post event) {
        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof ServerPlayer attacker)) return;
        LivingEntity victim = event.getEntity();
        if (!victim.isInWater()) return;
        int lvl = ModEnchantments.levelOn(attacker, ModEnchantments.SINKING_STRIKE, attacker.getMainHandItem());
        if (lvl <= 0) return;
        victim.setDeltaMovement(victim.getDeltaMovement().add(0, -0.35 * lvl, 0));
        victim.hurtMarked = true;
    }

    // ---------------------------------------------------------------- per-tick: Upstream (resist water current)

    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Pre event) {
        ServerPlayer player = event.getEntity() instanceof ServerPlayer sp ? sp : null;
        if (player == null) return;
        ItemStack boots = player.getItemBySlot(EquipmentSlot.FEET);
        int lvl = ModEnchantments.levelOn(player, ModEnchantments.UPSTREAM, boots);
        if (lvl <= 0 || !player.isInWater()) return;

        BlockPos pos = player.blockPosition();
        FluidState fluidState = player.level().getFluidState(pos);
        if (!fluidState.is(FluidTags.WATER) || fluidState.isSource()) return; // only cancel actual current, not still water
        Vec3 flow = fluidState.getFlow(player.level(), pos);
        if (flow.lengthSqr() < 1.0E-6) return;
        player.setDeltaMovement(player.getDeltaMovement().subtract(flow.scale(0.6 + 0.3 * lvl)));
    }
}
