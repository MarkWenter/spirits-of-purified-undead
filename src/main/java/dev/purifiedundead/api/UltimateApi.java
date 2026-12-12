package dev.purifiedundead.api;

import dev.purifiedundead.blightedarmaments.*;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** Server script access. Casting observes the same readiness checks as the book. */
public final class UltimateApi {
    public static String art(ItemStack scroll) {
        var a = UltimateContent.art(scroll);
        return a == null ? "" : a.id;
    }

    public static int selectedSlot(ItemStack book) {
        return book.is(UltimateContent.BOOK.get()) && !UltimateContent.IRON
                ? WitchBook.selected(book)
                : -1;
    }

    public static float damageFactor(String id) {
        var a = UltimateArt.byId(id);
        return a == null ? 0 : a.damage;
    }

    public static int cooldownTicks(String id) {
        var a = UltimateArt.byId(id);
        return a == null ? 0 : a.cooldown;
    }

    public static float damageFactorAtLevel(String id, int level) {
        var a = UltimateArt.byId(id);
        return a == null ? 0 : a.damageAt(level);
    }

    public static int cooldownTicksAtLevel(String id, int level) {
        var a = UltimateArt.byId(id);
        return a == null ? 0 : a.cooldownAt(level);
    }

    public static long remainingTicks(ServerPlayer p, String id) {
        var a = UltimateArt.byId(id);
        return a == null || p == null || !p.serverLevel().getServer().isSameThread()
                ? -1 : UltimateCast.remaining(p, a);
    }

    public static boolean cast(ServerPlayer p, String id) {
        var a = UltimateArt.byId(id);
        return p != null && a != null && UltimateCast.cast(p, a);
    }

    private UltimateApi() {}
}
