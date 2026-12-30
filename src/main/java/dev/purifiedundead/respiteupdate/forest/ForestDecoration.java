package dev.purifiedundead.respiteupdate.forest;

import dev.purifiedundead.church.WhiteChurch;
import dev.purifiedundead.respiteupdate.RespiteUpdateContent;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

/**
 * Two biome-owned decoration passes. Shallow pools follow local terrain instead of opening a global
 * water plane. No generator settings or surface rules are replaced.
 */
final class ForestDecoration extends Feature<NoneFeatureConfiguration> {
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private final boolean ground;

    ForestDecoration(boolean ground) {
        super(NoneFeatureConfiguration.CODEC);
        this.ground = ground;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        var level = ctx.level();
        if (level.getLevel().dimension() != net.minecraft.world.level.Level.OVERWORLD) return false;
        var chunk = new ChunkPos(ctx.origin());
        // The church is placed later in TOP_LAYER_MODIFICATION. Read its references
        // before touching the foundation, including a buffer for overhanging crowns.
        var current =
                level.getChunk(
                        chunk.x,
                        chunk.z,
                        net.minecraft.world.level.chunk.ChunkStatus.STRUCTURE_REFERENCES,
                        false);
        if (current == null) return false;
        for (var entry : current.getAllReferences().entrySet()) {
            if (!(entry.getKey() instanceof WhiteChurch)) continue;
            for (long start : entry.getValue()) {
                var center = new ChunkPos(start);
                int x = Math.abs(center.getMiddleBlockX() - chunk.getMiddleBlockX());
                int z = Math.abs(center.getMiddleBlockZ() - chunk.getMiddleBlockZ());
                if (Math.max(x, z) <= 64 && Math.min(x, z) <= 52) return false;
            }
        }
        return ground
                ? floor(level, chunk)
                : grow(level, chunk, ctx.random(), ctx.chunkGenerator());
    }

    private static boolean floor(WorldGenLevel level, ChunkPos chunk) {
        var field = new SimplexNoise(RandomSource.create(level.getSeed() ^ 0x45736c61796572L));
        int wet = ForestConfig.water();
        BlockState soil = RespiteUpdateContent.SOIL.get().defaultBlockState();
        boolean placed = false;
        // At most one exposed soil block per column. Never load other chunks, excavate
        // slopes, or write into another biome. The same coordinates meet across seams.
        for (int i = 0; i < 256; i++) {
            int x = chunk.getMinBlockX() + (i & 15);
            int z = chunk.getMinBlockZ() + (i >> 4);
            int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
            if (y <= level.getMinBuildHeight() + 2 || y + 1 >= level.getMaxBuildHeight()) continue;
            var p = new BlockPos(x, y, z);
            BlockState old = level.getBlockState(p);
            if (!soilSurface(old) || !level.getBiome(p).is(ForestApi.KEY)) continue;
            double mask =
                    field.getValue((x + field.xo) / 18.0, (z + field.zo) / 18.0)
                            + .22 * field.getValue(x / 6.0, z / 6.0);
            // Flat land receives most of the water. Keep the surrounding banks solid.
            double threshold = .78 - wet * .021;
            if (wet > 0 && mask > threshold && sealed(level, p)) {
                if (mask > threshold + .37
                        && soilSurface(level.getBlockState(p.below()))
                        && sealed(level, p.below())) {
                    level.setBlock(p.below(), Blocks.WATER.defaultBlockState(), FLAGS);
                }
                level.setBlock(p, Blocks.WATER.defaultBlockState(), FLAGS);
            } else {
                level.setBlock(p, soil, FLAGS);
            }
            placed = true;
        }
        return placed;
    }

    private static boolean soilSurface(BlockState state) {
        return state.is(Blocks.GRASS_BLOCK)
                || state.is(Blocks.DIRT)
                || state.is(Blocks.COARSE_DIRT)
                || state.is(Blocks.PODZOL)
                || state.is(Blocks.ROOTED_DIRT);
    }

    private static boolean sealed(WorldGenLevel level, BlockPos p) {
        BlockPos below = p.below();
        if (!level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) return false;
        for (Direction face : Direction.Plane.HORIZONTAL) {
            BlockPos side = p.relative(face);
            if (!level.hasChunkAt(side)) return false;
            var state = level.getBlockState(side);
            if (!state.is(Blocks.WATER) && !state.isFaceSturdy(level, side, face.getOpposite()))
                return false;
        }
        return true;
    }

    private static boolean grow(
            WorldGenLevel level,
            ChunkPos chunk,
            RandomSource random,
            net.minecraft.world.level.chunk.ChunkGenerator generator) {
        // A second, broader field keeps adjoining open glades available for rainfall.
        var tree =
                level.registryAccess()
                        .registryOrThrow(Registries.CONFIGURED_FEATURE)
                        .get(
                                ResourceLocation.fromNamespaceAndPath(
                                        "purified_undead", "blighted_tree"));
        var clearings = new SimplexNoise(RandomSource.create(level.getSeed() ^ 0x70617468776179L));
        int trees = ForestConfig.trees(), plants = ForestConfig.plants();
        boolean placed = false;
        for (int i = 0; i < trees + plants; i++) {
            int x = chunk.getMinBlockX() + random.nextInt(16),
                    z = chunk.getMinBlockZ() + random.nextInt(16);
            if (i < trees
                    && clearings.getValue((x + clearings.xo) / 52.0, (z + clearings.zo) / 52.0)
                            > .28) continue;
            int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
            BlockPos p = new BlockPos(x, y, z);
            if (!level.getBlockState(p.below()).is(RespiteUpdateContent.SOIL.get())
                    || !level.isEmptyBlock(p)
                    || !level.getBiome(p).is(ForestApi.KEY)) continue;
            if (i < trees) {
                if (tree != null) placed |= tree.place(level, generator, random, p);
            } else {
                int draw = random.nextInt(20);
                var plant =
                        (draw < 2
                                        ? RespiteUpdateContent.MUSHROOM
                                        : draw < 5
                                                ? RespiteUpdateContent.TALL_GRASS
                                                : RespiteUpdateContent.GRASS)
                                .get()
                                .defaultBlockState();
                if (!plant.canSurvive(level, p)) continue;
                if (plant.getBlock() instanceof DoublePlantBlock) {
                    if (level.isOutsideBuildHeight(p.above()) || !level.isEmptyBlock(p.above()))
                        continue;
                    DoublePlantBlock.placeAt(level, plant, p, FLAGS);
                } else level.setBlock(p, plant, FLAGS);
                placed = true;
            }
        }
        return placed;
    }
}
