package com.example.customenchants.network;

import com.example.customenchants.CustomEnchantsMod;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class ModPayloads {

    private ModPayloads() {}

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(CustomEnchantsMod.MODID).versioned("2");

        registrar.playToServer(ServerboundEnchantAbilityPayload.TYPE, ServerboundEnchantAbilityPayload.CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer serverPlayer) {
                        payload.handle(serverPlayer);
                    }
                }));
    }
}
