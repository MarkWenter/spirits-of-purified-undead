package dev.purifiedundead.blightedarmaments;

import dev.purifiedundead.slate.LilyMemoryMenu;

import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.DataSlot;

public final class UltimateMenu extends LilyMemoryMenu {
    private final DataSlot selected = DataSlot.standalone();

    public UltimateMenu(int id, Inventory inv) {
        super(
                id,
                inv,
                UltimateContent.MENU.get(),
                UltimateContent.BOOK.get(),
                s -> {
                    var art = UltimateContent.art(s);
                    return art == null ? null : art.id;
                },
                true);
        selected.set(WitchBook.selected(book));
        addDataSlot(selected);
    }

    public int selection() {
        return selected.get();
    }

    @Override
    public boolean clickMenuButton(Player p, int slot) {
        if (UltimateContent.IRON || slot < 0 || slot >= 8 || !stillValid(p)) return false;
        WitchBook.select(book, slot);
        selected.set(slot);
        p.getInventory().setChanged();
        return true;
    }
}
