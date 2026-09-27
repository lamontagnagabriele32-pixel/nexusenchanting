package com.example.customenchants.network;

import com.example.customenchants.CustomEnchantsMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Sent client -> server the instant the Shadow Step keybind is pressed. Carries no data:
 * the server independently re-checks enchantment level, cooldown and destination safety -
 * the client only ever *requests* the teleport. */
public record ServerboundShadowStepPayload() implements CustomPacketPayload {

    public static final Type<ServerboundShadowStepPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CustomEnchantsMod.MODID, "shadow_step"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ServerboundShadowStepPayload> CODEC =
            StreamCodec.unit(new ServerboundShadowStepPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
