package dev.purifiedundead.respiteupdate;

import static dev.purifiedundead.respiteupdate.RespiteUpdateContent.*;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SnowyDirtBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import java.util.LinkedHashMap;
import java.util.Map;

/** Both configured placement and saplings use the same crown, hanging light and soil rules. */
public final class BlightedTreeFeature extends Feature<NoneFeatureConfiguration> {

    public BlightedTreeFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var random = context.random();
        return randomTree(
                context.level(), context.origin(), random, random.nextInt(4) == 0 ? 2 : 1, false);
    }

    public static boolean grow(
            ServerLevel level, BlockPos origin, RandomSource random, boolean large) {
        // Preserve the original single/4x4 entry point for existing callers.
        return growPatch(level, origin, random, large ? 4 : 1);
    }

    static boolean growPatch(ServerLevel level, BlockPos origin, RandomSource random, int width) {
        if (width != 1 && width != 2 && width != 4)
            throw new IllegalArgumentException("planting width " + width);
        return randomTree(level, origin, random, width, true);
    }

    private static boolean randomTree(
            WorldGenLevel level, BlockPos origin, RandomSource random, int width, boolean planted) {
        int chance = dev.purifiedundead.respiteupdate.forest.ForestConfig.lantern();
        return placeTree(
                level,
                origin,
                random,
                width,
                random.nextInt(BlightedTreeShape.COUNT),
                chance > 0 && random.nextInt(chance) == 0,
                planted);
    }

    /** Explicit form selection for sample plots and placement checks. */
    public static boolean placeVariant(
            WorldGenLevel level,
            BlockPos trunk,
            RandomSource random,
            boolean large,
            int variant,
            boolean lantern) {
        return placeTree(level, trunk, random, large ? 2 : 1, variant, lantern, false);
    }

    private static boolean placeTree(
            WorldGenLevel level,
            BlockPos origin,
            RandomSource random,
            int width,
            int variant,
            boolean lantern,
            boolean planted) {
        // Both square plantings grow a 2x2 trunk. Only the 4x4 needs a border removed.
        boolean large = width > 1;
        BlockPos trunk = width == 4 ? origin.offset(1, 0, 1) : origin;
        for (int x = 0; x < width; x++) {
            for (int z = 0; z < width; z++) {
                BlockPos p = origin.offset(x, 0, z);
                if (!available(level, p) || !available(level, p.below())) return false;
                if (planted) {
                    BlockState seedling = level.getBlockState(p);
                    if (!seedling.is(SAPLING.get()) || !seedling.canSurvive(level, p)) return false;
                } else if (!level.getBlockState(p.below()).is(BlockTags.DIRT)) return false;
            }
        }
        var shape = BlightedTreeShape.of(large, variant, lantern);
        var turn = Rotation.getRandom(random);
        Map<BlockPos, BlockState> plan = new LinkedHashMap<>();
        BlockState log = LOG.get().defaultBlockState();
        for (var branch : shape.logs.entrySet()) {
            BlockPos p = shape.world(trunk, branch.getKey(), turn);
            if (!(planted && p.getY() == trunk.getY()) && !free(level, p)) return false;
            // Rotate the grain along with the branch geometry.
            Direction.Axis axis = branch.getValue();
            if (axis != Direction.Axis.Y
                    && (turn == Rotation.CLOCKWISE_90 || turn == Rotation.COUNTERCLOCKWISE_90))
                axis = axis == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
            plan.put(p, log.setValue(RotatedPillarBlock.AXIS, axis));
        }
        if (lantern) {
            for (BlockPos link : shape.chains) {
                BlockPos p = shape.world(trunk, link, turn);
                if (!free(level, p)) return false;
                plan.put(p, Blocks.CHAIN.defaultBlockState());
            }
            BlockPos p = shape.world(trunk, shape.lamp, turn);
            if (!free(level, p)) return false;
            plan.put(p, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        }
        BlockState leaves = LEAVES.get().defaultBlockState();
        for (var leaf : shape.leaves.entrySet()) {
            BlockPos p = shape.world(trunk, leaf.getKey(), turn);
            if (!free(level, p)) return false;
            var old = level.getBlockState(p);
            // Overlapping crowns keep the shorter path to a log.
            if (old.is(BlockTags.LEAVES)
                    && old.hasProperty(LeavesBlock.DISTANCE)
                    && old.getValue(LeavesBlock.DISTANCE) <= leaf.getValue()) continue;
            plan.put(p, leaves.setValue(LeavesBlock.DISTANCE, leaf.getValue()));
        }

        // Prefer direct replacement at the four central positions so the saplings never drop.
        if (planted && width == 4) {
            for (int x = 0; x < width; x++)
                for (int z = 0; z < width; z++) {
                    BlockPos p = origin.offset(x, 0, z);
                    if (!plan.containsKey(p))
                        level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
        }
        for (var entry : plan.entrySet()) {
            level.setBlock(entry.getKey(), entry.getValue(), Block.UPDATE_CLIENTS);
        }
        stainGround(level, trunk, random, large);
        return true;
    }

    private static boolean available(WorldGenLevel level, BlockPos p) {
        return !level.isOutsideBuildHeight(p)
                && level.hasChunkAt(p)
                && level.getWorldBorder().isWithinBounds(p)
                && level.ensureCanWrite(p);
    }

    private static boolean free(WorldGenLevel level, BlockPos p) {
        if (!available(level, p)) return false;
        BlockState state = level.getBlockState(p);
        if (state.isAir()) return true;
        if (state.hasBlockEntity()
                || !state.getFluidState().isEmpty()
                || state.is(BlockTags.SAPLINGS)) return false;
        if (state.is(BlockTags.LEAVES))
            return state.hasProperty(LeavesBlock.PERSISTENT)
                    && !state.getValue(LeavesBlock.PERSISTENT);
        return state.is(BlockTags.REPLACEABLE_BY_TREES);
    }

    // Broken-edged central patch plus small off-centre lobes, following steps in the terrain.
    private static void stainGround(
            WorldGenLevel level, BlockPos base, RandomSource random, boolean large) {
        int span = large ? 1 : 0;
        int radius = large ? 4 : 3;
        int dx = random.nextInt(3) - 1, dz = random.nextInt(3) - 1;
        for (int x = -radius; x <= radius + span; x++) {
            for (int z = -radius; z <= radius + span; z++) {
                double u = x - span * .5, v = z - span * .5;
                double dist = (u - dx * .5) * (u - dx * .5) + (v - dz * .5) * (v - dz * .5);
                boolean root = x >= 0 && z >= 0 && x <= span && z <= span;
                if (!root && dist > 1.6 + random.nextFloat() * (radius * radius - 1.6)) continue;
                for (int y = 0; y >= -2; y--) {
                    BlockPos p = base.offset(x, y, z);
                    if (!available(level, p) || !available(level, p.above())) continue;
                    BlockState ground = level.getBlockState(p);
                    if (!ground.is(Blocks.GRASS_BLOCK)) continue;
                    BlockState cover = level.getBlockState(p.above());
                    if ((root && y == -1)
                            || cover.isAir()
                            || cover.is(BlockTags.REPLACEABLE_BY_TREES)
                            || cover.is(BlockTags.SNOW)) {
                        var soil =
                                SOIL.get()
                                        .defaultBlockState()
                                        .setValue(SnowyDirtBlock.SNOWY, cover.is(BlockTags.SNOW));
                        level.setBlock(p, soil, Block.UPDATE_CLIENTS);
                    }
                    break;
                }
            }
        }
    }
}
