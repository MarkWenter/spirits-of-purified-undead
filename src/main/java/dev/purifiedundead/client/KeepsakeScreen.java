package dev.purifiedundead.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import dev.purifiedundead.keepsake.KeepsakeMenu;
import dev.purifiedundead.keepsake.KeepsakeSlots;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

import static dev.purifiedundead.keepsake.KeepsakeSlots.SIZE;

/** The white feather and filigree are the same sprites used in Lily's particle atlas. */
public final class KeepsakeScreen extends AbstractContainerScreen<KeepsakeMenu> {
    private static final ResourceLocation LIGHT = texture("entity/lily/featherlight");
    private static final ResourceLocation RELIC = texture("item/lost_keepsake");
    private static final ResourceLocation[] ICONS = new ResourceLocation[SIZE];
    private static final int[] ICON_WIDTHS = {
        32, 32, 32, 32, 16, 16, 32, 16, 16, 32, 16, 16, 16, 32, 32, 16
    };

    static {
        for (int i = 0; i < SIZE; i++) {
            String name = KeepsakeSlots.id(i);
            ICONS[i] = texture("item/" + name);
        }
    }

    private static ResourceLocation texture(String path) {
        return ResourceLocation.fromNamespaceAndPath("purified_undead", "textures/" + path + ".png");
    }

    public KeepsakeScreen(KeepsakeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 224;
        imageHeight = 237;
    }

    private static void light(GuiGraphics g, int column, int row, int x, int y, int size) {
        g.blit(LIGHT, x - size / 2, y - size / 2, size, size, column * 64f, row * 64f, 64, 64, 256, 256);
    }

    private static void feather(GuiGraphics g, int x, int y, float angle, int size) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().mulPose(Axis.ZP.rotationDegrees(angle));
        light(g, 0, 0, 0, 0, size);
        g.pose().popPose();
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        int x = leftPos, y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, 0xff101323);
        g.fill(x + 1, y + 1, x + 223, y + 236, 0xffbfa979);
        g.fillGradient(x + 2, y + 2, x + 222, y + 235, 0xff10182a, 0xff2c4654);
        g.fill(x + 7, y + 144, x + 217, y + 145, 0xffac986e);
        g.fill(x + 7, y + 146, x + 217, y + 147, 0xff557381);
        for (int i = SIZE; i < menu.slots.size(); i++) {
            var slot = menu.getSlot(i);
            int u = x + slot.x, v = y + slot.y;
            g.fill(u - 1, v - 1, u + 17, v + 17, 0xff6b8792);
            g.fill(u, v, u + 16, v + 16, 0xff1a293b);
        }
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        try {
            // A sparse row of pinions follows the outside of the curl. The relic
            // remains visible in its negative space, away from clickable cells.
            feather(g, x + 65, y + 74, -5, 30);
            feather(g, x + 95, y + 81, 52, 32);
            feather(g, x + 101, y + 119, 142, 29);
            feather(g, x + 42, y + 126, 235, 34);
            feather(g, x + 17, y + 96, 279, 35);
            feather(g, x + 23, y + 59, 316, 36);
            feather(g, x + 52, y + 29, -4, 34);
            feather(g, x + 152, y + 32, 55, 40);
            feather(g, x + 184, y + 57, 75, 41);
            feather(g, x + 204, y + 91, 96, 44);
            feather(g, x + 207, y + 124, 111, 35);
            light(g, 0, 2, x + 138, y + 93, 64);
            light(g, 1, 1, x + 138, y + 93, 56);
            g.blit(RELIC, x + 122, y + 77, 0f, 0f, 32, 32, 32, 32);
            light(g, 2, 0, x + 138, y + 69, 14);
            light(g, 3, 0, x + 138, y + 117, 14);
            light(g, 2, 1, x + 112, y + 145, 17);
            for (int side : new int[] {15, 209}) {
                light(g, 2, 0, x + side, y + 145, 16);
                light(g, 2, 2, x + side, y + 190, 11);
                light(g, 3, 2, x + side, y + 170, 28);
                light(g, 3, 2, x + side, y + 211, 28);
            }
            for (int i = 0; i < SIZE; i++) {
                var slot = menu.getSlot(i);
                int u = x + slot.x, v = y + slot.y;
                int rim = slot.hasItem() ? 0xffffdf96 : 0xffbed6dc;
                g.fill(u - 2, v, u + 18, v + 16, rim);
                g.fill(u, v - 2, u + 16, v + 18, rim);
                g.fill(u - 1, v - 1, u + 17, v + 17, 0xff344654);
                g.fill(u, v, u + 16, v + 16, slot.hasItem() ? 0xff405567 : 0xff9bacbd);
            }
            // Tint the original alpha masks. No dummy stacks or client-only slot contents.
            RenderSystem.enableBlend();
            RenderSystem.setShaderColor(0f, 0f, 0f, 0.56f);
            for (int i = 0; i < SIZE; i++) {
                var slot = menu.getSlot(i);
                if (slot.hasItem()) continue;
                int width = ICON_WIDTHS[i];
                g.blit(ICONS[i], x + slot.x + 1, y + slot.y + 1, 14, 14, 0f, 0f, width, width, width, width);
            }
        } finally {
            RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
            RenderSystem.disableBlend();
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        int filled = 0;
        for (int i = 0; i < SIZE; i++) if (menu.getSlot(i).hasItem()) filled++;
        String count = filled + " / " + SIZE;
        g.drawCenteredString(font, title, imageWidth / 2, 7, 0xfff5e9d5);
        g.drawString(font, count, imageWidth - 9 - font.width(count), 7, 0xffedcf89);
    }

    @Override
    protected void renderTooltip(GuiGraphics g, int mx, int my) {
        if (hoveredSlot != null && hoveredSlot.index < SIZE) {
            int index = hoveredSlot.index;
            Component name = hoveredSlot.hasItem() ? hoveredSlot.getItem().getHoverName()
                    : KeepsakeSlots.required(index).getDescription();
            Component hint = Component.translatable("keepsake.purified_undead." + KeepsakeSlots.id(index))
                    .withStyle(ChatFormatting.AQUA);
            g.renderComponentTooltip(font, List.of(name, hint), mx, my);
        } else super.renderTooltip(g, mx, my);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        renderBackground(g);
        super.render(g, mx, my, partial);
        renderTooltip(g, mx, my);
    }
}
