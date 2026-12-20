package dev.purifiedundead.blightedarmaments;

import dev.purifiedundead.util.FailureIsolation;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.*;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.DeferredRegister;

import java.util.*;
import java.util.function.*;

public final class UltimateContent {
    static final ArmamentProperties CONFIG =
            new ArmamentProperties("purified_undead-ultimates.properties");
    static final boolean LEGACY_COOLDOWNS = CONFIG.integer("cooldownVersion", 1, 1, 2) == 1;
    public static final boolean IRON = ModList.get().isLoaded("irons_spellbooks");
    private static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(Registries.ITEM, "purified_undead");
    private static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, "purified_undead");
    private static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, "purified_undead");
    private static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(Registries.MOB_EFFECT, "purified_undead");
    public static final Supplier<MobEffect> EXPOSED =
            EFFECTS.register(
                    "orb_exposure", () -> new MobEffect(MobEffectCategory.HARMFUL, 0x8b153c) {});
    public static final Supplier<MenuType<UltimateMenu>> MENU =
            MENUS.register(
                    "ultimate_wheel",
                    () -> new MenuType<>(UltimateMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final Supplier<EntityType<UltimateCast>> CAST =
            ENTITIES.register(
                    "ultimate_cast",
                    () ->
                            EntityType.Builder.<UltimateCast>of(UltimateCast::new, MobCategory.MISC)
                                    .sized(.1F, .1F)
                                    .noSave()
                                    .noSummon()
                                    .fireImmune()
                                    .clientTrackingRange(6)
                                    .updateInterval(1)
                                    .build("purified_undead:ultimate_cast"));
    public static final Supplier<Item> BOOK =
            ITEMS.register(
                    "blighted_witch_book", () -> IRON ? IronUltimates.book() : new WitchBook());
    public static final Supplier<Item> FRAGMENT =
            ITEMS.register(
                    "secret_fragment",
                    () ->
                            new Item(
                                    new Item.Properties()
                                            .stacksTo(
                                                    CONFIG.integer(
                                                            "fragment.stackSize", 64, 1, 64))));
    private static final Map<UltimateArt, Supplier<Item>> SCROLLS = new LinkedHashMap<>();

    public static void register(IEventBus bus) {
        for (var art : UltimateArt.values())
            SCROLLS.put(
                    art,
                    ITEMS.register(
                            art.id,
                            () ->
                                    IRON
                                            ? IronUltimates.scroll(art)
                                            : new Item(new Item.Properties().stacksTo(1))));
        ITEMS.register(bus);
        MENUS.register(bus);
        ENTITIES.register(bus);
        EFFECTS.register(bus);
        if (IRON) IronUltimates.register(bus);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(
                UltimateCast::exposureDamage);
    }

    public static Item scroll(UltimateArt art) {
        return SCROLLS.get(art).get();
    }

    public static UltimateArt art(ItemStack stack) {
        for (var entry : SCROLLS.entrySet())
            if (stack.is(entry.getValue().get())) return entry.getKey();
        if (!IRON || stack.isEmpty()) return null;
        try {
            return IronUltimates.inscribedArt(stack);
        } catch (RuntimeException | LinkageError failure) {
            FailureIsolation.report("Iron scroll contents", failure);
            return null;
        }
    }

    public static void creative(Consumer<Item> out) {
        ITEMS.getEntries().forEach(e -> out.accept(e.get()));
    }

    private UltimateContent() {}
}
