package dev.purifiedundead.church;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

final class ChurchPiece extends TemplateStructurePiece {
    private static final int BANK = 10;
    private final int inlets;
    private final BoundingBox footprint;

    private BoundingBox withBanks() {
        return new BoundingBox(
                footprint.minX() - BANK,
                footprint.minY(),
                footprint.minZ() - BANK,
                footprint.maxX() + BANK,
                footprint.maxY(),
                footprint.maxZ() + BANK);
    }

    ChurchPiece(StructureTemplateManager manager, BlockPos center, Rotation rotation, int inlets) {
        super(
                ChurchContent.PIECE.get(),
                0,
                manager,
                ChurchContent.ID,
                ChurchContent.ID.toString(),
                settings(rotation),
                center.subtract(new BlockPos(49, 10, 37).rotate(rotation)));
        footprint = boundingBox;
        boundingBox = withBanks();
        this.inlets = inlets;
    }

    ChurchPiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(
                ChurchContent.PIECE.get(),
                tag,
                context.structureTemplateManager(),
                id -> settings(Rotation.valueOf(tag.getString("ChurchRotation"))));
        footprint = boundingBox;
        boundingBox = withBanks();
        this.inlets = tag.getInt("Inlets");
    }

    private static StructurePlaceSettings settings(Rotation rotation) {
        return new StructurePlaceSettings()
                .setRotation(rotation)
                .setKeepLiquids(false)
                .setIgnoreEntities(true);
    }

    @Override
    protected void addAdditionalSaveData(
            StructurePieceSerializationContext context, CompoundTag tag) {
        super.addAdditionalSaveData(context, tag);
        tag.putString("ChurchRotation", getRotation().name());
        tag.putInt("Inlets", inlets);
    }

    @Override
    protected void handleDataMarker(
            String marker,
            BlockPos pos,
            ServerLevelAccessor world,
            RandomSource random,
            BoundingBox box) {}

    @Override
    public void postProcess(
            WorldGenLevel world,
            StructureManager manager,
            ChunkGenerator generator,
            RandomSource random,
            BoundingBox clip,
            ChunkPos chunk,
            BlockPos reference) {
        // Structure starts can be shared by concurrent chunk tasks. Never change the
        // shared template's placement bounds or write beyond the processing chunk.
        int grade = templatePosition.getY() + 10;
        var cursor = new BlockPos.MutableBlockPos();
        for (int x = Math.max(clip.minX(), boundingBox.minX());
                x <= Math.min(clip.maxX(), boundingBox.maxX());
                x++) {
            for (int z = Math.max(clip.minZ(), boundingBox.minZ());
                    z <= Math.min(clip.maxZ(), boundingBox.maxZ());
                    z++) {
                int surface = world.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
                int edge =
                        Math.min(
                                Math.min(x - footprint.minX(), footprint.maxX() - x),
                                Math.min(z - footprint.minZ(), footprint.maxZ() - z));
                int target = grade;
                // Reserve a level, three-wide landing even on a riverbank. Surface
                // carvers can leave a hole after the height-only placement check.
                BlockPos relative =
                        new BlockPos(x, grade, z)
                                .subtract(templatePosition)
                                .rotate(Rotation.values()[(4 - getRotation().ordinal()) % 4]);
                boolean landing =
                        relative.getX() >= 98
                                && relative.getX() <= 100
                                && Math.abs(relative.getZ() - 34) <= 2;
                if (edge < 0 && !landing) {
                    // Feather the cut/fill into nearby hills. Keep natural water outside
                    // the banks, especially where the two-block inlet meets the river.
                    int soil = surface;
                    while (soil > world.getMinBuildHeight()) {
                        var p = cursor.set(x, soil, z);
                        var block = world.getBlockState(p);
                        if (!block.getFluidState().isEmpty()
                                || (block.isSolidRender(world, p)
                                        && !block.is(net.minecraft.tags.BlockTags.LOGS)
                                        && !block.is(net.minecraft.tags.BlockTags.LEAVES)
                                        && !block.is(Blocks.MUSHROOM_STEM)
                                        && !block.is(Blocks.RED_MUSHROOM_BLOCK)
                                        && !block.is(Blocks.BROWN_MUSHROOM_BLOCK))) break;
                        soil--;
                    }
                    if (soil >= grade - 2 && !world.getFluidState(cursor.set(x, soil, z)).isEmpty())
                        continue;
                    double blend = (double) -edge / BANK;
                    target += (int) Math.round((soil - grade) * blend);
                    if (target == soil) continue;
                }
                for (int y = surface; y > target; --y)
                    world.setBlock(cursor.set(x, y, z), Blocks.AIR.defaultBlockState(), 2);
                world.setBlock(cursor.set(x, target, z), Blocks.GRASS_BLOCK.defaultBlockState(), 2);
                // Seal exposed foundations under the sparse template. Basement air is
                // explicitly placed afterwards; do not propagate pre-existing fluids.
                for (int y = target - 1; y > world.getMinBuildHeight(); --y) {
                    var p = cursor.set(x, y, z);
                    var state = world.getBlockState(p);
                    if (state.isSolidRender(world, p) && state.getFluidState().isEmpty()) {
                        if (edge < 0 || y < grade - 11) break;
                    } else world.setBlock(p, Blocks.DIRT.defaultBlockState(), 2);
                }
            }
        }
        if (!clip.intersects(footprint)) return;
        template.placeInWorld(
                world,
                templatePosition,
                reference,
                settings(getRotation()).setBoundingBox(clip),
                random,
                2);
        for (int side = 0; side < 3; ++side) {
            if ((inlets & (1 << side)) == 0) continue;
            int length = side == 2 ? 8 : 6;
            for (int i = 0; i <= length; i++)
                for (int j = 0; j < 2; j++) {
                    int x = side == 0 ? i : 49 + j, z = side == 0 ? 35 + j : side == 1 ? i : 74 - i;
                    BlockPos p =
                            templatePosition.offset(new BlockPos(x, 8, z).rotate(getRotation()));
                    if (!clip.isInside(p)) continue;
                    world.setBlock(p.below(), Blocks.CLAY.defaultBlockState(), 2);
                    world.setBlock(p, Blocks.WATER.defaultBlockState(), 2);
                    for (int h = 1; h <= 5; h++)
                        world.setBlock(p.above(h), Blocks.AIR.defaultBlockState(), 2);
                }
        }
    }
}
