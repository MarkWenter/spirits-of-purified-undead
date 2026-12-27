package dev.purifiedundead.client;

import dev.purifiedundead.combat.GuardianCharge;
import net.bettercombat.api.MinecraftClient_BetterCombat;
import net.bettercombat.api.client.BetterCombatClientEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

/** The contact event also fires on a miss, but never on a cancelled upswing or a feint. */
final class BetterCombatGuardianInput {
    private static ItemStack chargedWeapon = ItemStack.EMPTY;
    private static int chargedTick;

    static void register() {
        BetterCombatClientEvents.ATTACK_HIT.register((player, hand, targets, cursor) -> {
            if (!hand.isOffHand() && player.getMainHandItem() == chargedWeapon && player.tickCount == chargedTick)
                GuardianWaveInput.requestSwing(true);
            chargedWeapon = ItemStack.EMPTY;
        });
    }

    // BC performs the hit at the beginning of the next Minecraft tick, then resets
    // attack strength before notifying listeners. Snapshot the preceding end tick.
    static boolean inUpswing(Minecraft mc) {
        chargedWeapon = ItemStack.EMPTY;
        if (!((Object) mc instanceof MinecraftClient_BetterCombat combat)) return false;
        // The end tick just before contact can already report zero on a tickCount-based swing.
        if (combat.getUpswingTicks() <= 0 && !combat.isWeaponSwingInProgress()) return false;
        if (GuardianCharge.full(mc.player)) {
            chargedTick = mc.player.tickCount;
            chargedWeapon = mc.player.getMainHandItem();
        }
        return true;
    }

    private BetterCombatGuardianInput() {}
}
