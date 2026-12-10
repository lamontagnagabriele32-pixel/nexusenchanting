package com.example.customenchants;

import com.example.customenchants.block.entity.ModBlockEntities;
import com.example.customenchants.config.Config;
import com.example.customenchants.event.EnchantmentEventHandler;
import com.example.customenchants.item.ModItems;
import com.example.customenchants.block.ModBlocks;
import com.example.customenchants.menu.ModMenus;
import com.example.customenchants.network.ModPayloads;
import com.example.customenchants.particle.ModParticles;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;

@Mod(CustomEnchantsMod.MODID)
public class CustomEnchantsMod {

    public static final String MODID = "nexus_enchanting";

    public CustomEnchantsMod(IEventBus modEventBus, ModContainer modContainer) {
        ModItems.ITEMS.register(modEventBus);
        ModBlocks.BLOCKS.register(modEventBus);
        ModBlocks.BLOCK_ITEMS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        com.example.customenchants.item.ModCreativeTabs.TABS.register(modEventBus);
        ModMenus.MENUS.register(modEventBus);
        ModParticles.PARTICLE_TYPES.register(modEventBus);

        modEventBus.addListener(ModPayloads::register);

        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);

        // Register the gameplay event handler on the game (Forge) bus.
        NeoForge.EVENT_BUS.register(new EnchantmentEventHandler());
        NeoForge.EVENT_BUS.register(new com.example.customenchants.event.OceanEnchantmentHandler());
        NeoForge.EVENT_BUS.register(new com.example.customenchants.event.OceanExtraEnchantmentHandler());
        NeoForge.EVENT_BUS.register(new com.example.customenchants.event.NetherEnchantmentHandler());
        NeoForge.EVENT_BUS.register(new com.example.customenchants.event.NetherExtraEnchantmentHandler());
        NeoForge.EVENT_BUS.register(new com.example.customenchants.event.VoidEnchantmentHandler());
        NeoForge.EVENT_BUS.register(new com.example.customenchants.event.VoidExtraEnchantmentHandler());
        NeoForge.EVENT_BUS.register(new com.example.customenchants.event.SkulkEnchantmentHandler());
        NeoForge.EVENT_BUS.register(new com.example.customenchants.event.SkulkExtraEnchantmentHandler());
        NeoForge.EVENT_BUS.register(new com.example.customenchants.event.NexusThemeEnchantmentHandler());

        if (net.neoforged.fml.loading.FMLEnvironment.dist == Dist.CLIENT) {
            com.example.customenchants.client.ClientSetup.init(modEventBus);
        }
    }
}
