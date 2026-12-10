package com.example.customenchants.client;

import com.example.customenchants.block.entity.ModBlockEntities;
import com.example.customenchants.client.keybind.ModKeyBindings;
import com.example.customenchants.client.renderer.NetherTableRenderer;
import com.example.customenchants.client.renderer.NexusTableRenderer;
import com.example.customenchants.client.renderer.OceanTableRenderer;
import com.example.customenchants.client.renderer.SculkTableRenderer;
import com.example.customenchants.client.renderer.VoidTableRenderer;
import com.example.customenchants.menu.ModMenus;
import com.example.customenchants.particle.ModParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.EnchantmentScreen;
import net.minecraft.client.particle.DragonBreathParticle;
import net.minecraft.client.particle.EndRodParticle;
import net.minecraft.client.particle.GlowParticle;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.common.NeoForge;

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
        modEventBus.addListener(ClientSetup::registerParticles);
        modEventBus.addListener(ClientSetup::registerKeyMappings);
        modEventBus.addListener(ClientSetup::registerScreens);
        modEventBus.addListener(ClientSetup::registerBlockEntityRenderers);
        modEventBus.addListener(ClientSetup::registerAdditionalModels);
        NeoForge.EVENT_BUS.addListener(ClientSetup::onClientTick);
    }

    private static void registerParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.LIGHTNING_SPARK.get(), GlowParticle.ElectricSparkProvider::new);
        event.registerSpriteSet(ModParticles.LIFE_DRAIN.get(), GlowParticle.GlowSquidProvider::new);
        event.registerSpriteSet(ModParticles.SHADOW_SMOKE.get(), DragonBreathParticle.Provider::new);
        event.registerSpriteSet(ModParticles.TEMPORAL_RIFT.get(), DragonBreathParticle.Provider::new);
        event.registerSpriteSet(ModParticles.VOID_MOTE.get(), EndRodParticle.Provider::new);
    }

    private static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        ModKeyBindings.register(event);
    }

    private static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.RESTRICTED_ENCHANTING_MENU.get(), EnchantmentScreen::new);
    }

    private static void registerAdditionalModels(ModelEvent.RegisterAdditional event) {
        event.register(ModelResourceLocation.standalone(VoidTableRenderer.EYE_OF_ENDER_MODEL));
    }

    @SuppressWarnings("unchecked")
    private static void registerBlockEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.OCEAN_TABLE.get(), OceanTableRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.NETHER_TABLE.get(), NetherTableRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.VOID_TABLE.get(), VoidTableRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.SCULK_TABLE.get(), SculkTableRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.NEXUS_TABLE.get(), NexusTableRenderer::new);
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        ModKeyBindings.tick(Minecraft.getInstance());
    }
}
