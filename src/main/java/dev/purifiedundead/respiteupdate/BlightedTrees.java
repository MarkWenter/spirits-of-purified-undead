package dev.purifiedundead.respiteupdate;

import dev.purifiedundead.PurifiedUndead;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.grower.AbstractTreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;

/** Vanilla sapling ticks and bone meal with 4x4 and 2x2 planting patterns. */
final class BlightedTrees {
    private static final int[] PATCH_WIDTHS = {4, 2};
    private static final ResourceKey<ConfiguredFeature<?, ?>> TREE =
            ResourceKey.create(
                    Registries.CONFIGURED_FEATURE,
                    ResourceLocation.fromNamespaceAndPath(PurifiedUndead.MOD_ID, "blighted_tree"));

    private BlightedTrees() {}

    static void register(IEventBus bus) {
        DeferredRegister<Feature<?>> features =
                DeferredRegister.create(Registries.FEATURE, PurifiedUndead.MOD_ID);
        features.register(TREE.location().getPath(), BlightedTreeFeature::new);
        features.register(bus);
    }

    static Block sapling() {
        var grower =
                new AbstractTreeGrower() {
                    @Override
                    protected ResourceKey<ConfiguredFeature<?, ?>> getConfiguredFeature(
                            RandomSource random, boolean flowers) {
                        return TREE;
                    }

                    @Override
                    public boolean growTree(
                            ServerLevel level,
                            ChunkGenerator generator,
                            BlockPos pos,
                            BlockState state,
                            RandomSource random) {
                        return grow(level, pos, state, random);
                    }
                };
        return new SaplingBlock(
                grower, Properties.copy(Blocks.OAK_SAPLING).mapColor(MapColor.COLOR_RED));
    }

    private static boolean grow(
            ServerLevel level, BlockPos pos, BlockState state, RandomSource random) {
        // Never treat a partially loaded square as a single sapling.
        if (!level.isAreaLoaded(pos, PATCH_WIDTHS[0] - 1)) return false;
        var holder =
                level.registryAccess()
                        .registryOrThrow(Registries.CONFIGURED_FEATURE)
                        .getHolder(TREE)
                        .orElse(null);
        var event = ForgeEventFactory.blockGrowFeature(level, random, pos, holder);
        var selected = event.getFeature();
        if (event.getResult() == Event.Result.DENY
                || selected == null
                || level.getBlockState(pos) != state) return false;

        if (!(selected.value().feature() instanceof BlightedTreeFeature)) {
            // A data pack or growth listener supplied a different feature. Give it the
            // same one-sapling contract as the vanilla grower, leaving neighbours alone.
            BlockState empty = state.getFluidState().createLegacyBlock();
            if (!level.setBlock(pos, empty, Block.UPDATE_INVISIBLE)) return false;
            boolean placed = false;
            try {
                placed =
                        selected.value()
                                .place(level, level.getChunkSource().getGenerator(), random, pos);
                return placed;
            } finally {
                if (level.getBlockState(pos) == empty) {
                    if (placed) level.sendBlockUpdated(pos, state, empty, Block.UPDATE_CLIENTS);
                    else level.setBlock(pos, state, Block.UPDATE_INVISIBLE);
                }
            }
        }

        // Check the full 4x4 first. Once a match is found, a blocked tree must leave
        // the entire planting intact rather than falling back to a smaller footprint.
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int width : PATCH_WIDTHS) {
            for (int dz = 1 - width; dz <= 0; dz++) {
                for (int dx = 1 - width; dx <= 0; dx++) {
                    if (isPatch(level, pos, dx, dz, width, cursor)) {
                        return BlightedTreeFeature.growPatch(
                                level, pos.offset(dx, 0, dz), random, width);
                    }
                }
            }
        }
        return BlightedTreeFeature.grow(level, pos, random, false);
    }

    private static boolean isPatch(
            ServerLevel level,
            BlockPos pos,
            int dx,
            int dz,
            int width,
            BlockPos.MutableBlockPos cursor) {
        Block sapling = RespiteUpdateContent.SAPLING.get();
        for (int z = dz; z < dz + width; z++) {
            for (int x = dx; x < dx + width; x++) {
                cursor.setWithOffset(pos, x, 0, z);
                if (!level.getBlockState(cursor).is(sapling)) return false;
            }
        }
        return true;
    }
}
