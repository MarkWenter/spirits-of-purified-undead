package dev.purifiedundead.blightedarmaments;

import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.IPresetSpellContainer;
import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import io.redspace.ironsspellbooks.item.Scroll;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.function.Supplier;

/** Forge Iron 3.16+ removed the no-argument superclass constructor. */
final class PropertiesArtScroll extends Scroll implements IPresetSpellContainer {
    private final Supplier<? extends AbstractSpell> spell;
    private final int level;

    PropertiesArtScroll(Supplier<? extends AbstractSpell> spell, int level) {
        super(new Item.Properties().stacksTo(1));
        this.spell = spell;
        this.level = level;
    }

    @Override
    public void initializeSpellContainer(ItemStack stack) {
        if (stack != null && !ISpellContainer.isSpellContainer(stack))
            ISpellContainer.createScrollContainer(spell.get(), level, stack);
    }
}
