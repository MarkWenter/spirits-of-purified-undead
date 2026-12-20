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
        spell.castSpell(
                player.serverLevel(), UltimateArt.BASE_LEVEL, player, CastSource.SPELLBOOK, true);
        if (UltimateCast.remaining(player, art) <= 0)
            throw new AssertionError("No core cooldown for " + art);
        boolean active =
                MagicData.getPlayerMagicData(player).getPlayerCooldowns().isOnCooldown(spell);
        if (active != (art != UltimateArt.BLASPHEMOUS_LANCE))
            throw new AssertionError("Wrong cooldown start for " + art);
    }

    public static void castAtLevel(ServerPlayer player, UltimateArt art, int rank) {
        var spell = spell(art);
        spell.castSpell(player.serverLevel(), rank, player, CastSource.SPELLBOOK, true);
        if (art == UltimateArt.WRAITH_TALONS || art == UltimateArt.THORN_CLEAVE) {
            var timer =
                    MagicData.getPlayerMagicData(player)
                            .getPlayerCooldowns()
                            .getSpellCooldowns()
                            .get(spell.getSpellId());
            if (timer == null || timer.getCooldownRemaining() != art.cooldownAt(rank))
                throw new AssertionError("native rank cooldown " + art + " " + rank);
        }
    }

    public static void verifyScrollStations(ServerPlayer player, ItemStack book) {
        var level = player.serverLevel();
        var inv = player.getInventory();
        var registry = net.minecraft.core.registries.BuiltInRegistries.ITEM;
        var tile =
                new io.redspace.ironsspellbooks.block.scroll_forge.ScrollForgeTile(
                        player.blockPosition(),
                        io.redspace.ironsspellbooks.registries.BlockRegistry.SCROLL_FORGE_BLOCK
                                .get()
                                .defaultBlockState());
        tile.setLevel(level);
        var forge = new io.redspace.ironsspellbooks.gui.scroll_forge.ScrollForgeMenu(84, inv, tile);
        var anvil =
                new io.redspace.ironsspellbooks.gui.arcane_anvil.ArcaneAnvilMenu(
                        85, inv, net.minecraft.world.inventory.ContainerLevelAccess.NULL);
        forge.getBlankScrollSlot().set(new ItemStack(net.minecraft.world.item.Items.PAPER));
        forge.getFocusSlot()
                .set(
                        new ItemStack(
                                registry.get(
                                        net.minecraft.resources.ResourceLocation
                                                .fromNamespaceAndPath(
                                                        "irons_spellbooks", "blood_vial"))));
        int[] inkLevels = {5, 7, 8, 9, 10};
        var slots = ISpellContainer.getOrCreate(book);
        for (var art : UltimateArt.values()) {
            var spell = spell(art);
            if (slots.getSpellAtIndex(art.ordinal()).getLevel() != 5
                    || spell.getMinLevel() != 5
                    || spell.getMaxLevel() != 10
                    || new SpellData(spell, 1, true).getLevel() != 5
                    || new SpellData(
                                            io.redspace.ironsspellbooks.api.registry.SpellRegistry
                                                    .none(),
                                            1)
                                    .getLevel()
                            != 1)
                throw new AssertionError("scroll range or legacy migration " + art);
            ItemStack scroll = ItemStack.EMPTY;
            for (var rarity : SpellRarity.values()) {
                var ink =
                        registry.get(
                                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                                        "irons_spellbooks",
                                        rarity.name().toLowerCase(java.util.Locale.ROOT) + "_ink"));
                forge.getInkSlot().set(new ItemStack(ink));
                forge.setRecipeSpell(spell);
                var output = forge.getResultSlot().getItem();
                var data = ISpellContainer.get(output).getSpellAtIndex(0);
                if (output.getItem()
                                != io.redspace.ironsspellbooks.registries.ItemRegistry.SCROLL.get()
                        || data.getSpell() != spell
                        || data.getRarity() != rarity
                        || data.getLevel() != inkLevels[rarity.ordinal()])
                    throw new AssertionError("native scroll forge " + art + " " + rarity);
                if (rarity == SpellRarity.COMMON) scroll = output.copy();
            }
            for (int rank = 6; rank <= 11; rank++) {
                var ink =
                        registry.get(
                                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                                        "irons_spellbooks",
                                        spell.getRarity(rank)
                                                        .name()
                                                        .toLowerCase(java.util.Locale.ROOT)
                                                + "_ink"));
                anvil.getSlot(0).set(scroll);
                anvil.getSlot(1).set(new ItemStack(ink));
                anvil.createResult();
                var result = anvil.getSlot(2).getItem();
                if (rank == 11
                        ? !result.isEmpty()
                        : result.isEmpty()
                                || ISpellContainer.get(result).getSpellAtIndex(0).getLevel()
                                        != rank)
                    throw new AssertionError("native arcane anvil " + art + " rank " + rank);
                scroll = result.copy();
            }
        }
        System.out.println("ULTIMATE_SCROLL_STATIONS_OK");
    }

    public static void verifyHud(UltimateArt art, boolean expected) {
        float percent = ClientMagicData.getCooldownPercent(spell(art));
        if (!Float.isFinite(percent) || percent < 0 || percent > 1 || (percent > 0) != expected)
            throw new AssertionError("Unexpected native HUD fraction for " + art + ": " + percent);
        System.out.println("ULTIMATE_HUD_OK " + art + " " + percent);
    }

    private UltimateCooldownChecks() {}
}
