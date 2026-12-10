package com.example.customenchants.client.keybind;

import com.example.customenchants.network.ServerboundEnchantAbilityPayload;
import com.example.customenchants.network.ServerboundEnchantAbilityPayload.Ability;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

public final class ModKeyBindings {
    private static final String CATEGORY = "key.categories.nexus_enchanting";

    private static final List<Binding> ABILITIES = List.of(
            new Binding(Ability.SHADOW_STEP, InputConstants.KEY_V),
            new Binding(Ability.NULLSTEP, InputConstants.KEY_B),
            new Binding(Ability.PHASE, InputConstants.KEY_G),
            new Binding(Ability.ENDSTEP, InputConstants.KEY_H),
            new Binding(Ability.INFERNAL_RECALL, InputConstants.KEY_J),
            new Binding(Ability.REALITY_ANCHOR, InputConstants.KEY_N)
    );

    private ModKeyBindings() {}

    public static void register(RegisterKeyMappingsEvent event) {
        ABILITIES.forEach(binding -> event.register(binding.key()));
    }

    public static void tick(Minecraft minecraft) {
        boolean canSend = minecraft.player != null && minecraft.getConnection() != null
                && minecraft.screen == null && !minecraft.player.isSpectator() && minecraft.player.isAlive();
        for (Binding binding : ABILITIES) {
            boolean clicked = false;
            while (binding.key().consumeClick()) clicked = true;
            if (canSend && clicked) PacketDistributor.sendToServer(new ServerboundEnchantAbilityPayload(binding.ability()));
        }
    }

    public static KeyMapping forEnchantment(String id) {
        for (Binding binding : ABILITIES) {
            if (binding.ability().enchantmentId().equals(id)) return binding.key();
        }
        return null;
    }

    private record Binding(Ability ability, KeyMapping key) {
        private Binding(Ability ability, int defaultKey) {
            this(ability, new KeyMapping("key.nexus_enchanting." + ability.enchantmentId(),
                    KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, defaultKey, CATEGORY));
        }
    }
}
