package com.example.customenchants.mixin;

import com.example.customenchants.enchantment.ModEnchantments;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.fluids.FluidType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Entity.class)
abstract class EntityFluidMixin {
    @Redirect(method = "updateFluidHeightAndDoFluidPushing()V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;isPushedByFluid(Lnet/neoforged/neoforge/fluids/FluidType;)Z"))
    private boolean nexusEnchanting$waterPush(Entity entity, FluidType fluid) {
        if (entity instanceof Player player && fluid == NeoForgeMod.WATER_TYPE.value()
                && ModEnchantments.levelOn(player, ModEnchantments.UPSTREAM, player.getItemBySlot(EquipmentSlot.FEET)) > 0) {
            return false;
        }
        return entity.isPushedByFluid(fluid);
    }
}
