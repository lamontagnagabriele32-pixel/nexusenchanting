package com.example.customenchants.item;

import com.example.customenchants.CustomEnchantsMod;
import com.example.customenchants.block.ModBlocks;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {

    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CustomEnchantsMod.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN_TAB = TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.nexus_enchanting"))
                    .icon(() -> new ItemStack(ModItems.OCEAN_CRYSTAL.get()))
                    .displayItems((params, output) -> {
                        output.accept(ModItems.OCEAN_CRYSTAL.get());
                        output.accept(ModBlocks.OCEAN_ENCHANTING_TABLE.get());
                        output.accept(ModBlocks.NETHER_ENCHANTING_TABLE.get());
                        output.accept(ModBlocks.VOID_ENCHANTING_TABLE.get());
                        output.accept(ModBlocks.SKULK_ENCHANTING_TABLE.get());
                        output.accept(ModBlocks.NEXUS_ENCHANTING_TABLE.get());
                    })
                    .build());

    private ModCreativeTabs() {}
}
