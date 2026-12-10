package com.example.customenchants.mixin;

import com.example.customenchants.enchantment.ModEnchantments;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(LivingEntity.class)
abstract class LevitationMixin {
    @ModifyConstant(method = "travel", constant = @Constant(doubleValue = 0.05D))
    private double nexusEnchanting$reduceLevitationSpeed(double vanilla) {
        return nexusEnchanting$levitationSpeed((LivingEntity) (Object) this, vanilla);
    }

    @Unique
    private static double nexusEnchanting$levitationSpeed(LivingEntity entity, double vanilla) {
        if (entity instanceof Player player) {
            int level = ModEnchantments.levelOnEquipment(player, ModEnchantments.GRAVITY_STABILITY);
            return vanilla * (1.0 - 0.15 * Math.min(level, 3));
        }
        return vanilla;
    }
}
