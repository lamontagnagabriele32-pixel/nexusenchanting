package com.example.customenchants.client;

import com.example.customenchants.CustomEnchantsMod;
import com.example.customenchants.client.keybind.ModKeyBindings;
import com.example.customenchants.enchantment.EnchantDescriptions;
import com.example.customenchants.enchantment.EnchantUsageIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.util.List;

/**
 * Client-side only tooltip additions for this mod's enchantments, checked via ENCHANTMENTS for
 * normal gear and STORED_ENCHANTMENTS for enchanted books:
 *  - appendUsageIcons: finds the exact tooltip line Minecraft already generated for each of our
 *    enchantments (matched by text against Enchantment.getFullname(holder, level), the same
 *    vanilla helper that produced it) and appends a small "usable on..." icon glyph right after
 *    the name on that same line - see EnchantUsageIcons for how the glyph itself is drawn.
 *  - while holding Shift, appends a short grey/italic description line under each enchantment
 *    found. Without Shift held, adds a one-line hint instead.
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

        appendUsageIcons(event.getToolTip(), enchantments);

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
                var binding = ModKeyBindings.forEnchantment(key.location().getPath());
                if (binding != null) {
                    event.getToolTip().add(Component.translatable("tooltip.nexus_enchanting.activation_key",
                            binding.getTranslatedKeyMessage()).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
                }
            }
        }

        if (!shiftDown) {
            boolean hasOurs = enchantments.keySet().stream()
                    .map(Holder::unwrapKey)
                    .anyMatch(opt -> opt.isPresent() && opt.get().location().getNamespace().equals(CustomEnchantsMod.MODID));
            if (hasOurs) {
                event.getToolTip().add(Component.literal("Hold SHIFT for enchantment info").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
            }
        }
    }

    /** For each of our enchantments on the stack, finds the tooltip line Minecraft already wrote
     *  for it (matched by plain text against the same vanilla helper that generated it) and
     *  appends "  <icon>" to that exact line, so the icon sits right next to that enchantment's
     *  own name - not a separate badge, and not mixed up with any other enchantment on the item. */
    private static void appendUsageIcons(List<Component> tooltip, ItemEnchantments enchantments) {
        for (Holder<Enchantment> holder : enchantments.keySet()) {
            var keyOpt = holder.unwrapKey();
            if (keyOpt.isEmpty()) continue;
            var key = keyOpt.get();
            if (!key.location().getNamespace().equals(CustomEnchantsMod.MODID)) continue;

            String category = EnchantUsageIcons.get(key.location().getPath());
            if (category == null) continue;
            List<MutableComponent> icons = EnchantUsageIcons.iconComponents(category);
            if (icons.isEmpty()) continue;

            int level = enchantments.getLevel(holder);
            String expectedText = Enchantment.getFullname(holder, level).getString();

            for (int i = 0; i < tooltip.size(); i++) {
                if (tooltip.get(i).getString().equals(expectedText)) {
                    MutableComponent line = tooltip.get(i).copy();
                    for (MutableComponent icon : icons) {
                        line.append(" ").append(icon);
                    }
                    tooltip.set(i, line);
                    break;
                }
            }
        }
    }

    private EnchantmentTooltipHandler() {}
}
