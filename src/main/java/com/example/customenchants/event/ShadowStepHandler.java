package com.example.customenchants.event;

import com.example.customenchants.config.Config;
import com.example.customenchants.enchantment.ModEnchantments;
import com.example.customenchants.particle.ModParticles;
import com.example.customenchants.util.CooldownStore;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Fully server-authoritative Shadow Step: the client only asks; every check is redone here. */
public final class ShadowStepHandler {

    private static final String MECHANIC = "shadow_step";

    private ShadowStepHandler() {}

    public static void tryShadowStep(ServerPlayer player) {
        if (!Config.ENABLE_SHADOW_STEP.get()) return;

        ItemStack boots = player.getItemBySlot(EquipmentSlot.FEET);
        int level = ModEnchantments.levelOn(player, ModEnchantments.SHADOW_STEP, boots);
        if (level <= 0) return;

        long now = player.level().getGameTime();
        if (CooldownStore.isOnCooldown(player, MECHANIC, now)) return;

        int distance = switch (level) {
            case 1 -> Config.SHADOW_STEP_DISTANCE_1.get();
            case 2 -> Config.SHADOW_STEP_DISTANCE_2.get();
            default -> Config.SHADOW_STEP_DISTANCE_3.get();
        };
        int cooldown = switch (level) {
            case 1 -> Config.SHADOW_STEP_COOLDOWN_1.get();
            case 2 -> Config.SHADOW_STEP_COOLDOWN_2.get();
            default -> Config.SHADOW_STEP_COOLDOWN_3.get();
        };

        ServerLevel level3d = (ServerLevel) player.level();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 start = player.position().add(0, 0.05, 0);

        Vec3 destination = findSafeDestination(level3d, player, start, look, distance);
        if (destination == null) {
            return; // no safe spot found: do not consume cooldown, simply fail silently (could also emit a message)
        }

        Vec3 origin = player.position();
        player.teleportTo(destination.x, destination.y, destination.z);
        player.fallDistance = 0;
        CooldownStore.setCooldown(player, MECHANIC, now, cooldown);

        level3d.sendParticles(ModParticles.SHADOW_SMOKE.get(), origin.x, origin.y + 1, origin.z, 20, 0.3, 0.4, 0.3, 0.02);
        level3d.sendParticles(ModParticles.SHADOW_SMOKE.get(), destination.x, destination.y + 1, destination.z, 20, 0.3, 0.4, 0.3, 0.02);
    }

    /**
     * Walks from just short of the max distance down to 1 block, looking for a spot where the
     * player's bounding box does not intersect solid blocks and there is solid ground (or the
     * player is already flying/swimming) - never teleports the player inside a wall.
     */
    private static Vec3 findSafeDestination(ServerLevel level, ServerPlayer player, Vec3 start, Vec3 look, int maxDistance) {
        AABB playerBox = player.getBoundingBox();
        for (double d = maxDistance; d >= 1.0; d -= 0.5) {
            Vec3 candidate = start.add(look.scale(d));
            AABB candidateBox = playerBox.move(candidate.subtract(player.position()));
            if (level.noCollision(player, candidateBox)) {
                // require the destination not to be floating in mid-air over a void more than a couple blocks (avoid huge fall damage abuse)
                BlockPos below = BlockPos.containing(candidate.x, candidate.y - 1, candidate.z);
                boolean hasFooting = !level.getBlockState(below).isAir() || player.isInWater() || player.getAbilities().flying;
                if (hasFooting || d <= 2.0) {
                    return candidate;
                }
            }
        }
        return null;
    }
}
