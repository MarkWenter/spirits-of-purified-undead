package dev.purifiedundead.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;

import dev.purifiedundead.respiteupdate.forest.ForestApi;
import dev.purifiedundead.respiteupdate.forest.ForestRain;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Client-only precipitation. Never writes to the world's weather or the server's rain clock. */
@net.minecraftforge.fml.common.Mod.EventBusSubscriber(
        modid = "purified_undead",
        value = Dist.CLIENT)
public final class ForestRainClient {
    private static final ResourceLocation RAIN =
            ResourceLocation.fromNamespaceAndPath("minecraft", "textures/environment/rain.png");
    private static final int RADIUS = 10;
    private static final int SIZE = 2 * RADIUS + 1;
    private static final int EMPTY = Integer.MIN_VALUE;
    private static final int[] surface = new int[SIZE * SIZE];
    private static final int[] light = new int[SIZE * SIZE];
    private static final RandomSource spray = RandomSource.create();
    private static final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
    private static ClientLevel sampledLevel;
    private static long sampledAt = Long.MIN_VALUE;
    private static int centerX, centerZ, centerY;
    private static boolean nearby;
    private static int columns, soundDelay;

    private ForestRainClient() {}

    static void clear() {
        sampledLevel = null;
        sampledAt = Long.MIN_VALUE;
        nearby = false;
        columns = soundDelay = 0;
    }

    /** Number of eligible columns for the latest camera sample, including a world rain overlay. */
    public static int visibleColumns() {
        return columns;
    }

    public static boolean localAt(int x, int z) {
        if (!nearby || !ForestRain.clientEnabled()) return false;
        int u = x - centerX + RADIUS;
        int v = z - centerZ + RADIUS;
        return u >= 0 && v >= 0 && u < SIZE && v < SIZE && surface[u + v * SIZE] != EMPTY;
    }

    static boolean atCamera() {
        if (!nearby || !ForestRain.clientEnabled() || sampledLevel != Minecraft.getInstance().level)
            return false;
        return surface[RADIUS * SIZE + RADIUS] != EMPTY;
    }

    // Sample the loaded palettes first. No biome searches per column in unrelated terrain.
    // The 3x3 neighbourhood includes the quart-biome interpolation border.
    private static boolean hasForest(ClientLevel level, int x, int z) {
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                var chunk = level.getChunkSource().getChunkNow((x >> 4) + dx, (z >> 4) + dz);
                if (chunk == null) continue;
                for (var section : chunk.getSections()) {
                    if (section.getBiomes().maybeHas(h -> h.is(ForestApi.KEY))) return true;
                }
            }
        }
        return false;
    }

    // Build one small camera-centred cache shared by the weather pass and particle tick.
    public static void prepare(ClientLevel level, int x, int y, int z) {
        if (level == null || level.dimension() != Level.OVERWORLD || !ForestRain.clientEnabled()) {
            if (sampledLevel != null) clear();
            return;
        }
        long tick = level.getGameTime();
        if (level == sampledLevel
                && tick == sampledAt
                && centerX == x
                && centerZ == z
                && centerY == y) return;
        boolean moved =
                sampledLevel != level || (centerX >> 4) != (x >> 4) || (centerZ >> 4) != (z >> 4);
        if (moved || sampledAt / 10 != tick / 10) nearby = hasForest(level, x, z);
        sampledLevel = level;
        sampledAt = tick;
        centerX = x;
        centerY = y;
        centerZ = z;
        columns = 0;
        if (!nearby) return;
        int radius = Minecraft.useFancyGraphics() ? RADIUS : 5;
        for (int i = 0; i < surface.length; i++) {
            surface[i] = EMPTY;
            int dx = i % SIZE - RADIUS;
            int dz = i / SIZE - RADIUS;
            int px = x + dx, pz = z + dz;
            if (level.getChunkSource().getChunkNow(px >> 4, pz >> 4) == null) continue;
            int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, px, pz);
            if (top <= level.getMinBuildHeight() || top > y + RADIUS) continue;
            cursor.set(px, top, pz);
            if (!ForestRain.isForest(level, cursor)) continue;
            surface[i] = top;
            if (Math.abs(dx) > radius || Math.abs(dz) > radius || top >= y + radius) continue;
            light[i] = LevelRenderer.getLightColor(level, cursor.set(px, Math.max(y, top), pz));
            columns++;
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var mc = Minecraft.getInstance();
        if (mc.isPaused() || mc.player == null || mc.level == null) return;
        var level = mc.level;
        var camera = mc.gameRenderer.getMainCamera();
        if (!camera.isInitialized()) return;
        BlockPos p = camera.getBlockPosition();
        prepare(level, p.getX(), p.getY(), p.getZ());
        if (!nearby) return;
        float missing = 1 - level.getRainLevel(1);
        if (missing <= 0) return; // Vanilla is already making the rain sounds and particles.
        var quality = mc.options.particles().get();
        int attempts = Minecraft.useFancyGraphics() ? 72 : 24;
        if (quality == ParticleStatus.DECREASED) attempts /= 2;
        int budget = Mth.ceil(attempts * missing);
        BlockPos splash = null;
        for (int k = 0; k < budget; k++) {
            int i = spray.nextInt(surface.length);
            int y = surface[i];
            if (y == EMPTY || y < centerY - RADIUS) continue;
            int x = centerX + i % SIZE - RADIUS;
            int z = centerZ + i / SIZE - RADIUS;
            splash = cursor.set(x, y - 1, z);
            if (quality == ParticleStatus.MINIMAL) break;
            var state = level.getBlockState(splash);
            var fluid = state.getFluidState();
            double u = spray.nextDouble(), v = spray.nextDouble();
            double h =
                    Math.max(
                            state.getCollisionShape(level, splash).max(Direction.Axis.Y, u, v),
                            fluid.getHeight(level, splash));
            boolean steam =
                    fluid.is(FluidTags.LAVA)
                            || state.is(Blocks.MAGMA_BLOCK)
                            || CampfireBlock.isLitCampfire(state);
            level.addParticle(
                    steam ? ParticleTypes.SMOKE : ParticleTypes.RAIN,
                    x + u,
                    y - 1 + h,
                    z + v,
                    0,
                    0,
                    0);
        }
        if (splash != null && --soundDelay <= 0) {
            boolean roof =
                    splash.getY() > centerY + 1
                            && level.getHeight(Heightmap.Types.MOTION_BLOCKING, centerX, centerZ)
                                    > centerY;
            level.playLocalSound(
                    splash,
                    roof ? SoundEvents.WEATHER_RAIN_ABOVE : SoundEvents.WEATHER_RAIN,
                    SoundSource.WEATHER,
                    missing * (roof ? .085F : .18F),
                    roof ? .5F : 1F,
                    false);
            soundDelay = 2 + spray.nextInt(3);
        }
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_WEATHER) return;
        var mc = Minecraft.getInstance();
        var level = mc.level;
        if (level == null || !ForestRain.clientEnabled() || level.dimension() != Level.OVERWORLD)
            return;
        Camera camera = event.getCamera();
        var p = camera.getBlockPosition();
        prepare(level, p.getX(), p.getY(), p.getZ());
        if (columns == 0 || BlightedRainShaders.shadowPass()) return;
        float partial = event.getPartialTick();
        float missing = 1 - level.getRainLevel(partial);
        if (missing <= 0) return;
        int radius = Minecraft.useFancyGraphics() ? RADIUS : 5;
        var eye = camera.getPosition();
        var texture = mc.gameRenderer.lightTexture();
        var previous = RenderSystem.getShader();
        int previousTexture = RenderSystem.getShaderTexture(0);
        texture.turnOnLightLayer();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        try {
            // Use the ordinary particle format. Iris/Oculus can keep its own active pipeline.
            RenderSystem.setShader(GameRenderer::getParticleShader);
            RenderSystem.setShaderTexture(0, RAIN);
            var tess = Tesselator.getInstance();
            BufferBuilder buffer = tess.getBuilder();
            buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
            for (int i = 0; i < surface.length; i++) {
                int ground = surface[i];
                if (ground == EMPTY || ground >= centerY + radius) continue;
                int dx = i % SIZE - RADIUS, dz = i / SIZE - RADIUS;
                if (Math.abs(dx) > radius || Math.abs(dz) > radius) continue;
                int x = centerX + dx, z = centerZ + dz;
                double u = x + .5 - eye.x, v = z + .5 - eye.z;
                double d2 = u * u + v * v;
                if (d2 < .01) continue;
                float alpha = missing * Mth.clamp(1f - (float) d2 / (2 * radius * radius), 0f, 1f);
                if (alpha < .05F) continue;
                double half = .5 / Math.sqrt(d2);
                float lx = (float) (u - v * half), lz = (float) (v + u * half);
                float rx = (float) (u + v * half), rz = (float) (v - u * half);
                int bottom = Math.max(ground, centerY - radius);
                int top = centerY + radius;
                int hash = x * 73428767 ^ z * 912931;
                float speed = .09375F + ((hash >>> 8) & 31) / 1024F;
                float offset =
                        -(((event.getRenderTick() & 65535) + partial + (hash & 255)) * speed % 32);
                float y0 = (float) (bottom - eye.y), y1 = (float) (top - eye.y);
                float t0 = bottom * .25F + offset, t1 = top * .25F + offset;
                vertex(buffer, lx, y1, lz, 0, t0, alpha, light[i]);
                vertex(buffer, rx, y1, rz, 1, t0, alpha, light[i]);
                vertex(buffer, rx, y0, rz, 1, t1, alpha, light[i]);
                vertex(buffer, lx, y0, lz, 0, t1, alpha, light[i]);
            }
            tess.end();
        } finally {
            RenderSystem.enableCull();
            RenderSystem.disableBlend();
            texture.turnOffLightLayer();
            RenderSystem.setShaderTexture(0, previousTexture);
            RenderSystem.setShader(() -> previous);
        }
    }

    private static void vertex(
            BufferBuilder buffer,
            float x,
            float y,
            float z,
            float u,
            float v,
            float alpha,
            int light) {
        buffer.vertex(x, y, z).uv(u, v).color(1F, .40F, .18F, alpha).uv2(light).endVertex();
    }
}
