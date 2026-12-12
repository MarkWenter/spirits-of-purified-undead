package dev.purifiedundead.blightedarmaments;

import dev.purifiedundead.util.FailureIsolation;

import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.events.ModifySpellLevelEvent;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.*;
import io.redspace.ironsspellbooks.api.spells.*;
import io.redspace.ironsspellbooks.item.*;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;

import top.theillusivec4.curios.api.CuriosApi;

import java.util.*;
import java.util.function.Supplier;

/** Loaded only when the optional spell registry exists. */
public final class IronUltimates {
    private static final DeferredRegister<AbstractSpell> SPELLS =
            DeferredRegister.create(SpellRegistry.SPELL_REGISTRY_KEY, "purified_undead");
    private static final Map<UltimateArt, Supplier<ArtSpell>> ENTRIES =
            new EnumMap<>(UltimateArt.class);
    private static final int BONUS = UltimateContent.CONFIG.integer("book.spellLevels", 2, 0, 100);

    static void register(IEventBus bus) {
        for (var art : UltimateArt.values())
            ENTRIES.put(
                    art,
                    SPELLS.register(
                            art.id,
                            () -> LEGACY_ITEMS ? new OldCastSpell(art) : new ArtSpell(art)));
        SPELLS.register(bus);
        if (LEGACY_ITEMS) bus.addListener(IronLegacyItems::registerBookSlot);
        if (hasIronClass("api.events.ModifySpellLevelEvent")) LevelEvents.register();
        if (HAS_COOLDOWN_EVENT) CooldownEvents.register();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(
                IronUltimates::finishBeamCooldown);
    }

    private static final String BEAM_DUE = "purified_undead:beam_cooldown_due",
            BEAM_SOURCE = "purified_undead:beam_cast_source";

    static void bookCooldown(ServerPlayer player, UltimateArt art) {
        startCooldown(player, art, CastSource.SPELLBOOK);
    }

    private static void startCooldown(ServerPlayer player, UltimateArt art, CastSource source) {
        // A single-use scroll still locks the same art in a carried spellbook.
        CastSource hudSource = source == CastSource.SCROLL ? CastSource.SPELLBOOK : source;
        if (art == UltimateArt.BLASPHEMOUS_LANCE) {
            var tag = player.getPersistentData();
            tag.putLong(BEAM_DUE, player.level().getGameTime() + UltimateCast.BEAM_ACTIVE_TICKS);
            tag.putInt(BEAM_SOURCE, hudSource.ordinal());
        } else {
            applyCooldown(player, art, hudSource);
        }
    }

    private static void applyCooldown(ServerPlayer player, UltimateArt art, CastSource source) {
        // The local cooldown is authoritative and already committed. Do not replay a
        // failed external event or undo the cast if the optional HUD cannot synchronise.
        FailureIsolation.run("Iron ultimate cooldown", () -> syncCooldown(player, art, source));
    }

    private static void syncCooldown(ServerPlayer player, UltimateArt art, CastSource source) {
        var spell = ENTRIES.get(art).get();
        if (HAS_COOLDOWN_EVENT) {
            io.redspace.ironsspellbooks.IronsSpellbooks.MAGIC_MANAGER.addCooldown(
                    player, spell, source);
        } else {
            var cooldowns = MagicData.getPlayerMagicData(player).getPlayerCooldowns();
            cooldowns.addCooldown(spell, (int) UltimateCast.remaining(player, art));
            cooldowns.syncToPlayer(player);
        }
    }

    // Older releases expose the cooldown table and its native sync packet, but no Pre event.
    private static final boolean HAS_COOLDOWN_EVENT =
            hasIronClass("api.events.SpellCooldownAddedEvent$Pre");

    static boolean hasIronClass(String name) {
        try {
            Class.forName(
                    "io.redspace.ironsspellbooks." + name,
                    false,
                    IronUltimates.class.getClassLoader());
            return true;
        } catch (LinkageError incompatible) {
            FailureIsolation.report("Iron optional API lookup", incompatible);
            return false;
        } catch (ClassNotFoundException absent) {
            return false;
        }
    }

    private static final class CooldownEvents {
        static void register() {
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(
                    CooldownEvents::alignCooldown);
        }

        private static void alignCooldown(
                io.redspace.ironsspellbooks.api.events.SpellCooldownAddedEvent.Pre event) {
            if (!(event.getEntity() instanceof ServerPlayer player)
                    || !(event.getSpell() instanceof ArtSpell spell)) return;
            int remaining =
                    (int) Math.min(spell.art.cooldown, UltimateCast.remaining(player, spell.art));
            if (remaining == 0) return;
            // The native HUD must cover at least the real lock. Deduct offline time for a deferred
            // beam.
            int elapsed = spell.art.cooldown - remaining;
            event.setEffectiveCooldown(Math.max(remaining, event.getEffectiveCooldown() - elapsed));
        }
    }

    private static void finishBeamCooldown(
            net.minecraftforge.event.TickEvent.PlayerTickEvent event) {
        if (event.phase != net.minecraftforge.event.TickEvent.Phase.END
                || !(event.player instanceof ServerPlayer player)) return;
        var tag = player.getPersistentData();
        if (!tag.contains(BEAM_DUE) || tag.getLong(BEAM_DUE) > player.level().getGameTime()) return;
        int source = tag.getInt(BEAM_SOURCE);
        tag.remove(BEAM_SOURCE);
        tag.remove(BEAM_DUE);
        var sources = CastSource.values();
        if (source < 0 || source >= sources.length) return;
        if (UltimateCast.remaining(player, UltimateArt.BLASPHEMOUS_LANCE) > 0) {
            var sourceType = sources[source];
            applyCooldown(
                    player,
                    UltimateArt.BLASPHEMOUS_LANCE,
                    sourceType == CastSource.SCROLL ? CastSource.SPELLBOOK : sourceType);
        }
    }

    private static final class LevelEvents {
        static void register() {
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(LevelEvents::level);
        }

        private static void level(ModifySpellLevelEvent event) {
            if (event.getSpell() instanceof ArtSpell) event.addLevels(bookBonus(event.getEntity()));
        }
    }

    public static int bookBonus(LivingEntity entity) {
        try {
            return equippedBonus(entity);
        } catch (RuntimeException | LinkageError failure) {
            FailureIsolation.report("Iron book slot", failure);
            return 0;
        }
    }

    private static int equippedBonus(LivingEntity entity) {
        return entity != null
                        && CuriosApi.getCuriosInventory(entity)
                                .map(
                                        h ->
                                                h.findFirstCurio(
                                                                s ->
                                                                        s.is(
                                                                                UltimateContent.BOOK
                                                                                        .get()))
                                                        .filter(
                                                                s ->
                                                                        s.slotContext()
                                                                                .identifier()
                                                                                .equals(
                                                                                        "spellbook"))
                                                        .isPresent())
                                .orElse(false)
                ? BONUS
                : 0;
    }

    private static final boolean LEGACY_ITEMS = !hasIronClass("api.spells.ISpellContainer");

    static ArtSpell spell(UltimateArt art) {
        return ENTRIES.get(art).get();
    }

    static Item book() {
        return LEGACY_ITEMS ? IronLegacyItems.book() : IronContainerItems.book();
    }

    static Item scroll(UltimateArt art) {
        return LEGACY_ITEMS ? IronLegacyItems.scroll(art) : IronContainerItems.scroll(art);
    }

    static UltimateArt inscribedArt(ItemStack stack) {
        return LEGACY_ITEMS
                ? IronLegacyItems.inscribedArt(stack)
                : IronContainerItems.inscribedArt(stack);
    }

    static boolean summonedBy(ServerPlayer player, LivingEntity entity) {
        return hasModernSummons
                ? IronContainerItems.summonedBy(player, entity)
                : IronLegacyItems.summonedBy(player, entity);
    }

    private static final boolean hasModernSummons = hasIronClass("entity.mobs.IMagicSummon");

    public static class ArtSpell extends AbstractSpell {
        final UltimateArt art;
        private final ResourceLocation id;
        private final DefaultConfig config;

        ArtSpell(UltimateArt art) {
            this.art = art;
            id = ResourceLocation.fromNamespaceAndPath("purified_undead", art.id);
            config =
                    new DefaultConfig()
                            .setSchoolResource(SchoolRegistry.BLOOD_RESOURCE)
                            .setMinRarity(SpellRarity.COMMON)
                            .setMaxLevel(UltimateArt.MAX_SCROLL_LEVEL)
                            .setCooldownSeconds(art.cooldown / 20.0)
                            .build();
            baseSpellPower = 1;
            spellPowerPerLevel = 0;
            baseManaCost = 0;
            manaCostPerLevel = 0;
            castTime = 0;
        }

        @Override
        public int getMinLevel() {
            return UltimateArt.BASE_LEVEL;
        }

        @Override
        public SpellRarity getRarity(int level) {
            if (level >= 10) return SpellRarity.LEGENDARY;
            if (level == 9) return SpellRarity.EPIC;
            if (level == 8) return SpellRarity.RARE;
            if (level == 7) return SpellRarity.UNCOMMON;
            return SpellRarity.COMMON;
        }

        @Override
        public int getMinLevelForRarity(SpellRarity rarity) {
            return switch (rarity) {
                case COMMON -> UltimateArt.BASE_LEVEL;
                case UNCOMMON -> 7;
                case RARE -> 8;
                case EPIC -> 9;
                case LEGENDARY -> UltimateArt.MAX_SCROLL_LEVEL;
            };
        }

        @Override
        public ResourceLocation getSpellResource() {
            return id;
        }

        @Override
        public DefaultConfig getDefaultConfig() {
            return config;
        }

        @Override
        public List<MutableComponent> getUniqueInfo(int level, LivingEntity caster) {
            var damage =
                    Component.translatable(
                            "tooltip.purified_undead.ultimate.rank_damage",
                            String.format(Locale.ROOT, "%.3f", UltimateArt.levelMultiplier(level)));
            return switch (art) {
                case THORN_CLEAVE, WRAITH_TALONS ->
                        List.of(
                                damage,
                                Component.translatable(
                                        "tooltip.purified_undead.ultimate.rank_cooldown",
                                        art.cooldownAt(level) / 20.0));
                case LIONS_BLOOD_ROAR ->
                        List.of(
                                damage,
                                Component.translatable(
                                        "tooltip.purified_undead.ultimate.radius",
                                        (int) UltimateArt.roarRadius(level)));
                case WOLF_SLAM ->
                        List.of(
                                damage,
                                Component.translatable(
                                        "tooltip.purified_undead.ultimate.strikes",
                                        UltimateArt.castLevel(level)));
                default -> List.of(damage);
            };
        }

        @Override
        public CastType getCastType() {
            return CastType.INSTANT;
        }

        @Override
        public boolean checkPreCastConditions(
                Level level, int rank, LivingEntity caster, MagicData data) {
            return (level.isClientSide
                            || caster instanceof ServerPlayer p && UltimateCast.ready(p, art))
                    && super.checkPreCastConditions(level, rank, caster, data);
        }

        @Override
        public void castSpell(
                Level level,
                int rank,
                ServerPlayer player,
                CastSource source,
                boolean triggerCooldown) {
            // The successful server cast below starts the one shared timer, including in creative.
            super.castSpell(level, rank, player, source, false);
        }

        protected final float checkedPower(int rank, ServerPlayer player) {
            try {
                return getSpellPower(rank, player);
            } catch (RuntimeException | LinkageError failure) {
                FailureIsolation.report("Iron ultimate power", failure);
                return Float
                        .NaN; // cast() rejects this before placing entities or writing cooldowns.
            }
        }

        @Override
        public void onCast(
                Level level, int rank, LivingEntity caster, CastSource source, MagicData data) {
            if (caster instanceof ServerPlayer p
                    && UltimateCast.cast(p, art, rank, checkedPower(rank, p)))
                startCooldown(p, art, source);
            super.onCast(level, rank, caster, source, data);
        }
    }

    /** 2.x invokes onCast without a CastSource and requires both sound methods. */
    private static final class OldCastSpell extends ArtSpell {
        OldCastSpell(UltimateArt art) {
            super(art);
        }

        public void onCast(Level level, int rank, LivingEntity caster, MagicData data) {
            if (caster instanceof ServerPlayer player
                    && UltimateCast.cast(player, art, rank, checkedPower(rank, player))) {
                startCooldown(player, art, CastSource.SPELLBOOK);
            }
        }

        public Optional<net.minecraft.sounds.SoundEvent> getCastStartSound() {
            return Optional.empty();
        }

        public Optional<net.minecraft.sounds.SoundEvent> getCastFinishSound() {
            return Optional.empty();
        }
    }

    private IronUltimates() {}
}
