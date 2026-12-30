package dev.purifiedundead.validation;

import dev.purifiedundead.blightedrain.BlightedRainData;
import dev.purifiedundead.blightedrain.RainController;
import dev.purifiedundead.client.BlightedRainClient;
import dev.purifiedundead.client.BlightedRainShaders;
import dev.purifiedundead.client.ForestRainClient;
import dev.purifiedundead.respiteupdate.forest.ForestApi;
import dev.purifiedundead.respiteupdate.forest.ForestRain;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.IOException;
import java.nio.file.Files;

/** Runs only in a disposable copy. Weather and positions are always changed by the server. */
@Mod.EventBusSubscriber(modid = "purified_undead", value = Dist.CLIENT)
public final class ForestClientChecks {
    private static final String WORLD = "forest-validation";
    private static final String[] SHOTS = {
        "forest-wet",
        "forest-dry",
        "forest-aerial",
        "forest-outside",
        "ordinary-rain",
        "global-blighted-rain"
    };
    private static final boolean SHADERS = Boolean.getBoolean("purified_undead.forestShaders");
    private static boolean loading, done;
    private static int ticks, step = -1, stable;
    private static volatile BlockPos target;
    private static volatile Throwable failed;
    // Server thread only.
    private static BlockPos clearing, outside;

    private ForestClientChecks() {}

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END
                || done
                || !Boolean.getBoolean("purified_undead.forestClient")) return;
        var mc = Minecraft.getInstance();
        try {
            if (!loading && mc.screen instanceof TitleScreen && mc.getOverlay() == null) {
                var root = mc.gameDirectory.toPath().toRealPath();
                var runs = root.getParent().getParent();
                check(
                        root.getFileName().toString().equals("client")
                                && runs.endsWith("build/forest-smoke")
                                && root.resolve("saves")
                                        .resolve(WORLD)
                                        .resolve("level.dat")
                                        .toRealPath()
                                        .startsWith(root),
                        "Expected isolated forest fixture");
                mc.options.pauseOnLostFocus = false;
                org.lwjgl.glfw.GLFW.glfwSetWindowSize(mc.getWindow().getWindow(), 1400, 788);
                loading = true;
                mc.createWorldOpenFlows().loadLevel(mc.screen, WORLD);
                return;
            }
            if (!loading || mc.level == null || mc.player == null || mc.getOverlay() != null)
                return;
            if (failed != null) throw new IllegalStateException("Server setup", failed);
            if (++ticks > 2400)
                throw new AssertionError("Client timeout, step=" + step + ", target=" + target);
            if (step < 0) {
                if (ticks == 40) {
                    mc.options.hideGui = true;
                    advance(mc);
                }
                return;
            }
            var spot = target;
            if (spot == null || mc.screen != null || !mc.level.hasChunkAt(spot)) return;
            var eye = mc.gameRenderer.getMainCamera().getBlockPosition();
            if (Math.abs(eye.getX() - spot.getX()) > 1
                    || Math.abs(eye.getZ() - spot.getZ()) > 1
                    || Math.abs(eye.getY() - spot.getY()) > 3
                    || ForestRain.clientEnabled() != (step != 1)
                    || (step < 4 ? mc.level.getRainLevel(1) > 0 : mc.level.getRainLevel(1) < .99F)
                    || (step == 5 && BlightedRainClient.globalIntensity() < 1F)) {
                stable = 0;
                return;
            }
            if (++stable < (step >= 4 ? 30 : step == 1 ? 50 : 115)) return;
            boolean wet = step == 0 || step == 2;
            int columns = ForestRainClient.visibleColumns();
            check(
                    mc.level.dimension() == Level.OVERWORLD
                            && mc.level.isRaining() == (step >= 4)
                            && BlightedRainClient.globalIntensity() == (step == 5 ? 1F : 0F),
                    "Unexpected world weather");
            check(
                    ForestRain.isForest(
                                    mc.level,
                                    mc.level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, eye))
                            == (step < 3),
                    "Unexpected surface biome at " + eye);
            check(
                    ForestRain.localRain(mc.level, eye) == wet
                            && ForestRainClient.localAt(eye.getX(), eye.getZ()) == wet
                            && (BlightedRainClient.intensity() > 0) == (wet || step == 5)
                            && (columns > 0) == wet,
                    "Unexpected local rain at " + eye + ", columns=" + columns);
            if (SHADERS)
                check(
                        BlightedRainShaders.packActive() && BlightedRainShaders.useVertexTint(),
                        "Shader pack or shader rain compatibility inactive");
            var path = mc.gameDirectory.toPath().resolve("screenshots");
            try (var image = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
                Files.createDirectories(path);
                image.writeToFile(path.resolve(SHOTS[step] + ".png"));
            }
            System.out.println(
                    "FOREST_CLIENT_SHOT "
                            + SHOTS[step]
                            + " pos="
                            + eye
                            + " columns="
                            + columns
                            + " enabled="
                            + ForestRain.clientEnabled()
                            + " vanillaRain="
                            + mc.level.getRainLevel(1)
                            + " globalBlight="
                            + BlightedRainClient.globalIntensity()
                            + " pack="
                            + BlightedRainShaders.packActive());
            if (step + 1 < SHOTS.length) {
                advance(mc);
            } else {
                done = true;
                if (SHADERS) System.out.println("FOREST_SHADERS_OK");
                System.out.println("FOREST_CLIENT_OK");
                mc.stop();
            }
        } catch (IOException | RuntimeException | AssertionError error) {
            done = true;
            System.err.println("FOREST_CLIENT_FAILED " + error);
            error.printStackTrace();
            mc.stop();
        }
    }

    private static void advance(Minecraft mc) {
        target = null;
        stable = 0;
        int next = ++step;
        var server = mc.getSingleplayerServer();
        var owner = mc.player.getUUID();
        server.execute(
                () -> {
                    try {
                        target = scene(server.getPlayerList().getPlayer(owner), next);
                    } catch (Throwable problem) {
                        failed = problem;
                    }
                });
    }

    private static BlockPos scene(ServerPlayer player, int next) {
        var level = player.serverLevel().getServer().overworld();
        if (next == 0) {
            player.setGameMode(GameType.SPECTATOR);
            BlightedRainData.get(level).setWeatherLocked(false);
            RainController.setEnabled(level, false);
            level.setWeatherParameters(24000, 0, false, false);
            level.setDayTime(5000);
            clearing = find(level, true, level.getSharedSpawnPos());
        } else if (next == 3) {
            outside = find(level, false, clearing);
        } else if (next == 4) {
            level.setWeatherParameters(0, 24000, true, false);
        } else if (next == 5) {
            RainController.setEnabled(level, true);
            check(RainController.forceStart(level), "Failed to start global blighted rain");
        }
        check(ForestRain.setEnabled(level, next != 1), "Failed to update local rain");
        var spot =
                switch (next) {
                    case 2 -> clearing.above(40);
                    case 3, 4, 5 -> outside;
                    default -> clearing;
                };
        if (next != 1 && next < 4)
            player.teleportTo(
                    level,
                    spot.getX() + .5,
                    spot.getY() + .3,
                    spot.getZ() + .5,
                    166,
                    next == 2 ? 51 : 6);
        return spot;
    }

    // Sample climate first to avoid generating every chunk between the two locations.
    private static BlockPos find(ServerLevel level, boolean forest, BlockPos origin) {
        int cx =
                forest
                        ? Integer.getInteger("purified_undead.forestX", origin.getX())
                        : origin.getX();
        int cz =
                forest
                        ? Integer.getInteger("purified_undead.forestZ", origin.getZ())
                        : origin.getZ();
        var source = level.getChunkSource().getGenerator().getBiomeSource();
        var sampler = level.getChunkSource().randomState().sampler();
        for (int ring = 0; ring <= 64; ring++) {
            for (int dz = -ring; dz <= ring; dz++)
                for (int dx = -ring; dx <= ring; dx++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != ring) continue;
                    int x = cx + dx * 128, z = cz + dz * 128;
                    boolean suitable = true;
                    for (int u = -1; u <= 1 && suitable; u++)
                        for (int v = -1; v <= 1; v++) {
                            if (source.getNoiseBiome(
                                                    (x >> 2) + u * 6, 16, (z >> 2) + v * 6, sampler)
                                            .is(ForestApi.KEY)
                                    != forest) {
                                suitable = false;
                                break;
                            }
                        }
                    if (!suitable
                            || (!forest
                                    && !source.getNoiseBiome(x >> 2, 16, z >> 2, sampler)
                                            .value()
                                            .hasPrecipitation())) continue;
                    for (int u = -10; u <= 10; u += 2)
                        for (int v = -10; v <= 10; v += 2) {
                            var ground = surface(level, x + u, z + v);
                            if (!forest
                                    && level.getBiome(ground.above(2))
                                                    .value()
                                                    .getPrecipitationAt(ground.above(2))
                                            != Biome.Precipitation.RAIN) continue;
                            if (forest == ForestRain.isForest(level, ground)
                                    && !level.getBlockState(ground.below()).is(BlockTags.LEAVES)
                                    && !level.getBlockState(ground.below()).is(BlockTags.LOGS)
                                    && open(level, ground, forest)) return ground;
                        }
                }
        }
        throw new AssertionError("Could not locate surface, forest=" + forest);
    }

    private static boolean open(ServerLevel level, BlockPos spot, boolean forest) {
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -3; dz <= 1; dz++) {
                var near = surface(level, spot.getX() + dx, spot.getZ() + dz);
                if (near.getY() > spot.getY() + 2 || ForestRain.isForest(level, near) != forest)
                    return false;
            }
        if (!forest)
            for (int dx = -10; dx <= 10; dx++)
                for (int dz = -10; dz <= 10; dz++)
                    if (ForestRain.isForest(
                            level, surface(level, spot.getX() + dx, spot.getZ() + dz)))
                        return false;
        return true;
    }

    private static BlockPos surface(ServerLevel level, int x, int z) {
        level.getChunk(x >> 4, z >> 4);
        return new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), z);
    }

    private static void check(boolean success, String description) {
        if (!success) throw new AssertionError(description);
    }
}
