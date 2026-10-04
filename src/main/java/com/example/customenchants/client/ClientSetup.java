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

/**
 * NOTE: the "usable on..." icon is no longer wired up here. It used to be a runtime IItemDecorator
 * overlay registered in this class (drawn on top of the item slot), but it's now a small glyph
 * appended directly to the relevant enchantment's own tooltip line instead - see
 * EnchantmentTooltipHandler + EnchantUsageIcons + assets/nexus_enchanting/font/icons.json. That
 * approach needs no client-setup registration at all, it just runs as part of the existing
 * tooltip event handling.
 */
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
