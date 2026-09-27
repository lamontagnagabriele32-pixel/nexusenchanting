package com.example.customenchants.client.screen;

import com.example.customenchants.CustomEnchantsMod;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.enchantment.Enchantment;

import java.util.List;

import com.example.customenchants.menu.RestrictedEnchantingMenu;

/**
 * Background is the real Minecraft-style enchanting table GUI texture (provided asset, a 256x256
 * sheet with the visible 176x166 area in its top-left corner - measured directly from the actual
 * pixels, not guessed: item slot at (14,46), lapis slot at (34,46), the 3 enchantment-option bars
 * at x=79-166 with y-bands (15-31),(34-50),(53-69)).
 */
/**
 * All 5 tables share the same GUI background - the original texture provided (256x256 sheet,
 * visible area top-left 176x166). Only which enchantments show up (via getPool()) differs by
 * table, not the visuals.
 */
public class RestrictedEnchantingScreen extends AbstractContainerScreen<RestrictedEnchantingMenu> {

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(CustomEnchantsMod.MODID, "textures/gui/ocean_enchanting_table.png");

    // Measured directly from the provided texture (176x166 visible area of a 256x256 sheet).
    private static final int BAR_X = 80;
    private static final int BAR_X2 = 166;
    private static final int BAR_WIDTH = BAR_X2 - BAR_X;
    private static final int[] BAR_Y = {15, 34, 53};
    private static final int BAR_HEIGHT = 17;

    private static final float NAME_SCALE = 0.62f;
    private static final float DETAIL_SCALE = 0.55f;

    public RestrictedEnchantingScreen(RestrictedEnchantingMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        // The source PNG is a 256x256 sheet; passing its real dimensions (last two args) is what
        // keeps the visible 176x166 corner from being stretched/misread.
        guiGraphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight, 256, 256);

        List<ResourceKey<Enchantment>> pool = this.menu.getPool();
        for (int i = 0; i < 3; i++) {
            int rolled = this.menu.rolledIndex[i];
            int cost = this.menu.costs[i];
            boolean affordable = rolled >= 0 && cost > 0;
            int color = affordable ? 0x2B0B45 : 0x707070;

            int barTop = this.topPos + BAR_Y[i];
            int barLeft = this.leftPos + BAR_X + 2;

            if (rolled < 0 || cost <= 0) {
                guiGraphics.drawString(this.font, "-", barLeft, barTop + 4, color, false);
                continue;
            }

            ResourceKey<Enchantment> key = pool.get(rolled);
            Component name = Component.translatable("enchantment." + key.location().getNamespace() + "." + key.location().getPath());
            Component detail = Component.literal("Lv" + this.menu.rolledLevel[i] + "  \u00b7  " + cost + " XP");

            drawScaled(guiGraphics, name, barLeft, barTop + 1, NAME_SCALE, color);
            drawScaled(guiGraphics, detail, barLeft, barTop + 1 + (int) (9 * NAME_SCALE) + 1, DETAIL_SCALE, color);
        }
    }

    private void drawScaled(GuiGraphics guiGraphics, Component text, int x, int y, float scale, int color) {
        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(x, y, 0);
        guiGraphics.pose().scale(scale, scale, 1.0F);
        guiGraphics.drawString(this.font, text, 0, 0, color, false);
        guiGraphics.pose().popPose();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (int i = 0; i < 3; i++) {
            int x = this.leftPos + BAR_X;
            int y = this.topPos + BAR_Y[i];
            if (mouseX >= x && mouseX <= x + BAR_WIDTH && mouseY >= y && mouseY <= y + BAR_HEIGHT) {
                if (this.menu.rolledIndex[i] >= 0) {
                    this.minecraft.gameMode.handleInventoryButtonClick((this.menu).containerId, i);
                }
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics, mouseX, mouseY, partialTick);
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        this.renderTooltip(guiGraphics, mouseX, mouseY);
    }
}
