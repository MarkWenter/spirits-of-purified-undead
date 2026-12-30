package dev.purifiedundead.validation;

import dev.purifiedundead.blightedrain.mob.BlightedMobContent;
import dev.purifiedundead.respiteupdate.RespiteUpdateContent;
import dev.purifiedundead.respiteupdate.forest.ForestApi;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(modid = "purified_undead")
public final class ForestServerChecks {
    private ForestServerChecks() {}

    private static void check(boolean ok, String detail) {
        if (!ok) throw new AssertionError("Forest: " + detail);
    }

    @SubscribeEvent
    public static void test(ServerStartedEvent event) {
        if (!Boolean.getBoolean("purified_undead.forestServer")) return;
        var server = event.getServer();
        try {
            check(server.isDedicatedServer(), "dedicated development server required");
            check(
                    server
                            .getLevel(net.minecraft.world.level.Level.NETHER)
                            .getChunkSource()
                            .getGenerator()
                            .getBiomeSource()
                            .possibleBiomes()
                            .stream()
                            .noneMatch(h -> h.is(ForestApi.KEY)),
                    "overworld only");
            var level = server.overworld();
            var center = survey(level);
            var point = terrain(level, center);
            System.out.println("FOREST_POINT " + point.getX() + " " + point.getZ());
            spawn(level, point);
            ForestRainChecks.run(level, point);
            System.out.println("FOREST_SERVER_OK");
        } catch (Throwable error) {
            System.err.println("FOREST_SERVER_FAILED");
            error.printStackTrace();
        } finally {
            server.halt(false);
        }
    }

    private static BlockPos survey(ServerLevel level) {
        var manager = level.getChunkSource();
        var source = manager.getGenerator().getBiomeSource();
        var sampler = manager.randomState().sampler();
        var forest =
                source.possibleBiomes().stream()
                        .filter(h -> h.is(ForestApi.KEY))
                        .findFirst()
                        .orElseThrow();
        check(forest.is(BiomeTags.IS_FOREST) && forest.is(BiomeTags.IS_OVERWORLD), "forest tags");
        int spawnRows = 0;
        for (var cat : MobCategory.values()) {
            for (var entry : forest.value().getMobSettings().getMobs(cat).unwrap()) {
                var key = BuiltInRegistries.ENTITY_TYPE.getKey(entry.type);
                check(!key.getNamespace().equals("minecraft"), "vanilla row " + key);
                if (key.getNamespace().equals("purified_undead")) spawnRows++;
            }
        }
        check(spawnRows >= 11, "missing variant spawn rows");
        var monsters = forest.value().getMobSettings().getMobs(MobCategory.MONSTER).unwrap();
        for (var type : java.util.List.of(
                dev.purifiedundead.respiteupdate.mob.ForestMobs.SHROOM.get(),
                dev.purifiedundead.respiteupdate.mob.ForestMobs.TREANT.get())) {
            check(monsters.stream().filter(row -> row.type == type).count() == 1,
                    "missing or duplicate forest monster " + type);
        }
        check(
                !ForestApi.canSpawn("minecraft:creeper") && ForestApi.canSpawn("minecraft:cow"),
                "mapping");

        BlockPos center = null;
        long best = Long.MAX_VALUE;
        int count = 0, dark = 0, total = 0, inside = 0;
        for (int x = -12288; x < 12288; x += 96)
            for (int z = -12288; z < 12288; z += 96) {
                total++;
                var h = source.getNoiseBiome(x >> 2, 16, z >> 2, sampler);
                if (h.is(Biomes.DARK_FOREST)) dark++;
                if (!h.is(ForestApi.KEY)) continue;
                count++;
                boolean good = true;
                for (int dx = -12; dx <= 12 && good; dx += 12)
                    for (int dz = -12; dz <= 12 && good; dz += 12)
                        good =
                                source.getNoiseBiome((x >> 2) + dx, 16, (z >> 2) + dz, sampler)
                                        .is(ForestApi.KEY);
                if (!good) continue;
                inside++;
                long dist = (long) x * x + (long) z * z;
                if (dist < best) {
                    best = dist;
                    center = new BlockPos(x, 64, z);
                }
            }
        System.out.println(
                "FOREST_SAMPLE total="
                        + total
                        + " forest="
                        + count
                        + " dark="
                        + dark
                        + " interior="
                        + inside
                        + " spawnRows="
                        + spawnRows
                        + " center="
                        + center);
        check(center != null && dark > 0, "no continuous forest");
        return center;
    }

    private static void spawn(ServerLevel level, BlockPos point) {
        var cow = BlightedMobContent.COW.get();
        check(
                SpawnPlacements.checkSpawnRules(
                        cow, level, MobSpawnType.NATURAL, point, level.random),
                "ashen soil spawn");
        check(
                !SpawnPlacements.checkSpawnRules(
                        cow, level, MobSpawnType.NATURAL, point.above(3), level.random),
                "mid-air cow");
        check(
                SpawnPlacements.getPlacementType(cow)
                        == SpawnPlacements.getPlacementType(EntityType.COW),
                "cow placement");
        check(
                SpawnPlacements.getPlacementType(BlightedMobContent.DROWNED.get())
                        == SpawnPlacements.getPlacementType(EntityType.DROWNED),
                "drowned placement");
        check(level.getBiome(point).is(BiomeTags.MORE_FREQUENT_DROWNED_SPAWNS), "drowned pools");
        var bounds = new net.minecraft.world.phys.AABB(point).inflate(2.0);
        var existing = level.getEntities(cow, bounds, entity -> true);
        for (var type : java.util.List.of(EntityType.COW, EntityType.CREEPER)) {
            var vanilla = type.create(level);
            vanilla.moveTo(point, 0F, 0F);
            net.minecraftforge.event.ForgeEventFactory.onFinalizeSpawn(
                    vanilla,
                    level,
                    level.getCurrentDifficultyAt(point),
                    MobSpawnType.NATURAL,
                    null,
                    null);
            check(vanilla.isSpawnCancelled(), "vanilla natural spawn " + type);
            var variants = level.getEntities(cow, bounds, entity -> !existing.contains(entity));
            check(variants.size() == (type == EntityType.COW ? 1 : 0), "bad variant count " + type);
            variants.forEach(entity -> entity.discard());
        }
        var egg = EntityType.CREEPER.create(level);
        egg.moveTo(point, 0F, 0F);
        net.minecraftforge.event.ForgeEventFactory.onFinalizeSpawn(
                egg,
                level,
                level.getCurrentDifficultyAt(point),
                MobSpawnType.SPAWN_EGG,
                null,
                null);
        check(!egg.isSpawnCancelled(), "egg affected");
        System.out.println("FOREST_SPAWNS_OK");
    }

    private static BlockPos terrain(ServerLevel level, BlockPos center) {
        int water = 0, soil = 0, trees = 0, leaves = 0, plants = 0, deep = 0, open = 0;
        BlockPos point = null;
        for (int a = -2; a <= 2; a++)
            for (int b = -2; b <= 2; b++) {
                var chunk = level.getChunk((center.getX() >> 4) + a, (center.getZ() >> 4) + b);
                for (int i = 0; i < 256; i++) {
                    var column = chunk.getPos().getBlockAt(i & 15, 0, i >> 4);
                    var ground = level.getHeightmapPos(Heightmap.Types.OCEAN_FLOOR, column).below();
                    var top = level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE, column).below();
                    if (!level.getBiome(top).is(ForestApi.KEY)) continue;
                    if (level.getBlockState(top).is(Blocks.WATER)) {
                        water++;
                        if (top.getY() - ground.getY() == 2) deep++;
                        continue;
                    }
                    if (level.getBlockState(top).is(RespiteUpdateContent.LEAVES.get())) leaves++;
                    for (int j = 0; j <= 18; j++) {
                        var p = top.below(j);
                        if (!level.getBlockState(p).is(RespiteUpdateContent.SOIL.get())) continue;
                        soil++;
                        var plant = level.getBlockState(p.above());
                        if (plant.is(RespiteUpdateContent.LOG.get())) trees++;
                        if (plant.is(RespiteUpdateContent.GRASS.get())
                                || plant.is(RespiteUpdateContent.TALL_GRASS.get())
                                || plant.is(RespiteUpdateContent.MUSHROOM.get())) plants++;
                        if (level.canSeeSky(p.above())) {
                            open++;
                            if (point == null || p.distSqr(center) < point.distSqr(center))
                                point = p.above();
                        }
                        break;
                    }
                }
            }
        System.out.println(
                "FOREST_TERRAIN water="
                        + water
                        + " twoDeep="
                        + deep
                        + " soil="
                        + soil
                        + " trunkBlocks="
                        + trees
                        + " crownColumns="
                        + leaves
                        + " plants="
                        + plants
                        + " open="
                        + open);
        check(
                soil > 100 && water > 0 && trees > 0 && leaves > 0 && plants > 0 && point != null,
                "terrain");
        return point;
    }
}
