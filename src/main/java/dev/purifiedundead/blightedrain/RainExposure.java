package dev.purifiedundead.blightedrain;

import dev.purifiedundead.respiteupdate.forest.ForestRain;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;

/** Vanilla shelter semantics extended to snow. Water contact alone does not grant immunity. */
public final class RainExposure {
    private RainExposure() {}

    public static boolean precipitation(Level level, BlockPos pos) {
        return level.getBiome(pos).value().getPrecipitationAt(pos) != Biome.Precipitation.NONE;
    }

    private static boolean open(Level level, BlockPos pos) {
        return level.dimension() == Level.OVERWORLD
                && level.hasChunkAt(pos)
                && level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ())
                        <= pos.getY()
                && level.canSeeSky(pos);
    }

    /** Actual precipitation including ordinary rain. */
    public static boolean exposedAt(Level level, BlockPos pos) {
        return open(level, pos)
                && ((level.isRaining() && precipitation(level, pos))
                        || ForestRain.localRain(level, pos));
    }

    /** Effective blighted exposure only. Ordinary rain outside the forest never qualifies. */
    public static boolean blightedAt(ServerLevel level, BlockPos pos) {
        return ForestRain.reaches(level, pos, pos.getY());
    }

    public static boolean blighted(LivingEntity entity) {
        return entity.level() instanceof ServerLevel level
                && ForestRain.reaches(
                        level,
                        entity.blockPosition(),
                        net.minecraft.util.Mth.floor(entity.getBoundingBox().maxY));
    }

    public static boolean exposed(LivingEntity entity) {
        BlockPos feet = entity.blockPosition();
        BlockPos top = BlockPos.containing(feet.getX(), entity.getBoundingBox().maxY, feet.getZ());
        return exposedAt(entity.level(), feet) || exposedAt(entity.level(), top);
    }
}
