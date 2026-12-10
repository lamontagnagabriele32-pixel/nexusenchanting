package com.example.customenchants.menu;

import com.example.customenchants.CustomEnchantsMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, CustomEnchantsMod.MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<EnchantmentMenu>> RESTRICTED_ENCHANTING_MENU =
            MENUS.register("restricted_enchanting", () -> new MenuType<>(EnchantmentMenu::new, FeatureFlags.DEFAULT_FLAGS));

    private ModMenus() {}
}
