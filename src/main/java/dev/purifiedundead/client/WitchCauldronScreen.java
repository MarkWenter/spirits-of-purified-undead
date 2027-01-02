package dev.purifiedundead.client;

import dev.purifiedundead.PurifiedUndead;
import dev.purifiedundead.respiteupdate.kitchen.WitchCauldronMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public final class WitchCauldronScreen extends AbstractContainerScreen<WitchCauldronMenu> {
    private static final ResourceLocation PANEL = ResourceLocation.fromNamespaceAndPath(
            PurifiedUndead.MOD_ID, "textures/gui/witch_cauldron.png");

    public WitchCauldronScreen(WitchCauldronMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        inventoryLabelY = 73;
    }

    @Override
    protected void init() {
        super.init();
        titleLabelX = (imageWidth - font.width(title)) / 2;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        g.blit(PANEL, x, y, 0, 0, imageWidth, imageHeight, 176, 192);
        if (menu.isHeated()) {
            g.blit(PANEL, x + 9, y + 30, 0, 166, 16, 16, 176, 192);
        }
        int width = menu.progressPixels(52);
        if (width > 0) {
            g.blit(PANEL, x + 30, y + 56, 18, 166, width, 5, 176, 192);
        }
        if (!menu.getSlot(7).hasItem()) {
            g.blit(PANEL, x + 119, y + 53, 72, 166, 16, 16, 176, 192);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, titleLabelX, titleLabelY, 0xFFF3E6, false);
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0xD5D7E1, false);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        super.render(g, mouseX, mouseY, partial);
        renderTooltip(g, mouseX, mouseY);
        String hint = null;
        if (isHovering(7, 28, 19, 21, mouseX, mouseY)
                || isHovering(28, 54, 56, 9, mouseX, mouseY)) {
            hint = menu.isHeated() ? "rate" : "cold";
        } else if (isHovering(119, 53, 16, 16, mouseX, mouseY) && !menu.getSlot(7).hasItem()) {
            hint = "container";
        } else if (isHovering(89, 26, 16, 16, mouseX, mouseY) && !menu.getSlot(6).hasItem()) {
            hint = "ready";
        }
        if (hint != null) {
            g.renderTooltip(font, Component.translatable("gui.purified_undead.cauldron_" + hint), mouseX, mouseY);
        }
    }
}
