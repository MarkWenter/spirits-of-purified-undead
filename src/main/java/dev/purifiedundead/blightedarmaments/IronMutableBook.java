package dev.purifiedundead.blightedarmaments;

import io.redspace.ironsspellbooks.api.spells.*;

import net.minecraft.world.item.ItemStack;

import java.lang.reflect.Method;

/** The 3.x Forge container used to save each inscription directly to the stack. */
final class IronMutableBook extends IronLegacyItems.Book {
    private static final Method ADD_SPELL = findAddSpell();

    private static Method findAddSpell() {
        try {
            return ISpellContainer.class.getMethod(
                    "addSpell", AbstractSpell.class, int.class, boolean.class, ItemStack.class);
        } catch (NoSuchMethodException e) {
            throw new IllegalStateException("Missing mutable Iron spell container", e);
        }
    }

    @Override
    public void initializeSpellContainer(ItemStack stack) {
        if (stack == null || ISpellContainer.isSpellContainer(stack)) return;
        var slots = ISpellContainer.create(10, true, true);
        try {
            for (var art : UltimateArt.values()) {
                ADD_SPELL.invoke(
                        slots, IronUltimates.spell(art), UltimateArt.BASE_LEVEL, false, stack);
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Initializing Iron spell slots", e);
        }
    }
}
