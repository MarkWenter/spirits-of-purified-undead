package dev.purifiedundead.blightedarmaments;

import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.events.ModifySpellLevelEvent;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.*;
import io.redspace.ironsspellbooks.api.spells.*;
import io.redspace.ironsspellbooks.item.*;
import io.redspace.ironsspellbooks.item.weapons.AttributeContainer;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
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
            ENTRIES.put(art, SPELLS.register(art.id, () -> new ArtSpell(art)));
        SPELLS.register(bus);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(IronUltimates::level);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(
                IronUltimates::alignCooldown);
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
            io.redspace.ironsspellbooks.IronsSpellbooks.MAGIC_MANAGER.addCooldown(
                    player, ENTRIES.get(art).get(), hudSource);
        }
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
            io.redspace.ironsspellbooks.IronsSpellbooks.MAGIC_MANAGER.addCooldown(
                    player,
                    ENTRIES.get(UltimateArt.BLASPHEMOUS_LANCE).get(),
                    sourceType == CastSource.SCROLL ? CastSource.SPELLBOOK : sourceType);
        }
    }

    private static void level(ModifySpellLevelEvent event) {
        if (event.getSpell() instanceof ArtSpell
                && event.getEntity() != null
                && CuriosApi.getCuriosInventory(event.getEntity())
                        .map(
                                h ->
                                        h.findFirstCurio(UltimateContent.BOOK.get())
                                                .filter(
                                                        s ->
                                                                s.slotContext()
                                                                        .identifier()
                                                                        .equals("spellbook"))
                                                .isPresent())
                        .orElse(false)) event.addLevels(BONUS);
    }

    static boolean summonedBy(ServerPlayer player, LivingEntity entity) {
        return entity instanceof io.redspace.ironsspellbooks.entity.mobs.IMagicSummon summon
                && summon.getSummoner() == player;
    }

    static Item book() {
        var book =
                new SpellBook(10, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)) {
                    @Override
                    public void initializeSpellContainer(ItemStack stack) {
                        if (stack == null || ISpellContainer.isSpellContainer(stack)) return;
                        var slots = ISpellContainer.create(10, true, true).mutableCopy();
                        for (var art : UltimateArt.values())
                            slots.addSpell(ENTRIES.get(art).get(), UltimateArt.BASE_LEVEL, false);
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
        return spell instanceof ArtSpell ultimate ? ultimate.art : null;
    }

    static Item scroll(UltimateArt art) {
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
                        ENTRIES.get(art).get(), UltimateArt.BASE_LEVEL, stack);
        }
    }

    public static final class ArtSpell extends AbstractSpell {
        private final UltimateArt art;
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
                            .setAllowCrafting(true)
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

        @Override
        public void onCast(
                Level level, int rank, LivingEntity caster, CastSource source, MagicData data) {
            if (caster instanceof ServerPlayer p
                    && UltimateCast.cast(p, art, rank, getSpellPower(rank, p)))
                startCooldown(p, art, source);
            super.onCast(level, rank, caster, source, data);
        }
    }

    private IronUltimates() {}
}
