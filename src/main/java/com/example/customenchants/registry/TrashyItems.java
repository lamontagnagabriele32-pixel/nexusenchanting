package com.example.customenchants.registry;

import net.minecraft.world.item.Item;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

public class TrashyItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("nexus_enchanting");

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}