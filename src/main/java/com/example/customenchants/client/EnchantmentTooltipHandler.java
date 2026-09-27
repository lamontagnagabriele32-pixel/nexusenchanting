package com.example.customenchants.client;

import com.example.customenchants.CustomEnchantsMod;
import com.example.customenchants.enchantment.EnchantDescriptions;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * Client-side only: while holding Shift, appends a short grey/italic description line under each
 * of THIS mod's enchantments found on the hovered item (checked via ENCHANTMENTS for normal gear
 * and STORED_ENCHANTMENTS for enchanted books). Without Shift held, adds a one-line hint instead,
 * matching the common "hold shift for more info" pattern from other mods.
 */
@EventBusSubscriber(modid = CustomEnchantsMod.MODID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public final class EnchantmentTooltipHandler {

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        ItemEnchantments enchantments = event.getItemStack().get(DataComponents.ENCHANTMENTS);
        if (enchantments == null || enchantments.isEmpty()) {
            enchantments = event.getItemStack().get(DataComponents.STORED_ENCHANTMENTS);
        }
        if (enchantments == null || enchantments.isEmpty()) return;

        boolean shiftDown = net.minecraft.client.gui.screens.Screen.hasShiftDown();

        for (Holder<Enchantment> holder : enchantments.keySet()) {
            var keyOpt = holder.unwrapKey();
            if (keyOpt.isEmpty()) continue;
            var key = keyOpt.get();
            if (!key.location().getNamespace().equals(CustomEnchantsMod.MODID)) continue;

            String description = EnchantDescriptions.get(key.location().getPath());
            if (description == null) continue;

            if (shiftDown) {
                event.getToolTip().add(Component.literal("  " + description).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            }
        }

        if (!shiftDown) {
            boolean hasOurs = enchantments.keySet().stream()
                    .map(Holder::unwrapKey)
                    .anyMatch(opt -> opt.isPresent() && opt.get().location().getNamespace().equals(CustomEnchantsMod.MODID));
            if (hasOurs) {
                event.getToolTip().add(
                        Component.literal("Hold ")
                                .withStyle(ChatFormatting.DARK_GRAY)
                                .append(
                                        Component.literal("[Shift]")
                                                .withStyle(ChatFormatting.GRAY, ChatFormatting.BOLD)
                                )
                                .append(
                                        Component.literal(" for enchantment info")
                                                .withStyle(ChatFormatting.DARK_GRAY)
                                )
                );

            }
        }
    }

    private EnchantmentTooltipHandler() {}
}
