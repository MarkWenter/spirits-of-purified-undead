package dev.purifiedundead.respiteupdate.mob;

import dev.purifiedundead.PurifiedUndead;
import dev.purifiedundead.respiteupdate.RespiteUpdateContent;
import dev.purifiedundead.respiteupdate.forest.ForestApi;
import dev.purifiedundead.respiteupdate.forest.ForestConfig;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;
import java.util.function.Supplier;

public final class ForestMobs {
    private static final String MOD = PurifiedUndead.MOD_ID;
    private static final DeferredRegister<EntityType<?>> TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, MOD);
    private static final DeferredRegister<Item> EGGS =
            DeferredRegister.create(Registries.ITEM, MOD);
    public static final Supplier<EntityType<BlightedShroom>> SHROOM =
            TYPES.register(
                    "blighted_shroom",
                    () ->
                            EntityType.Builder.<BlightedShroom>of(
                                            BlightedShroom::new, MobCategory.MONSTER)
                                    .sized(.95F, 1.65F)
                                    .clientTrackingRange(9)
                                    .build(MOD + ":blighted_shroom"));
    public static final Supplier<EntityType<BlightedTreant>> TREANT =
            TYPES.register(
                    "blighted_treant",
                    () ->
                            EntityType.Builder.<BlightedTreant>of(
                                            BlightedTreant::new, MobCategory.MONSTER)
                                    .sized(1.55F, 3.65F)
                                    .clientTrackingRange(10)
                                    .build(MOD + ":blighted_treant"));
    public static final Supplier<EntityType<ShroomOrb>> ORB =
            TYPES.register(
                    "shroom_orb",
                    () ->
                            EntityType.Builder.<ShroomOrb>of(ShroomOrb::new, MobCategory.MISC)
                                    .sized(.32F, .32F)
                                    .clientTrackingRange(8)
                                    .updateInterval(1)
                                    .build(MOD + ":shroom_orb"));
    private static final Supplier<Item> SHROOM_EGG =
            egg("blighted_shroom", SHROOM, 0x891e32, 0xe0c499);
    private static final Supplier<Item> TREANT_EGG =
            egg("blighted_treant", TREANT, 0x454047, 0xbab0a4);

    private ForestMobs() {}

    private static Supplier<Item> egg(
            String name, Supplier<? extends EntityType<? extends Mob>> mob, int shell, int spots) {
        return EGGS.register(
                name + "_spawn_egg",
                () ->
                        new ForgeSpawnEggItem(mob, shell, spots, new Item.Properties()) {
                            @Override
                            public int getColor(int layer) {
                                return layer >= 2 ? 0xffffff : super.getColor(layer);
                            }
                        });
    }

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        EGGS.register(bus);
        bus.addListener(ForestMobs::attributes);
        bus.addListener(ForestMobs::placements);
    }

    public static void creative(Consumer<ItemLike> out) {
        out.accept(SHROOM_EGG.get());
        out.accept(TREANT_EGG.get());
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(SHROOM.get(), BlightedShroom.attributes().build());
        event.put(TREANT.get(), BlightedTreant.attributes().build());
    }

    private static void placements(SpawnPlacementRegisterEvent event) {
        place(event, SHROOM.get());
        place(event, TREANT.get());
    }

    private static <T extends Monster> void place(
            SpawnPlacementRegisterEvent event, EntityType<T> type) {
        event.register(
                type,
                SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (kind, level, reason, pos, random) -> {
                    if (reason != MobSpawnType.NATURAL && reason != MobSpawnType.CHUNK_GENERATION)
                        return Monster.checkMonsterSpawnRules(kind, level, reason, pos, random);
                    if (!ForestConfig.spawns()
                            || !level.getBlockState(pos.below()).is(RespiteUpdateContent.SOIL.get())
                            || !level.getBiome(pos).is(ForestApi.KEY)) return false;
                    return Monster.checkMonsterSpawnRules(kind, level, reason, pos, random);
                },
                SpawnPlacementRegisterEvent.Operation.OR);
    }
}
