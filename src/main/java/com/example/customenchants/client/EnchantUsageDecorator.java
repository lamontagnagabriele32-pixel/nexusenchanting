package com.example.customenchants.client;

import com.example.customenchants.CustomEnchantsMod;
import com.example.customenchants.enchantment.EnchantUsageIcons;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.neoforge.client.IItemDecorator;

/**
 * Draws a tiny "usable on..." icon badge over the top-left corner of any item slot whose stack
 * carries one of this mod's enchantments - works for an enchanted book (STORED_ENCHANTMENTS) and,
 * just as importantly, for the real sword/pickaxe/armor piece once the enchantment is actually
 * applied to it (ENCHANTMENTS), which is the part the earlier baked-texture approach could never
 * do. Registered for literally every item in the game from ClientSetup (there's no bulk/tag-based
 * registration on RegisterItemDecorationsEvent, only per-item), and simply no-ops (returns false)
 * for any stack that doesn't carry one of ours.
 *
 * Sizing/position: drawn at 8x8 pixels (scaled down from the 16x16 source icon) in the top-left
 * corner of the 16x16 slot. That corner is where vanilla draws nothing else (stack count and
 * durability bar both live at the bottom, enchantment glint aside), and 8x8 is small enough to
 * read as a badge rather than a second item sitting on top of the real one - the earlier attempt
 * at this same technique used the full 16x16 and looked oversized/blocky, which is what pushed the
 * detour into baked textures in the first place.
 */
public final class EnchantUsageDecorator implements IItemDecorator {

    public static final EnchantUsageDecorator INSTANCE = new EnchantUsageDecorator();

    private static final int ICON_SOURCE_SIZE = 16;
    private static final int ICON_DRAW_SIZE = 8;

    @Override
    public boolean render(GuiGraphics guiGraphics, Font font, ItemStack stack, int xOffset, int yOffset) {
        String iconPath = findIconFor(stack);
        if (iconPath == null) {
            return false;
        }

        ResourceLocation texture = ResourceLocation.fromNamespaceAndPath(
                CustomEnchantsMod.MODID, "textures/gui/icons/" + iconPath + ".png");

        float scale = (float) ICON_DRAW_SIZE / (float) ICON_SOURCE_SIZE;

        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(xOffset, yOffset, 300.0f);
        guiGraphics.pose().scale(scale, scale, 1.0f);
        RenderSystem.enableBlend();
        guiGraphics.blit(texture, 0, 0, 0, 0, ICON_SOURCE_SIZE, ICON_SOURCE_SIZE,
                ICON_SOURCE_SIZE, ICON_SOURCE_SIZE);
        guiGraphics.pose().popPose();

        return true;
    }

    /** Checks both the "stored in a book" and "actually applied to the item" enchantment maps, in
     *  that order, and returns the icon for the first enchantment of ours found in either - null
     *  if the stack carries none of this mod's enchantments. */
    private String findIconFor(ItemStack stack) {
        String fromStored = iconFromMap(stack.get(DataComponents.STORED_ENCHANTMENTS));
        if (fromStored != null) {
            return fromStored;
        }
        return iconFromMap(stack.get(DataComponents.ENCHANTMENTS));
    }

    private String iconFromMap(ItemEnchantments enchantments) {
        if (enchantments == null || enchantments.isEmpty()) {
            return null;
        }
        for (Holder<Enchantment> holder : enchantments.keySet()) {
            var keyOpt = holder.unwrapKey();
            if (keyOpt.isEmpty()) continue;
            if (!CustomEnchantsMod.MODID.equals(keyOpt.get().location().getNamespace())) continue;
            String icon = EnchantUsageIcons.get(keyOpt.get().location().getPath());
            if (icon != null) {
                return icon;
            }
        }
        return null;
    }

    private EnchantUsageDecorator() {}
}
