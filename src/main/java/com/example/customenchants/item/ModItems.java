package com.example.customenchants.item;

import com.example.customenchants.CustomEnchantsMod;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CustomEnchantsMod.MODID);

    /** The crafting material for the Ocean Enchanting Table. */
    public static final DeferredHolder<Item, Item> OCEAN_CRYSTAL = ITEMS.registerSimpleItem(
            "ocean_crystal", new Item.Properties().rarity(Rarity.UNCOMMON));

    private ModItems() {}
}
