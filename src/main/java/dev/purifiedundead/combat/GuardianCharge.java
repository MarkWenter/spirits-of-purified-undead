package dev.purifiedundead.combat;

import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Vanilla samples melee damage halfway through the tick. Air swings also need a server clock. */
@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = "purified_undead")
public final class GuardianCharge {
    private record Contact(long time, ItemStack weapon) {}
    private static final WeakHashMap<ServerPlayer, Contact> CONTACTS = new WeakHashMap<>();
    private static final boolean BETTER_COMBAT = net.minecraftforge.fml.ModList.get().isLoaded("bettercombat");

    public static boolean full(Player p) {
        return p.getAttackStrengthScale(0.5F) >= 1F;
    }

    public static boolean elapsed(long last, long now, float delay) {
        return Float.isFinite(delay) && delay > 0
                && (last == Long.MIN_VALUE || now < last || (now > last && now - last + 0.5 >= delay));
    }

    // Better Combat sends its hit before ATTACK_HIT. Keep just this tick's pre-reset
    // charge for the same server player and weapon. Air swings have no such event.
    @net.minecraftforge.eventbus.api.SubscribeEvent
    public static void beforeMelee(net.minecraftforge.event.entity.player.AttackEntityEvent event) {
        if (BETTER_COMBAT && event.getEntity() instanceof ServerPlayer p && full(p)
                && GuardianWaveCombat.canEmit(p.getMainHandItem())) {
            CONTACTS.put(p, new Contact(p.level().getGameTime(), p.getMainHandItem()));
        }
    }

    static boolean atContact(ServerPlayer p) {
        if (!BETTER_COMBAT) return false;
        Contact contact = CONTACTS.remove(p);
        return contact != null && contact.time == p.level().getGameTime() && contact.weapon == p.getMainHandItem();
    }

    private GuardianCharge() {}
}
