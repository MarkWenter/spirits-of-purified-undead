package dev.purifiedundead.blightedrain.mob;

import dev.purifiedundead.blightedarmaments.BlightedMobSettings;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.*;
import net.minecraft.world.entity.animal.horse.*;
import net.minecraft.world.entity.monster.*;

public final class BlightedMobContent {
    private static final net.minecraftforge.registries.DeferredRegister<EntityType<?>> TYPES =
            net.minecraftforge.registries.DeferredRegister.create(
                    net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES, "purified_undead");
    public static final net.minecraftforge.registries.RegistryObject<EntityType<BlightedZombie>>
            ZOMBIE =
                    TYPES.register(
                            "blighted_zombie",
                            () ->
                                    EntityType.Builder.of(BlightedZombie::new, MobCategory.MONSTER)
                                            .sized(0.6F, 1.95F)
                                            .clientTrackingRange(8)
                                            .build("purified_undead:blighted_zombie"));
    public static final net.minecraftforge.registries.RegistryObject<EntityType<RoyalKnightZombie>>
            ROYAL_KNIGHT =
                    TYPES.register(
                            "royal_knight_zombie",
                            () ->
                                    EntityType.Builder.of(RoyalKnightZombie::new, MobCategory.MONSTER)
                                            .sized(0.6F, 1.95F)
                                            .clientTrackingRange(8)
                                            .build("purified_undead:royal_knight_zombie"));
    public static final net.minecraftforge.registries.RegistryObject<EntityType<BlightedSkeleton>>
            SKELETON =
                    TYPES.register(
                            "blighted_skeleton",
                            () ->
                                    EntityType.Builder.of(
                                                    BlightedSkeleton::new, MobCategory.MONSTER)
                                            .sized(0.6F, 1.99F)
                                            .clientTrackingRange(8)
                                            .build("purified_undead:blighted_skeleton"));
    public static final net.minecraftforge.registries.RegistryObject<EntityType<BlightedDrowned>>
            DROWNED =
                    TYPES.register(
                            "blighted_drowned",
                            () ->
                                    EntityType.Builder.of(BlightedDrowned::new, MobCategory.MONSTER)
                                            .sized(0.6F, 1.95F)
                                            .clientTrackingRange(8)
                                            .build("purified_undead:blighted_drowned"));
    public static final net.minecraftforge.registries.RegistryObject<EntityType<BlightedHusk>>
            HUSK =
                    TYPES.register(
                            "blighted_husk",
                            () ->
                                    EntityType.Builder.of(BlightedHusk::new, MobCategory.MONSTER)
                                            .sized(0.6F, 1.95F)
                                            .clientTrackingRange(8)
                                            .build("purified_undead:blighted_husk"));
    public static final net.minecraftforge.registries.RegistryObject<EntityType<BlightedStray>>
            STRAY =
                    TYPES.register(
                            "blighted_stray",
                            () ->
                                    EntityType.Builder.of(BlightedStray::new, MobCategory.MONSTER)
                                            .sized(0.6F, 1.99F)
                                            .clientTrackingRange(8)
                                            .build("purified_undead:blighted_stray"));
    public static final net.minecraftforge.registries.RegistryObject<EntityType<BlightedVillager>>
            VILLAGER =
                    TYPES.register(
                            "blighted_villager",
                            () ->
                                    EntityType.Builder.of(
                                                    BlightedVillager::new, MobCategory.MONSTER)
                                            .sized(0.6F, 1.95F)
                                            .clientTrackingRange(8)
                                            .build("purified_undead:blighted_villager"));
    public static final net.minecraftforge.registries.RegistryObject<EntityType<BlightedPillager>>
            PILLAGER =
                    TYPES.register(
                            "blighted_pillager",
                            () ->
                                    EntityType.Builder.of(
                                                    BlightedPillager::new, MobCategory.MONSTER)
                                            .sized(0.6F, 1.95F)
                                            .clientTrackingRange(8)
                                            .build("purified_undead:blighted_pillager"));
    public static final net.minecraftforge.registries.RegistryObject<EntityType<BlightedVindicator>>
            VINDICATOR =
                    TYPES.register(
                            "blighted_vindicator",
                            () ->
                                    EntityType.Builder.of(
                                                    BlightedVindicator::new, MobCategory.MONSTER)
                                            .sized(0.6F, 1.95F)
                                            .clientTrackingRange(8)
                                            .build("purified_undead:blighted_vindicator"));
    public static final net.minecraftforge.registries.RegistryObject<EntityType<BlightedWitch>>
            WITCH =
                    TYPES.register(
                            "blighted_witch",
                            () ->
                                    EntityType.Builder.of(BlightedWitch::new, MobCategory.MONSTER)
                                            .sized(0.6F, 1.95F)
                                            .clientTrackingRange(8)
                                            .build("purified_undead:blighted_witch"));
    public static final net.minecraftforge.registries.RegistryObject<EntityType<BlightedPig>> PIG =
            TYPES.register(
                    "blighted_pig",
                    () ->
                            EntityType.Builder.of(BlightedPig::new, MobCategory.CREATURE)
                                    .sized(0.9F, 0.9F)
                                    .clientTrackingRange(8)
                                    .build("purified_undead:blighted_pig"));
    public static final net.minecraftforge.registries.RegistryObject<EntityType<BlightedCow>> COW =
            TYPES.register(
                    "blighted_cow",
                    () ->
                            EntityType.Builder.of(BlightedCow::new, MobCategory.CREATURE)
                                    .sized(0.9F, 1.4F)
                                    .clientTrackingRange(8)
                                    .build("purified_undead:blighted_cow"));
    public static final net.minecraftforge.registries.RegistryObject<EntityType<BlightedSheep>>
            SHEEP =
                    TYPES.register(
                            "blighted_sheep",
                            () ->
                                    EntityType.Builder.of(BlightedSheep::new, MobCategory.CREATURE)
                                            .sized(0.9F, 1.3F)
                                            .clientTrackingRange(8)
                                            .build("purified_undead:blighted_sheep"));
    public static final net.minecraftforge.registries.RegistryObject<EntityType<BlightedChicken>>
            CHICKEN =
                    TYPES.register(
                            "blighted_chicken",
                            () ->
                                    EntityType.Builder.of(
                                                    BlightedChicken::new, MobCategory.CREATURE)
                                            .sized(0.4F, 0.7F)
                                            .clientTrackingRange(8)
                                            .build("purified_undead:blighted_chicken"));
    public static final net.minecraftforge.registries.RegistryObject<EntityType<BlightedHorse>>
            HORSE =
                    TYPES.register(
                            "blighted_horse",
                            () ->
                                    EntityType.Builder.of(BlightedHorse::new, MobCategory.CREATURE)
                                            .sized(1.3964844F, 1.6F)
                                            .clientTrackingRange(8)
                                            .build("purified_undead:blighted_horse"));
    public static final net.minecraftforge.registries.RegistryObject<EntityType<BlightedDonkey>>
            DONKEY =
                    TYPES.register(
                            "blighted_donkey",
                            () ->
                                    EntityType.Builder.of(BlightedDonkey::new, MobCategory.CREATURE)
                                            .sized(1.3964844F, 1.5F)
                                            .clientTrackingRange(8)
                                            .build("purified_undead:blighted_donkey"));

    public static final net.minecraftforge.registries.RegistryObject<EntityType<BlightedSpider>>
            SPIDER =
                    TYPES.register(
                            "blighted_spider",
                            () ->
                                    EntityType.Builder.of(BlightedSpider::new, MobCategory.MONSTER)
                                            .sized(1.4F, .9F)
                                            .clientTrackingRange(8)
                                            .build("purified_undead:blighted_spider"));

    public static void register(net.minecraftforge.eventbus.api.IEventBus bus) {
        TYPES.register(bus);
        bus.addListener(BlightedMobContent::attributes);
    }

    private static void attributes(net.minecraftforge.event.entity.EntityAttributeCreationEvent e) {
        e.put(ROYAL_KNIGHT.get(), Zombie.createAttributes()
                .add(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH,
                        dev.purifiedundead.blightedarmaments.RoyalKnightSettings.HEALTH)
                .add(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE,
                        dev.purifiedundead.blightedarmaments.RoyalKnightSettings.DAMAGE)
                .add(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED, .161)
                .build());
        e.put(
                ZOMBIE.get(),
                Zombie.createAttributes()
                        .add(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH,
                                BlightedMobSettings.of(ZOMBIE.get()).maxHealth())
                        .add(
                                net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED,
                                0.161)
                        .build());
        e.put(
                SKELETON.get(),
                AbstractSkeleton.createAttributes()
                        .add(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH,
                                BlightedMobSettings.of(SKELETON.get()).maxHealth())
                        .add(
                                net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED,
                                0.175)
                        .build());
        e.put(
                DROWNED.get(),
                Zombie.createAttributes()
                        .add(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH,
                                BlightedMobSettings.of(DROWNED.get()).maxHealth())
                        .add(
                                net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED,
                                0.161)
                        .build());
        e.put(
                HUSK.get(),
                Zombie.createAttributes()
                        .add(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH,
                                BlightedMobSettings.of(HUSK.get()).maxHealth())
                        .add(
                                net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED,
                                0.161)
                        .build());
        e.put(
                STRAY.get(),
                AbstractSkeleton.createAttributes()
                        .add(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH,
                                BlightedMobSettings.of(STRAY.get()).maxHealth())
                        .add(
                                net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED,
                                0.175)
                        .build());
        e.put(
                VILLAGER.get(),
                Zombie.createAttributes()
                        .add(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH,
                                BlightedMobSettings.of(VILLAGER.get()).maxHealth())
                        .add(
                                net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED,
                                0.25)
                        .build());
        e.put(
                PILLAGER.get(),
                Pillager.createAttributes()
                        .add(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE, 3.0)
                        .add(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH,
                                BlightedMobSettings.of(PILLAGER.get()).maxHealth())
                        .build());
        e.put(
                VINDICATOR.get(),
                Vindicator.createAttributes()
                        .add(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH,
                                BlightedMobSettings.of(VINDICATOR.get()).maxHealth())
                        .build());
        e.put(
                WITCH.get(),
                Witch.createAttributes()
                        .add(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH,
                                BlightedMobSettings.of(WITCH.get()).maxHealth())
                        .build());
        e.put(
                PIG.get(),
                Pig.createAttributes()
                        .add(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH,
                                BlightedMobSettings.of(PIG.get()).maxHealth())
                        .build());
        e.put(
                COW.get(),
                Cow.createAttributes()
                        .add(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH,
                                BlightedMobSettings.of(COW.get()).maxHealth())
                        .build());
        e.put(
                SHEEP.get(),
                Sheep.createAttributes()
                        .add(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH,
                                BlightedMobSettings.of(SHEEP.get()).maxHealth())
                        .build());
        e.put(
                CHICKEN.get(),
                Chicken.createAttributes()
                        .add(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH,
                                BlightedMobSettings.of(CHICKEN.get()).maxHealth())
                        .build());
        e.put(
                HORSE.get(),
                AbstractHorse.createBaseHorseAttributes()
                        .add(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH,
                                BlightedMobSettings.of(HORSE.get()).maxHealth())
                        .build());
        e.put(
                DONKEY.get(),
                AbstractChestedHorse.createBaseChestedHorseAttributes()
                        .add(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH,
                                BlightedMobSettings.of(DONKEY.get()).maxHealth())
                        .build());
        e.put(
                SPIDER.get(),
                Spider.createAttributes()
                        .add(
                                net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED,
                                .24)
                        .add(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH,
                                BlightedMobSettings.of(SPIDER.get()).maxHealth())
                        .build());
    }

    private BlightedMobContent() {}
}
