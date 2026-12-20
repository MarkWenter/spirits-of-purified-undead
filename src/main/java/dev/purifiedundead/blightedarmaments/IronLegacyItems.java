package dev.purifiedundead.blightedarmaments;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;

import io.redspace.ironsspellbooks.api.registry.AttributeRegistry;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.item.Scroll;
import io.redspace.ironsspellbooks.item.SpellBook;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.*;

import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import java.lang.reflect.Method;
import java.util.UUID;

/** Iron 2.x reads its public book/scroll NBT on demand. Never reseed an edited book. */
public final class IronLegacyItems {
    static class Book extends SpellBook implements ICurioItem {
        private final double blood = UltimateContent.CONFIG.decimal("book.bloodPower", .15F, 0, 10);
        private final double resist = UltimateContent.CONFIG.decimal("book.resist", .25F, 0, 10);
        private final int mana = UltimateContent.CONFIG.integer("book.mana", 300, 0, 100000);

        // Iron renamed this getter when introducing spell containers.
        public int getSpellSlots() {
            return 10;
        }

        public int getMaxSpellSlots() {
            return 10;
        }

        public SpellRarity getRarity() {
            return SpellRarity.EPIC;
        }

        public Rarity getRarity(ItemStack stack) {
            return Rarity.EPIC;
        }

        @Override
        public Multimap<Attribute, AttributeModifier> getAttributeModifiers(
                SlotContext slot, UUID id, ItemStack stack) {
            var attrs = HashMultimap.<Attribute, AttributeModifier>create();
            if ("spellbook".equals(slot.identifier()) && !slot.cosmetic()) {
                attrs.put(
                        AttributeRegistry.BLOOD_SPELL_POWER.get(),
                        new AttributeModifier(
                                id,
                                "Witch book blood power",
                                blood,
                                AttributeModifier.Operation.MULTIPLY_BASE));
                attrs.put(
                        AttributeRegistry.SPELL_RESIST.get(),
                        new AttributeModifier(
                                id,
                                "Witch book spell resist",
                                resist,
                                AttributeModifier.Operation.MULTIPLY_BASE));
                attrs.put(
                        AttributeRegistry.MAX_MANA.get(),
                        new AttributeModifier(
                                id, "Witch book mana", mana, AttributeModifier.Operation.ADDITION));
            }
            return attrs;
        }
    }

    // Iron 2.x only registers ring and necklace. Use its generation of Curios' slot API.
    static void registerBookSlot(
            net.minecraftforge.fml.event.lifecycle.InterModEnqueueEvent event) {
        net.minecraftforge.fml.InterModComms.sendTo(
                "curios",
                "register_type",
                () ->
                        new top.theillusivec4.curios.api.SlotTypeMessage.Builder("spellbook")
                                .size(1)
                                .priority(500)
                                .build());
    }

    static Item book() {
        return new Book();
    }

    private static final class ArtScroll extends Scroll {
        private final UltimateArt art;

        ArtScroll(UltimateArt art) {
            this.art = art;
        }
    }

    static Item scroll(UltimateArt art) {
        return new ArtScroll(art);
    }

    public static void initializeBook(ItemStack stack) {
        if (stack == null
                || !(stack.getItem() instanceof Book)
                || stack.getTagElement("ISB_spellbook") != null) return;
        var book = new CompoundTag();
        book.putInt("spellSlots", 10);
        book.putInt("activeSpellIndex", 0);
        var slots = new ListTag();
        for (var art : UltimateArt.values()) {
            var entry = new CompoundTag();
            entry.putString("sid", "purified_undead:" + art.id);
            entry.putInt("level", UltimateArt.BASE_LEVEL);
            entry.putInt("slot", slots.size());
            slots.add(entry);
        }
        book.put("spells", slots);
        stack.addTagElement("ISB_spellbook", book);
    }

    public static void initializeScroll(ItemStack stack) {
        if (!(stack.getItem() instanceof ArtScroll scroll)
                || stack.getTagElement("ISB_spell") != null) return;
        var tag = stack.getOrCreateTagElement("ISB_spell");
        tag.putString("id", "purified_undead:" + scroll.art.id);
        tag.putInt("level", UltimateArt.BASE_LEVEL);
    }

    static UltimateArt inscribedArt(ItemStack stack) {
        if (!(stack.getItem() instanceof Scroll)) return null;
        var tag = stack.getTagElement("ISB_spell");
        if (tag == null) return null;
        var id = tag.getString("id");
        for (var art : UltimateArt.values()) if (id.equals("purified_undead:" + art.id)) return art;
        return null;
    }

    private static final class Summons {
        static final Method OWNER = ownerMethod();

        private static Method ownerMethod() {
            try {
                return Class.forName("io.redspace.ironsspellbooks.entity.mobs.MagicSummon")
                        .getMethod("getSummoner");
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Missing Iron summon API", e);
            }
        }
    }

    static boolean summonedBy(ServerPlayer player, LivingEntity entity) {
        var owner = Summons.OWNER;
        if (!owner.getDeclaringClass().isInstance(entity)) return false;
        try {
            return owner.invoke(entity) == player;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Reading Iron summon owner", e);
        }
    }

    private IronLegacyItems() {}
}
