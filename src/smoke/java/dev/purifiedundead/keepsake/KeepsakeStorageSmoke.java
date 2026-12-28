package dev.purifiedundead.keepsake;

import com.mojang.authlib.GameProfile;
import dev.purifiedundead.api.PurifiedUndeadScripts;
import dev.purifiedundead.config.PurifiedUndeadConfig;
import dev.purifiedundead.content.ModItems;
import dev.purifiedundead.content.item.AncientContractItem;
import java.util.UUID;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.FakePlayer;
import top.theillusivec4.curios.api.CuriosApi;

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
        unique(player, saved);
        dev.purifiedundead.combat.LilyAssistSmoke.run(level);
    }

    private static void unique(FakePlayer player, ItemStack loaded) {
        // Grow the Curios group, including the visibility data used by insertItem's SlotContext.
        var group = CuriosApi.getCuriosInventory(player).orElseThrow(IllegalStateException::new)
                .getCurios().get(AncientContractItem.WHITE_WITCH_RELIC_SLOT_ID);
        if (group.getSlots() < 2) group.grow(2 - group.getSlots());
        group.update();
        var slots = group.getStacks();
        check(slots.getSlots() >= 2 && group.getRenders().size() >= 2, "two usable relic slots");
        var switchValue = PurifiedUndeadConfig.VALUES.allowDuplicateWhiteWitchRelics;
        boolean initial = switchValue.get();
        try {
            var empty = new ItemStack(ModItems.LOST_KEEPSAKE.get());
            for (boolean allow : new boolean[]{true, false}) {
                switchValue.set(allow);
                check(slots.insertItem(0, loaded.copy(), false).isEmpty(), "equip first keepsake");
                check(slots.isItemValid(0, empty), "replace in same slot");
                check(!slots.isItemValid(1, empty)
                        && !slots.insertItem(1, empty.copy(), false).isEmpty()
                        && slots.getStackInSlot(1).isEmpty(), "deny second keepsake");
                check(ItemStack.matches(loaded, slots.extractItem(0, 1, false)), "keep all sixteen items");
                check(slots.isItemValid(1, empty), "equip elsewhere after removal");
                var heart = new ItemStack(ModItems.TIRED_HEART.get());
                slots.setStackInSlot(0, heart);
                check(slots.isItemValid(1, heart.copy()) == allow, "ordinary duplicate rule");
                slots.setStackInSlot(0, ItemStack.EMPTY);
            }
            System.out.println("KEEPSAKE_UNIQUE_OK Curios insert, replace, remove and duplicate settings");
        } finally {
            switchValue.set(initial);
        }
    }

    private static void rename(ItemStack item, String value) {
        item.setHoverName(Component.literal(value));
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
