package dev.purifiedundead.client;

import dev.purifiedundead.blightedarmaments.UltimateMenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class UltimateScreen extends LilyMemoryScreen<UltimateMenu> {
    public UltimateScreen(UltimateMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
    }

    @Override
    protected void init() {
        super.init();
        for (int i = 0; i < 8; i++) {
            final int slot = i;
            int[] xy = UltimateMenu.POS[i];
            int x = xy[0] + (xy[0] < 92 ? -14 : 18);
            addRenderableWidget(
                    Button.builder(
                                    Component.literal(String.valueOf(i + 1)),
                                    b ->
                                            minecraft.gameMode.handleInventoryButtonClick(
                                                    menu.containerId, slot))
                            .bounds(leftPos + x, topPos + xy[1] + 2, 12, 13)
                            .build());
        }
    }

    @Override
    protected void renderBg(GuiGraphics g, float dt, int mx, int my) {
        super.renderBg(g, dt, mx, my);
        int[] pos = UltimateMenu.POS[menu.selection()];
        int x = leftPos + pos[0] - 2, y = topPos + pos[1] - 2;
        g.renderOutline(x, y, 20, 20, 0xffab233d);
    }
}
