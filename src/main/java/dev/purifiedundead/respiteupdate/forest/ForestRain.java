package dev.purifiedundead.respiteupdate.forest;

import dev.purifiedundead.blightedrain.BlightedRainData;
import dev.purifiedundead.blightedrain.RainExposure;
import dev.purifiedundead.network.ForestRainPacket;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

/** Local rain is independent of overworld weather, the event clock and still-rain beacons. */
public final class ForestRain {
    private static volatile boolean clientEnabled;

    private ForestRain() {}

    public static boolean enabled(ServerLevel level) {
        return level.dimension() == Level.OVERWORLD && BlightedRainData.get(level).forestEnabled();
    }

    /** A saved override survives restarts; resetting it follows the live configuration again. */
    public static boolean setEnabled(ServerLevel level, boolean value) {
        return override(level, value);
    }

    public static boolean reset(ServerLevel level) {
        return override(level, null);
    }

    private static boolean override(ServerLevel level, Boolean value) {
        if (level.dimension() != Level.OVERWORLD) return false;
        if (!level.getServer().isSameThread())
            throw new IllegalStateException("Expected server thread");
        var data = BlightedRainData.get(level);
        data.setForestOverride(value);
        syncIfChanged(level, data);
        return true;
    }

    /** Direct biome lookup for a loaded block (the renderer already has the column height). */
    public static boolean isForest(Level level, BlockPos pos) {
        return level.dimension() == Level.OVERWORLD && ForestApi.isForest(level, pos);
    }

    public static boolean localRain(Level level, BlockPos pos) {
        return level.dimension() == Level.OVERWORLD
                && (level instanceof ServerLevel server
                        ? enabled(server)
                        : level.isClientSide && clientEnabled)
                && forestColumn(level, pos);
    }

    /** Ignore the observer's altitude when selecting the source. Roof occlusion is separate. */
    private static boolean forestColumn(Level level, BlockPos pos) {
        if (!level.hasChunkAt(pos)) return false;
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ());
        return isForest(level, atHeight(pos, y));
    }

    private static BlockPos atHeight(BlockPos pos, int y) {
        return pos.getY() == y ? pos : new BlockPos(pos.getX(), y, pos.getZ());
    }

    /** Union of the two sources before shelter. No weather changes or double applications. */
    public static boolean activeAt(ServerLevel level, BlockPos pos) {
        return rain(level, pos, pos.getY(), false);
    }

    /** Feet and head share the same surface column, even when wading. */
    public static boolean reaches(ServerLevel level, BlockPos feet, int topY) {
        return rain(level, feet, topY, true);
    }

    private static boolean rain(ServerLevel level, BlockPos feet, int topY, boolean checkCover) {
        if (level.dimension() != Level.OVERWORLD || !level.hasChunkAt(feet)) return false;
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, feet.getX(), feet.getZ());
        if (checkCover && topY < y) return false;
        boolean open = !checkCover || (feet.getY() >= y && level.canSeeSky(feet));
        var data = BlightedRainData.get(level);
        boolean global = data.isActive() && level.isRaining();
        if (open && global && RainExposure.precipitation(level, feet)) return true;

        // Only the global source can change biome precipitation between feet and head.
        if (topY != feet.getY() && (!open || global)) {
            BlockPos head = atHeight(feet, topY);
            if (level.canSeeSky(head)) {
                if (global && RainExposure.precipitation(level, head)) return true;
                open = true;
            }
        }
        return open && data.forestEnabled() && isForest(level, atHeight(feet, y));
    }

    public static void sync(ServerPlayer player) {
        if (player.connection != null) ForestRainPacket.send(player, enabled(player.serverLevel()));
    }

    /** Also handles common config reloads when a save has no override. */
    public static void syncIfChanged(ServerLevel level, BlightedRainData data) {
        if (data.forestSyncNeeded()) {
            for (var player : level.players()) sync(player);
        }
    }

    public static void syncClient(boolean enabled) {
        clientEnabled = enabled;
    }

    public static boolean clientEnabled() {
        return clientEnabled;
    }
}
