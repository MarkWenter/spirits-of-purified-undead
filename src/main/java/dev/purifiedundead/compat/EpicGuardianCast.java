package dev.purifiedundead.compat;

import dev.purifiedundead.combat.GuardianCharge;
import dev.purifiedundead.combat.GuardianWaveCombat;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** Measure between real combo starts, not their delayed, possibly multiple contact events. */
public final class EpicGuardianCast {
    private record Cast(long tick, ItemStack weapon) {}
    private static final WeakHashMap<ServerPlayer, Cast> LAST_CAST = new WeakHashMap<>();

    public static void accepted(ServerPlayer player) {
        ItemStack weapon = player.getMainHandItem();
        if (!GuardianWaveCombat.canEmit(weapon)) return;
        long now = player.level().getGameTime();
        Cast last = LAST_CAST.put(player, new Cast(now, weapon));
        if (last == null || last.weapon != weapon) {
            GuardianWaveCombat.swing(player);
        } else if (GuardianCharge.elapsed(last.tick, now, player.getCurrentItemAttackStrengthDelay())) {
            GuardianWaveCombat.chargedCombo(player);
        }
    }

    private EpicGuardianCast() {}
}
