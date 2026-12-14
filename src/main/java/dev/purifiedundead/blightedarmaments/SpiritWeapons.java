package dev.purifiedundead.blightedarmaments;

import static dev.purifiedundead.blightedarmaments.SpiritConfig.*;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;
import java.util.function.Supplier;

public final class SpiritWeapons {
    private SpiritWeapons() {}

    private static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(Registries.ITEM, "purified_undead");
    private static final DeferredRegister<EntityType<?>> TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, "purified_undead");

    public static final Supplier<Item> SIEGRID =
            ITEMS.register(
                    "guardian_siegrid", () -> new SpiritItem(SpiritItem.Kind.FLAIL, FLAIL_CHARGES));
    public static final Supplier<Item> MERCHANT =
            ITEMS.register("western_merchant", () -> new SpiritItem(SpiritItem.Kind.RAVEN, 0));
    public static final Supplier<Item> MAIDEN =
            ITEMS.register("castle_town_maiden", () -> new SpiritItem(SpiritItem.Kind.HOUND, 0));
    public static final Supplier<Item> FUNGUS =
            ITEMS.register(
                    "fungal_sorcerer", () -> new SpiritItem(SpiritItem.Kind.CLOUD, CLOUD_CHARGES));
    public static final Supplier<Item> KEEPER =
            ITEMS.register(
                    "elder_crypt_keeper",
                    () -> new SpiritItem(SpiritItem.Kind.SHELL, SHELL_CHARGES));
    public static final Supplier<Item> ARCHER =
            ITEMS.register("fallen_archer", FallenArcherItem::new);
    public static final Supplier<Item> FLOWER =
            ITEMS.register(
                    "floral_witch", () -> new SpiritItem(SpiritItem.Kind.FLOWER, FLOWER_CHARGES));
    public static final Supplier<Item> GARDEN =
            ITEMS.register(
                    "fungi_and_flowers",
                    () -> new SpiritItem(SpiritItem.Kind.GARDEN, GARDEN_CHARGES));
    public static final Supplier<Item> SENTINEL =
            ITEMS.register("fallen_sentinel", SpectralTools.Sword::new);
    public static final Supplier<Item> SUBJECT =
            ITEMS.register(
                    "hidden_subject",
                    () ->
                            new net.minecraft.world.item.ShieldItem(
                                    new Item.Properties().durability(SUBJECT_DURABILITY)));
    public static final Supplier<Item> EXECUTIONER =
            ITEMS.register("dark_executioner", SpectralTools.Axe::new);

    public static final Supplier<Item> FIN =
            ITEMS.register("half_blighted_criminal", () -> new AirBlade(AirBlade.Style.FIN));
    public static final Supplier<Item> CLAW =
            ITEMS.register("forbidden_warrior", () -> new AirBlade(AirBlade.Style.CLAW));
    public static final Supplier<Item> CHIEF =
            ITEMS.register(
                    "cliff_village_chief",
                    () -> new SpiritItem(SpiritItem.Kind.CHIEF, ArsenalConfig.CHIEF_CHARGES));
    public static final Supplier<Item> LEADER =
            ITEMS.register(
                    "guardian_chief",
                    () -> new SpiritItem(SpiritItem.Kind.LEADER, ArsenalConfig.LEADER_CHARGES));
    public static final Supplier<Item> KING =
            ITEMS.register("one_eyed_kings_shield", () -> new AirBlade(AirBlade.Style.KING));
    public static final Supplier<Item> ORPHAN =
            ITEMS.register(
                    "rot_dragon_orphan",
                    () -> new SpiritItem(SpiritItem.Kind.ORPHAN, ArsenalConfig.ORPHAN_CHARGES));
    public static final Supplier<EntityType<ArsenalCast>> CAST =
            type("arsenal_cast", ArsenalCast::new, .2F, .2F);
    public static final Supplier<EntityType<RotDragon>> DRAGON =
            type("rot_dragon", RotDragon::new, 2F, 2F);
    public static final Supplier<EntityType<DragonMist>> MIST =
            type("dragon_mist", DragonMist::new, .1F, .1F);

    public static final Supplier<EntityType<PhantomStrike>> STRIKE =
            type("phantom_strike", PhantomStrike::new, .1F, .1F);
    public static final Supplier<EntityType<CastleHound>> HOUND =
            type("castle_hound", CastleHound::new, .75F, 1.4F);
    public static final Supplier<EntityType<MerchantRaven>> RAVEN =
            type("merchant_raven", MerchantRaven::new, .6F, .75F);
    public static final Supplier<EntityType<SiegridFlail>> FLAIL =
            type("siegrid_flail", SiegridFlail::new, .25F, .25F);
    public static final Supplier<EntityType<SporeCloud>> CLOUD =
            type("spore_cloud", SporeCloud::new, .1F, .1F);
    public static final Supplier<EntityType<CryptShell>> SHELL =
            type("crypt_shell", CryptShell::new, .25F, .25F);

    private static <T extends Entity> Supplier<EntityType<T>> type(
            String name, EntityType.EntityFactory<T> factory, float width, float height) {
        return TYPES.register(
                name,
                () ->
                        EntityType.Builder.of(factory, MobCategory.MISC)
                                .sized(width, height)
                                .fireImmune()
                                .noSummon()
                                .noSave()
                                .clientTrackingRange(6)
                                .updateInterval(1)
                                .build("purified_undead:" + name));
    }

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
        TYPES.register(bus);
        bus.addListener(SpiritWeapons::attributes);
        SpiritSummons.register();
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(HOUND.get(), Wolf.createAttributes().build());
    }

    public static void creative(Consumer<ItemLike> out) {
        for (var e : ITEMS.getEntries()) out.accept(e.get());
    }

    public static int charges(ItemStack stack) {
        if (!(stack.getItem() instanceof SpiritItem || stack.getItem() instanceof FallenArcherItem)
                || !stack.isDamageableItem()) return -1;
        return Math.max(0, stack.getMaxDamage() - stack.getDamageValue());
    }

    public static boolean setCharges(ItemStack stack, int charges) {
        if (charges(stack) < 0 || charges < 0 || charges > stack.getMaxDamage()) return false;
        stack.setDamageValue(stack.getMaxDamage() - charges);
        return true;
    }
}
