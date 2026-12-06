package dev.purifiedundead.blightedarmaments;

import io.redspace.ironsspellbooks.api.registry.*;
import io.redspace.ironsspellbooks.api.spells.*;
import io.redspace.ironsspellbooks.item.*;
import io.redspace.ironsspellbooks.item.weapons.AttributeContainer;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.item.*;

import java.util.*;

final class IronContainerItems {
    static boolean summonedBy(ServerPlayer player, LivingEntity entity) {
        return entity instanceof io.redspace.ironsspellbooks.entity.mobs.IMagicSummon summon
                && summon.getSummoner() == player;
    }

    static Item book() {
        if (!IronUltimates.hasIronClass("api.spells.ISpellContainerMutable"))
            return new IronMutableBook();
        var book =
                new SpellBook(10, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)) {
                    @Override
                    public void initializeSpellContainer(ItemStack stack) {
                        if (stack == null || ISpellContainer.isSpellContainer(stack)) return;
                        var slots = ISpellContainer.create(10, true, true).mutableCopy();
                        for (var art : UltimateArt.values())
                            slots.addSpell(IronUltimates.spell(art), UltimateArt.BASE_LEVEL, false);
                        ISpellContainer.set(stack, slots.toImmutable());
                    }
                };
        var cfg = UltimateContent.CONFIG;
        return book.withSpellbookAttributes(
                new AttributeContainer(
                        AttributeRegistry.BLOOD_SPELL_POWER,
                        cfg.decimal("book.bloodPower", .15F, 0, 10),
                        Operation.MULTIPLY_BASE),
                new AttributeContainer(
                        AttributeRegistry.SPELL_RESIST,
                        cfg.decimal("book.resist", .25F, 0, 10),
                        Operation.MULTIPLY_BASE),
                new AttributeContainer(
                        AttributeRegistry.MAX_MANA,
                        cfg.integer("book.mana", 300, 0, 100000),
                        Operation.ADDITION));
    }

    static UltimateArt inscribedArt(ItemStack stack) {
        if (!(stack.getItem() instanceof Scroll) || !ISpellContainer.isSpellContainer(stack))
            return null;
        var spell = ISpellContainer.get(stack).getSpellAtIndex(0).getSpell();
        return spell instanceof IronUltimates.ArtSpell ultimate ? ultimate.art : null;
    }

    private static final boolean PROPERTIES_SCROLL = takesProperties();

    private static boolean takesProperties() {
        try {
            Scroll.class.getConstructor(Item.Properties.class);
            return true;
        } catch (NoSuchMethodException previous) {
            return false;
        }
    }

    static Item scroll(UltimateArt art) {
        if (PROPERTIES_SCROLL)
            return new PropertiesArtScroll(() -> IronUltimates.spell(art), UltimateArt.BASE_LEVEL);
        return new ArtScroll(art);
    }

    private static final class ArtScroll extends Scroll implements IPresetSpellContainer {
        private final UltimateArt art;

        ArtScroll(UltimateArt art) {
            super();
            this.art = art;
        }

        @Override
        public void initializeSpellContainer(ItemStack stack) {
            if (stack != null && !ISpellContainer.isSpellContainer(stack))
                ISpellContainer.createScrollContainer(
                        IronUltimates.spell(art), UltimateArt.BASE_LEVEL, stack);
        }
    }

    private IronContainerItems() {}
}
