package dev.purifiedundead.validation;

import dev.purifiedundead.api.UltimateApi;
import dev.purifiedundead.blightedarmaments.UltimateArt;
import dev.purifiedundead.blightedarmaments.UltimateCast;
import dev.purifiedundead.blightedarmaments.UltimateContent;

import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.gui.inscription_table.InscriptionTableMenu;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

import top.theillusivec4.curios.api.CuriosApi;

import java.lang.reflect.Method;

/** Run on the server thread in a disposable world with Iron installed. */
public final class IronVersionChecks {
    public static void verify(ServerPlayer player) throws ReflectiveOperationException {
        var book = new ItemStack(UltimateContent.BOOK.get());
        var recipes = player.serverLevel().getRecipeManager();
        boolean vellum =
                BuiltInRegistries.ITEM.containsKey(
                        ResourceLocation.fromNamespaceAndPath("irons_spellbooks", "bloody_vellum"));
        for (String suffix : new String[] {"", "_paper"}) {
            var id =
                    ResourceLocation.fromNamespaceAndPath(
                            "purified_undead", "blighted_witch_book_iron" + suffix);
            check(
                    recipes.byKey(id).isPresent() == (suffix.isEmpty() == vellum),
                    "conditional recipe " + id);
        }

        Class<?> storage;
        boolean legacy;
        try {
            storage = Class.forName("io.redspace.ironsspellbooks.api.spells.ISpellContainer");
            legacy = false;
        } catch (ClassNotFoundException old) {
            storage =
                    Class.forName(
                            "io.redspace.ironsspellbooks.capabilities.spellbook.SpellBookData");
            legacy = true;
        }
        Method load =
                storage.getMethod(legacy ? "getSpellBookData" : "getOrCreate", ItemStack.class);
        Method slot = storage.getMethod(legacy ? "getSpell" : "getSpellAtIndex", int.class);
        Object slots = load.invoke(null, book);
        check(
                (int) storage.getMethod(legacy ? "getSpellSlots" : "getMaxSpellCount").invoke(slots)
                        == 10,
                "ten slots");
        check(
                (int)
                                storage.getMethod(legacy ? "getSpellCount" : "getActiveSpellCount")
                                        .invoke(slots)
                        == 8,
                "eight inscriptions");

        var equipped =
                CuriosApi.getCuriosInventory(player)
                        .orElseThrow(IllegalStateException::new)
                        .getCurios()
                        .get("spellbook")
                        .getStacks();
        equipped.setStackInSlot(0, book);
        var table = new InscriptionTableMenu(83, player.getInventory(), ContainerLevelAccess.NULL);
        table.getSpellBookSlot().set(book);
        table.setSelectedSpell(0);
        var result = table.getResultSlot();
        var removed = result.remove(1);
        check(
                !removed.isEmpty() && UltimateApi.art(removed).equals("thorn_cleave"),
                "extracted spell");
        result.onTake(player, removed);
        table.getScrollSlot().set(removed);
        table.doInscription(9);
        slots = load.invoke(null, book);
        player.setGameMode(GameType.CREATIVE);
        Method getLevel;
        try {
            getLevel = AbstractSpell.class.getMethod("getLevelFor", int.class, LivingEntity.class);
        } catch (NoSuchMethodException old) {
            getLevel = AbstractSpell.class.getMethod("getLevel", int.class, LivingEntity.class);
        }
        for (var art : UltimateArt.values()) {
            Object entry = slot.invoke(slots, art.ordinal() == 0 ? 9 : art.ordinal());
            var spell = (AbstractSpell) entry.getClass().getMethod("getSpell").invoke(entry);
            check(spell.getSpellResource().getPath().equals(art.id), "transferred slot " + art);
            int rank = (int) entry.getClass().getMethod("getLevel").invoke(entry);
            var oldEntry =
                    entry.getClass()
                            .getConstructor(AbstractSpell.class, int.class)
                            .newInstance(spell, 1);
            check(
                    (int) entry.getClass().getMethod("getLevel").invoke(oldEntry)
                            == UltimateArt.BASE_LEVEL,
                    "saved rank " + art);
            int effective = (int) getLevel.invoke(spell, rank, player);
            check(rank == 5 && effective == 7, "worn-book bonus " + art);
            var scroll = new ItemStack(UltimateContent.scroll(art));
            Object scrollEntry;
            if (legacy) {
                scrollEntry =
                        entry.getClass()
                                .getMethod("getSpellData", ItemStack.class)
                                .invoke(null, scroll);
            } else {
                scrollEntry = slot.invoke(load.invoke(null, scroll), 0);
            }
            check(
                    scrollEntry.getClass().getMethod("getSpell").invoke(scrollEntry) == spell,
                    "crafted scroll " + art);
            spell.castSpell(player.serverLevel(), effective, player, CastSource.SPELLBOOK, true);
            check(UltimateCast.remaining(player, art) > 0, "native cast " + art);
            check(
                    MagicData.getPlayerMagicData(player).getPlayerCooldowns().isOnCooldown(spell)
                            == (art != UltimateArt.BLASPHEMOUS_LANCE),
                    "native cooldown " + art);
            System.out.println("COMPAT_CAST_OK " + art);
        }
    }

    private static void check(boolean condition, String label) {
        if (!condition) throw new AssertionError(label);
    }

    private IronVersionChecks() {}
}
