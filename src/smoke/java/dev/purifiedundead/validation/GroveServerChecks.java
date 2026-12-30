package dev.purifiedundead.validation;

import dev.purifiedundead.respiteupdate.RespiteUpdateContent;
import dev.purifiedundead.respiteupdate.forest.ForestApi;
import dev.purifiedundead.respiteupdate.mob.ForestMobs;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

import java.util.ArrayList;
import java.util.Collections;

@EventBusSubscriber(modid = "purified_undead")
public final class GroveServerChecks {
    private static final BlockPos FOREST = new BlockPos(8, -60, 8);
    private static final BlockPos PLAINS = new BlockPos(24, -60, 8);
    private static ServerLevel pending;
    private static int ticks;

    private GroveServerChecks() {}

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError("Grove: " + message);
    }

    @SubscribeEvent
    public static void start(ServerStartedEvent event) {
        if (!Boolean.getBoolean("purified_undead.groveServer")) return;
        var server = event.getServer();
        var level = server.overworld();
        try {
            check(
                    server.isDedicatedServer()
                            && level.getChunkSource().getGenerator() instanceof FlatLevelSource,
                    "isolated flat test world required");
            check(level.getDifficulty() != Difficulty.PEACEFUL, "peaceful test world");
            preload(level, FOREST);
            preload(level, PLAINS);
            level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
            var source = server.createCommandSourceStack().withLevel(level).withPermission(2);
            server.getCommands()
                    .getDispatcher()
                    .execute("fillbiome 0 -64 0 15 -45 15 purified_undead:blighted_forest", source);
            check(
                    level.getBiome(FOREST).is(ForestApi.KEY)
                            && level.getBiome(PLAINS).is(Biomes.PLAINS),
                    "biome controls");
            chamber(level, FOREST);
            chamber(level, PLAINS);
            ticks = 0;
            pending = level;
        } catch (Throwable failure) {
            stop(level, failure);
        }
    }

    private static void chamber(ServerLevel level, BlockPos center) {
        // Seal in both a valid soil spot and an unmodified grass spot.
        for (int dx = -4; dx <= 4; dx++)
            for (int dz = -4; dz <= 4; dz++)
                for (int dy = 0; dy <= 5; dy++) {
                    if (Math.abs(dx) == 4 || Math.abs(dz) == 4 || dy == 5)
                        level.setBlock(
                                center.offset(dx, dy, dz), Blocks.STONE.defaultBlockState(), 2);
                }
        level.setBlock(center.below(), RespiteUpdateContent.SOIL.get().defaultBlockState(), 2);
    }

    private static BlockPos preload(ServerLevel level, BlockPos pos) {
        for (int x = -1; x <= 1; x++)
            for (int z = -1; z <= 1; z++)
                level.getChunk((pos.getX() >> 4) + x, (pos.getZ() >> 4) + z);
        check(
                level.getBlockState(pos.below()).is(Blocks.GRASS_BLOCK) && level.isEmptyBlock(pos),
                "flat test ground " + pos);
        return pos;
    }

    private static boolean dark(ServerLevel level, BlockPos pos) {
        return level.getBrightness(LightLayer.SKY, pos) == 0
                && level.getBrightness(LightLayer.BLOCK, pos) == 0;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var level = pending;
        if (level == null) return;
        try {
            check(++ticks < 200, "dark chambers failed to update");
            if (!dark(level, FOREST) || !dark(level, FOREST.east()) || !dark(level, PLAINS)) return;
            verify(level, ForestMobs.SHROOM.get(), 36, 2);
            verify(level, ForestMobs.TREANT.get(), 24, 1);
            var oak = ForestMobs.TREANT.get().create(level);
            check(oak != null, "treant instance");
            oak.moveTo(FOREST.getX() + .5, FOREST.getY(), FOREST.getZ() + .5, 0, 0);
            check(oak.getBbHeight() == 3.65F && oak.getBbWidth() == 1.55F, "treant size");
            var canopy = RespiteUpdateContent.LEAVES.get().defaultBlockState();
            level.setBlock(FOREST.above(4), canopy, 2);
            check(level.noCollision(oak), "four blocks of headroom");
            level.setBlock(FOREST.above(3), canopy, 2);
            check(!level.noCollision(oak), "low branches block a tall treant");
            level.removeBlock(FOREST.above(3), false);
            level.removeBlock(FOREST.above(4), false);
            System.out.println("TREANT_CLEARANCE_OK 1.55 x 3.65");
            System.out.println("GROVE_SPAWNS_OK forest, plains, ground, eggs and creative entries");
            ShroomChecks.run(level, preload(level, new BlockPos(-24, -60, 40)));
            TreantChecks.run(level, preload(level, new BlockPos(24, -60, 40)));
            ForestLootChecks.run(level, preload(level, new BlockPos(8, -60, -24)));
            System.out.println("GROVE_SERVER_OK");
            stop(level, null);
        } catch (Throwable failure) {
            stop(level, failure);
        }
    }

    private static void verify(ServerLevel level, EntityType<?> type, int weight, int largest) {
        var rows =
                level
                        .getBiome(FOREST)
                        .value()
                        .getMobSettings()
                        .getMobs(MobCategory.MONSTER)
                        .unwrap()
                        .stream()
                        .filter(row -> row.type == type)
                        .toList();
        check(
                rows.size() == 1
                        && rows.get(0).getWeight().asInt() == weight
                        && rows.get(0).minCount == 1
                        && rows.get(0).maxCount == largest,
                "spawn row " + type);
        check(
                level
                        .getBiome(PLAINS)
                        .value()
                        .getMobSettings()
                        .getMobs(MobCategory.MONSTER)
                        .unwrap()
                        .stream()
                        .noneMatch(row -> row.type == type),
                "in plains " + type);
        check(
                SpawnPlacements.getPlacementType(type)
                        == SpawnPlacements.getPlacementType(EntityType.ZOMBIE),
                "ground placement " + type);
        check(
                level.getBlockState(FOREST.east().below()).is(Blocks.GRASS_BLOCK),
                "wrong soil control");
        for (var reason :
                new MobSpawnType[] {MobSpawnType.NATURAL, MobSpawnType.CHUNK_GENERATION}) {
            check(
                    SpawnPlacements.checkSpawnRules(
                            type, level, reason, FOREST, RandomSource.create(761)),
                    "forest spawn rejected " + type);
            check(
                    !SpawnPlacements.checkSpawnRules(
                            type, level, reason, FOREST.east(), RandomSource.create(761)),
                    "ordinary grass accepted " + type);
            check(
                    !SpawnPlacements.checkSpawnRules(
                            type, level, reason, PLAINS, RandomSource.create(761)),
                    "outside forest accepted " + type);
        }
        var id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        Item egg =
                BuiltInRegistries.ITEM
                        .getOptional(
                                ResourceLocation.fromNamespaceAndPath(
                                        id.getNamespace(), id.getPath() + "_spawn_egg"))
                        .orElseThrow();
        check(egg instanceof SpawnEggItem spawn && spawn.getType(null) == type, "wrong egg " + id);
        var tab = new ArrayList<Item>();
        RespiteUpdateContent.creative(value -> tab.add(value.asItem()));
        check(Collections.frequency(tab, egg) == 1, "creative entry " + id);
    }

    private static void stop(ServerLevel level, Throwable error) {
        pending = null;
        if (error != null) {
            System.err.println("GROVE_SERVER_FAILED");
            error.printStackTrace();
        }
        level.getServer().halt(false);
    }
}
