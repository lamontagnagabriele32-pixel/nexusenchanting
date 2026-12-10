package com.example.customenchants.network;

import com.example.customenchants.CustomEnchantsMod;
import com.example.customenchants.event.NetherEnchantmentHandler;
import com.example.customenchants.event.NexusThemeEnchantmentHandler;
import com.example.customenchants.event.ShadowStepHandler;
import com.example.customenchants.event.VoidEnchantmentHandler;
import com.example.customenchants.util.CooldownStore;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.function.Consumer;

/** The client requests an ability. The server validates equipment, cooldown and destination. */
public record ServerboundEnchantAbilityPayload(Ability ability) implements CustomPacketPayload {
    public static final Type<ServerboundEnchantAbilityPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CustomEnchantsMod.MODID, "activate_enchant_ability"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ServerboundEnchantAbilityPayload> CODEC = StreamCodec.of(
            (buffer, payload) -> buffer.writeEnum(payload.ability()),
            buffer -> new ServerboundEnchantAbilityPayload(buffer.readEnum(Ability.class))
    );

    @Override
    public Type<ServerboundEnchantAbilityPayload> type() {
        return TYPE;
    }

    public void handle(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator() || player.containerMenu != player.inventoryMenu) return;
        long now = player.level().getGameTime();
        if (CooldownStore.isOnCooldown(player, ability.requestCooldown, now)) return;
        CooldownStore.setCooldown(player, ability.requestCooldown, now, 4);
        ability.activate.accept(player);
    }

    public enum Ability {
        SHADOW_STEP("shadow_step", ShadowStepHandler::tryShadowStep),
        NULLSTEP("nullstep", VoidEnchantmentHandler::tryNullstep),
        PHASE("phase", VoidEnchantmentHandler::tryPhase),
        ENDSTEP("endstep", VoidEnchantmentHandler::tryEndstep),
        INFERNAL_RECALL("infernal_recall", NetherEnchantmentHandler::tryInfernalRecall),
        REALITY_ANCHOR("reality_anchor", NexusThemeEnchantmentHandler::tryRealityAnchor);

        private final String enchantmentId;
        private final String requestCooldown;
        private final Consumer<ServerPlayer> activate;

        Ability(String enchantmentId, Consumer<ServerPlayer> activate) {
            this.enchantmentId = enchantmentId;
            this.requestCooldown = "ability_request/" + enchantmentId;
            this.activate = activate;
        }

        public String enchantmentId() {
            return enchantmentId;
        }
    }
}
