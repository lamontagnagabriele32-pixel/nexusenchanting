package com.example.customenchants.network;

import com.example.customenchants.CustomEnchantsMod;
import com.example.customenchants.event.ShadowStepHandler;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * The only custom packet left in the mod is the Shadow Step keybind request: enchanting-table
 * selection now reuses vanilla's own generic "container button click" packet (see
 * RestrictedEnchantingMenu#clickMenuButton), so it needs no payload of its own.
 */
public final class ModPayloads {

    private ModPayloads() {}

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(CustomEnchantsMod.MODID).versioned("1");

        registrar.playToServer(ServerboundShadowStepPayload.TYPE, ServerboundShadowStepPayload.CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
                        ShadowStepHandler.tryShadowStep(serverPlayer);
                    }
                }));
    }
}
