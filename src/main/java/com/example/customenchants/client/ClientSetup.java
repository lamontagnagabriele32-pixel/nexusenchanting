package com.example.customenchants.client;

import com.example.customenchants.client.keybind.ModKeyBindings;
import com.example.customenchants.client.screen.RestrictedEnchantingScreen;
import com.example.customenchants.menu.ModMenus;
import com.example.customenchants.network.ServerboundShadowStepPayload;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

public final class ClientSetup {

    private ClientSetup() {}

    public static void init(IEventBus modEventBus) {
        modEventBus.addListener(ClientSetup::onClientSetup);
        modEventBus.addListener(ClientSetup::registerKeyMappings);
        modEventBus.addListener(ClientSetup::registerScreens);
        NeoForge.EVENT_BUS.addListener(ClientSetup::onClientTick);
    }

    private static void onClientSetup(FMLClientSetupEvent event) {
        // reserved for renderer/particle-provider registration hooks
    }

    private static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(ModKeyBindings.SHADOW_STEP);
    }

    private static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.CUSTOM_ENCHANTING_MENU.get(), RestrictedEnchantingScreen::new);
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        while (ModKeyBindings.SHADOW_STEP.consumeClick()) {
            PacketDistributor.sendToServer(new ServerboundShadowStepPayload());
        }
    }
}
