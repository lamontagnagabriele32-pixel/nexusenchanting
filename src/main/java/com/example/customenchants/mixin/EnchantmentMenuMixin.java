package com.example.customenchants.mixin;

import com.example.customenchants.menu.CustomEnchantmentMenu;
import net.minecraft.core.RegistryAccess;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(EnchantmentMenu.class)
abstract class EnchantmentMenuMixin {
    @Shadow @Final private RandomSource random;

    @Shadow public abstract int getEnchantmentSeed();

    @Redirect(method = "slotsChanged", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;isEnchantable()Z"))
    private boolean nexusEnchanting$canShowOffers(ItemStack stack) {
        if ((Object) this instanceof CustomEnchantmentMenu) {
            return !stack.is(Items.ENCHANTED_BOOK);
        }
        return stack.isEnchantable();
    }

    @Redirect(method = "lambda$slotsChanged$0", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getEnchantmentCost(Lnet/minecraft/util/RandomSource;IILnet/minecraft/world/item/ItemStack;)I"))
    private int nexusEnchanting$offerCost(RandomSource random, int row, int power, ItemStack stack) {
        ItemStack input = (Object) this instanceof CustomEnchantmentMenu themed ? themed.enchantabilityInput(stack) : stack;
        return EnchantmentHelper.getEnchantmentCost(random, row, power, input);
    }

    @Inject(method = "getEnchantmentList", at = @At("HEAD"), cancellable = true)
    private void nexusEnchanting$selectPool(RegistryAccess registries, ItemStack stack, int row, int cost,
                                           CallbackInfoReturnable<List<EnchantmentInstance>> callback) {
        if ((Object) this instanceof CustomEnchantmentMenu themed) {
            random.setSeed((long) (getEnchantmentSeed() + row));
            callback.setReturnValue(themed.selectThemedEnchantments(registries, stack, cost, random));
        }
    }
}
