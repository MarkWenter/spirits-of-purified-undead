package dev.purifiedundead.validation;

import dev.purifiedundead.blightedarmaments.*;

import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.*;
import io.redspace.ironsspellbooks.player.ClientMagicData;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** Checks both ends of Iron's own cooldown packet in a running integrated test client. */
public final class UltimateCooldownChecks {
    private static AbstractSpell spell(UltimateArt art) {
        var scroll = new ItemStack(UltimateContent.scroll(art));
        return ISpellContainer.getOrCreate(scroll).getSpellAtIndex(0).getSpell();
    }

    public static void castFromBook(ServerPlayer player, UltimateArt art) {
        var spell = spell(art);
        spell.castSpell(player.serverLevel(), 1, player, CastSource.SPELLBOOK, true);
        if (UltimateCast.remaining(player, art) <= 0)
            throw new AssertionError("No core cooldown for " + art);
        boolean active =
                MagicData.getPlayerMagicData(player).getPlayerCooldowns().isOnCooldown(spell);
        if (active != (art != UltimateArt.BLASPHEMOUS_LANCE))
            throw new AssertionError("Wrong cooldown start for " + art);
    }

    public static void verifyHud(UltimateArt art, boolean expected) {
        float percent = ClientMagicData.getCooldownPercent(spell(art));
        if (!Float.isFinite(percent) || percent < 0 || percent > 1 || (percent > 0) != expected)
            throw new AssertionError("Unexpected native HUD fraction for " + art + ": " + percent);
        System.out.println("ULTIMATE_HUD_OK " + art + " " + percent);
    }

    private UltimateCooldownChecks() {}
}
