package dev.purifiedundead.validation;

import static dev.purifiedundead.validation.RespiteWoodChecks.*;

import dev.purifiedundead.respiteupdate.BlightedTreeFeature;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SaplingBlock;

/** Isolated cross-chunk plot above the rest of the wood tests. */
final class RespiteWoodForestChecks {
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    static void run(ServerLevel level) {
        BlockPos root = new BlockPos(15, 130, 15);
        for (int x : new int[]{-8, 8}) {
            for (int z : new int[]{-8, 8}) level.getChunkAt(root.offset(x, 0, z));
        }
        reset(level, root);
        checkGrowing(level, root);
        checkTwoByTwo(level, root);
        reset(level, root);
        var configured = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE)
                .getOptional(id("blighted_tree")).orElseThrow();
        check(configured.place(level, level.getChunkSource().getGenerator(), RandomSource.create(13), root),
                "configured tree placement");
        check(level.getBlockState(root).is(block("blighted_log")), "configured tree trunk");
        // Seeds exercise all quarter-turns of Rotation.getRandom without changing the shape.
        for (long seed : new long[]{4096, 6144, 0, 256}) {
            for (boolean large : List.of(false, true)) {
                for (boolean lit : List.of(false, true)) {
                    Set<Set<BlockPos>> shapes = new HashSet<>();
                    for (int i = 0; i < 9; i++) {
                        reset(level, root);
                        String name = (large ? "large" : "single") + " variant " + i + " seed " + seed;
                        check(BlightedTreeFeature.placeVariant(level, root, RandomSource.create(seed),
                                large, i, lit), "placement " + name);
                        check(shapes.add(inspect(level, root, large, lit, name)), "duplicate canopy " + name);
                    }
                }
            }
        }
        System.out.println("RESPITE_WOOD_TREES_OK configured=1 variants=18 rotations=4 lit/unlit=144");
    }

    private static void reset(ServerLevel level, BlockPos root) {
        for (var p : BlockPos.betweenClosed(root.offset(-8, -1, -8), root.offset(8, 13, 8))) {
            Block target = p.getY() < root.getY() ? Blocks.GRASS_BLOCK : Blocks.AIR;
            if (!level.getBlockState(p).is(target)) level.setBlock(p, target.defaultBlockState(), FLAGS);
        }
    }

    private static void checkGrowing(ServerLevel level, BlockPos root) {
        var sprout = block("blighted_sapling").defaultBlockState();
        var soil = block("ashen_soil");
        check(soil.defaultBlockState().is(BlockTags.DIRT) && sprout.is(BlockTags.SAPLINGS), "forest tags");
        for (Block ground : List.of(Blocks.DIRT, Blocks.GRASS_BLOCK, soil)) {
            level.setBlockAndUpdate(root.below(), ground.defaultBlockState());
            check(sprout.canSurvive(level, root), "sapling support " + ground);
        }
        check(Blocks.OAK_SAPLING.defaultBlockState().canSurvive(level, root), "oak on ashen soil");
        check(block("blighted_grass").defaultBlockState().canSurvive(level, root), "grass on ashen soil");
        level.setBlockAndUpdate(root, sprout);
        growWithMeal(level, root);
        check(level.getBlockState(root).is(block("blighted_log")), "single sapling root");
        check(!level.getBlockState(root.east()).is(block("blighted_log")), "single sapling width");
        reset(level, root);

        var nw = root.offset(-1, 0, -1);
        var se = nw.offset(3, 0, 3);
        for (var p : BlockPos.betweenClosed(nw, se)) level.setBlockAndUpdate(p, sprout);
        level.setBlockAndUpdate(root.above(), Blocks.STONE.defaultBlockState());
        var plant = (BonemealableBlock) sprout.getBlock();
        plant.performBonemeal(level, level.random, se, level.getBlockState(se));
        check(level.getBlockState(se).getValue(SaplingBlock.STAGE) == 1, "first growth stage");
        plant.performBonemeal(level, level.random, se, level.getBlockState(se));
        for (var p : BlockPos.betweenClosed(nw, se)) {
            check(level.getBlockState(p).is(sprout.getBlock()), "lost blocked sapling " + p);
        }
        check(level.getBlockState(root.above()).is(Blocks.STONE), "obstruction overwritten");
        check(countSoil(level, root) == 0, "soil converted before growth");
        level.removeBlock(root.above(), false);
        growWithMeal(level, se);
        for (var p : BlockPos.betweenClosed(nw, se)) {
            check(!level.getBlockState(p).is(sprout.getBlock()), "unconsumed sapling " + p);
        }
        for (var p : BlockPos.betweenClosed(root, root.offset(1, 0, 1))) {
            check(level.getBlockState(p).is(block("blighted_log")), "unfilled large trunk " + p);
        }
        int converted = countSoil(level, root);
        check(converted > 0 && converted < 17 * 17 - 4, "soil conversion " + converted);
        System.out.println("RESPITE_WOOD_GROWTH_OK single, 4x4, obstruction, transformed=" + converted);
    }

    private static void checkTwoByTwo(ServerLevel level, BlockPos root) {
        var sprout = block("blighted_sapling").defaultBlockState();
        var log = block("blighted_log");
        var corner = root.offset(1, 0, 1);
        int successes = 0;
        // The 2x2 footprint straddles four chunks. Mix stages so readiness only
        // depends on the sapling that receives bone meal, as in vanilla.
        for (var trigger : BlockPos.betweenClosed(root, corner)) {
            reset(level, root);
            for (var p : BlockPos.betweenClosed(root, corner)) {
                level.setBlockAndUpdate(p, sprout.setValue(SaplingBlock.STAGE, p.equals(trigger) ? 0 : 1));
            }
            growWithMeal(level, trigger.immutable());
            int roots = 0;
            for (var p : BlockPos.betweenClosed(root, corner)) {
                var state = level.getBlockState(p);
                if (state.is(log) && state.getValue(RotatedPillarBlock.AXIS) == Direction.Axis.Y) roots++;
            }
            System.out.println("RESPITE_SAPLING_CORNER " + trigger.subtract(root) + " roots=" + roots);
            if (roots == 4) successes++;
        }
        check(successes == 4, "2x2 must grow from all corners, passed " + successes + "/4");

        // A blocked big tree must not shrink to a single or consume the other saplings.
        reset(level, root);
        for (var p : BlockPos.betweenClosed(root, corner)) level.setBlockAndUpdate(p, sprout);
        level.setBlockAndUpdate(root.above(), Blocks.STONE.defaultBlockState());
        var plant = (BonemealableBlock) sprout.getBlock();
        plant.performBonemeal(level, level.random, corner, level.getBlockState(corner));
        plant.performBonemeal(level, level.random, corner, level.getBlockState(corner));
        for (var p : BlockPos.betweenClosed(root, corner)) {
            check(level.getBlockState(p).is(sprout.getBlock()), "lost blocked 2x2 sapling " + p);
        }
        check(level.getBlockState(root.above()).is(Blocks.STONE) && countSoil(level, root) == 0,
                "blocked 2x2 disturbed surroundings");
        level.removeBlock(root.above(), false);
        growWithMeal(level, corner);
        check(level.getBlockState(root).is(log) && countSoil(level, root) > 0, "2x2 retry");

        // An incomplete square should grow the trigger alone.
        reset(level, root);
        for (var p : List.of(root, root.east(), root.south())) level.setBlockAndUpdate(p, sprout);
        growWithMeal(level, root);
        check(level.getBlockState(root).is(log) && level.getBlockState(root.east()).is(sprout.getBlock())
                && level.getBlockState(root.south()).is(sprout.getBlock()), "partial 2x2");
        System.out.println("RESPITE_WOOD_2X2_OK four corners, mixed stages, obstacle, retry, incomplete");
    }

    private static void growWithMeal(ServerLevel level, BlockPos p) {
        var meal = new ItemStack(Items.BONE_MEAL, 64);
        while (level.getBlockState(p).is(block("blighted_sapling")) && !meal.isEmpty()) {
            int before = meal.getCount();
            check(BoneMealItem.growCrop(meal, level, p) && meal.getCount() == before - 1, "bone meal " + p);
        }
        check(!level.getBlockState(p).is(block("blighted_sapling")), "growth failed " + p);
    }

    private static int countSoil(ServerLevel level, BlockPos root) {
        int n = 0;
        for (var p : BlockPos.betweenClosed(root.offset(-8, -1, -8), root.offset(8, -1, 8))) {
            if (level.getBlockState(p).is(block("ashen_soil"))) n++;
        }
        return n;
    }

    private static Set<BlockPos> inspect(ServerLevel level, BlockPos root, boolean large, boolean lit, String name) {
        Block log = block("blighted_log");
        Block leaves = block("blighted_leaves");
        Set<BlockPos> canopy = new HashSet<>();
        int trunks = 0, limbs = 0, lanterns = 0;
        for (var p : BlockPos.betweenClosed(root.offset(-8, 0, -8), root.offset(8, 13, 8))) {
            var state = level.getBlockState(p);
            if (state.is(log)) {
                var axis = state.getValue(RotatedPillarBlock.AXIS);
                if (root.getY() == p.getY()) {
                    trunks++;
                    check(axis == Direction.Axis.Y, "root axis " + name);
                }
                if (axis != Direction.Axis.Y) {
                    limbs++;
                    var dir = axis == Direction.Axis.X ? Direction.EAST : Direction.SOUTH;
                    check(level.getBlockState(p.relative(dir)).is(log)
                            || level.getBlockState(p.relative(dir.getOpposite())).is(log), "branch axis " + name);
                }
            } else if (state.is(leaves)) {
                check(!state.getValue(LeavesBlock.PERSISTENT), "permanent leaves " + name);
                int distance = state.getValue(LeavesBlock.DISTANCE);
                check(distance <= 6, "unsupported foliage " + name);
                boolean connected = false;
                for (Direction dir : Direction.values()) {
                    var neighbour = level.getBlockState(p.relative(dir));
                    if (distance == 1 ? neighbour.is(log) : neighbour.is(leaves)
                            && neighbour.getValue(LeavesBlock.DISTANCE) == distance - 1) {
                        connected = true;
                        break;
                    }
                }
                check(connected, "disconnected foliage " + p + " in " + name);
                canopy.add(p.immutable());
            } else if (state.is(Blocks.LANTERN)) {
                check(state.getValue(LanternBlock.HANGING) && state.canSurvive(level, p), "lantern " + name);
                var top = p.above();
                check(level.getBlockState(top).is(Blocks.CHAIN), "chain " + name);
                while (level.getBlockState(top).is(Blocks.CHAIN)) {
                    check(level.getBlockState(top).getValue(RotatedPillarBlock.AXIS) == Direction.Axis.Y,
                            "chain axis " + name);
                    top = top.above();
                }
                check(level.getBlockState(top).is(log), "unanchored chain " + name);
                lanterns++;
            }
        }
        check(trunks == (large ? 4 : 1) && limbs > 0 && canopy.size() > 30 && lanterns == (lit ? 1 : 0),
                name + " roots=" + trunks + " limbs=" + limbs + " leaves=" + canopy.size() + " lamps=" + lanterns);
        return canopy;
    }
}
