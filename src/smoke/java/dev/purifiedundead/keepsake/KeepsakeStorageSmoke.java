package dev.purifiedundead.keepsake;

import com.mojang.authlib.GameProfile;
import dev.purifiedundead.api.PurifiedUndeadScripts;
import dev.purifiedundead.content.ModItems;
import java.util.UUID;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.FakePlayer;

/** Single-slot script reads, menu decoding, rejected data and ordinary shift-clicks. */
public final class KeepsakeStorageSmoke {
    public static void run(ServerLevel level) {
        var player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "KeepsakeProbe"));
        var inventory = player.getInventory();
        var relic = new ItemStack(ModItems.LOST_KEEPSAKE.get());
        inventory.setItem(inventory.selected, relic);
        var contents = NonNullList.withSize(KeepsakeSlots.SIZE, ItemStack.EMPTY);
        for (int slot = 0; slot < contents.size(); ++slot) {
            var spirit = PurifiedUndeadScripts.keepsakeRequirement(slot);
            rename(spirit, "saved-" + slot);
            contents.set(slot, spirit);
        }
        KeepsakeSlots.write(relic, contents);
        check(KeepsakeSlots.mask(relic) == 65535, "full mask");
        var saved = relic.copy();
        var loaded = KeepsakeSlots.read(relic);
        for (int slot = 0; slot < contents.size(); ++slot) {
            var spirit = PurifiedUndeadScripts.keepsakeSpirit(relic, slot);
            check(ItemStack.matches(spirit, contents.get(slot)), "script read " + slot);
            // Renaming mutates the nested display tag in place on Forge.
            rename(spirit, "script");
            check(ItemStack.matches(relic, saved), "script mutated original " + slot);
            rename(loaded.get(slot), "menu");
            check(ItemStack.matches(relic, saved), "decoder mutated original " + slot);
        }
        check(KeepsakeSlots.get(relic, -1).isEmpty() && KeepsakeSlots.get(relic, 16).isEmpty(),
                "out-of-range slot");

        var menu = new KeepsakeMenu(1, inventory, false);
        check(menu.stillValid(player), "menu validity");
        check(!menu.quickMoveStack(player, 2).isEmpty(), "withdrawal");
        check(KeepsakeSlots.get(relic, 2).isEmpty(), "stale item after withdrawal");
        int source = -1;
        for (int i = KeepsakeSlots.SIZE; i < menu.slots.size(); i++) {
            if (ItemStack.matches(menu.getSlot(i).getItem(), contents.get(2))) {
                check(source == -1, "duplicate spirit");
                source = i;
            }
        }
        check(source >= 0 && !menu.quickMoveStack(player, source).isEmpty(), "reinsertion");
        check(ItemStack.matches(saved, relic), "round trip");

        var wrong = NonNullList.withSize(KeepsakeSlots.SIZE, ItemStack.EMPTY);
        wrong.set(1, contents.get(2));
        KeepsakeSlots.write(relic, wrong);
        var preserved = relic.copy();
        var denied = new KeepsakeMenu(2, inventory, false);
        check(!denied.stillValid(player) && denied.quickMoveStack(player, 1).isEmpty()
                && ItemStack.matches(preserved, relic), "invalid data must be preserved");
        KeepsakeSlots.write(relic, contents);
        check(new KeepsakeMenu(3, inventory, false).stillValid(player), "reopen after recovery");
        System.out.println("KEEPSAKE_STORAGE_OK detached reads, 16 slots, invalid data and shift-click");
    }

    private static void rename(ItemStack item, String value) {
        item.setHoverName(Component.literal(value));
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
