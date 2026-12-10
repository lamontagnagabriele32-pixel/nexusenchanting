package com.example.customenchants.mixin;

import com.example.customenchants.enchantment.ModEnchantments;
import com.example.customenchants.event.VoidExtraEnchantmentHandler;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.projectile.AbstractArrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractArrow.class)
abstract class AbstractArrowMixin {
    @Shadow protected boolean inGround;

    @Inject(method = "tick", at = @At("TAIL"))
    private void nexusEnchanting$enderGaze(CallbackInfo callback) {
        AbstractArrow arrow = (AbstractArrow) (Object) this;
        if (!inGround && !arrow.level().isClientSide) {
            VoidExtraEnchantmentHandler.applyEnderGaze(arrow);
        }
    }

    @Inject(method = "getWaterInertia", at = @At("RETURN"), cancellable = true)
    private void nexusEnchanting$waterpierce(CallbackInfoReturnable<Float> callback) {
        float vanilla = callback.getReturnValueF();
        float inertia = nexusEnchanting$waterInertia((AbstractArrow) (Object) this, vanilla);
        if (inertia != vanilla) callback.setReturnValue(inertia);
    }

    @Unique
    private static float nexusEnchanting$waterInertia(AbstractArrow arrow, float vanilla) {
        var weapon = arrow.getWeaponItem();
        if (weapon == null || !weapon.isEnchanted()) return vanilla;
        var registry = arrow.registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        int level = weapon.getEnchantments().getLevel(registry.getHolderOrThrow(ModEnchantments.WATERPIERCE));
        return level > 0 ? Mth.lerp(Math.min(3, level) / 3.0F, vanilla, 1.0F) : vanilla;
    }
}
