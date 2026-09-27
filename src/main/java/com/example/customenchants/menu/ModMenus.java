package com.example.customenchants.menu;

import com.example.customenchants.CustomEnchantsMod;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.minecraft.core.registries.Registries;

public final class ModMenus {

    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, CustomEnchantsMod.MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<RestrictedEnchantingMenu>> CUSTOM_ENCHANTING_MENU =
            MENUS.register("beyond_enchanting", () -> IMenuTypeExtension.create(
                    (containerId, inventory, buf) -> new RestrictedEnchantingMenu(containerId, inventory, buf.readVarInt())));

    private ModMenus() {}
}
