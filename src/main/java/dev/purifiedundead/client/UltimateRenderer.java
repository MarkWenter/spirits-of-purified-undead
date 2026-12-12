package dev.purifiedundead.client;

import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;

import dev.purifiedundead.blightedarmaments.*;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

import org.joml.Matrix4f;

import java.io.*;
import java.util.*;
import java.util.zip.GZIPInputStream;

/** The client samples cached Blockbench poses. The server never loads this geometry. */
public final class UltimateRenderer extends EntityRenderer<UltimateCast> {
    private record Part(int surface, float[] vertices, int[] corners, Matrix4f[] frames) {}

    private record Mesh(int frames, List<Part> parts) {}

    private final EnumMap<UltimateArt, Mesh> meshes = new EnumMap<>(UltimateArt.class);
    private final Map<String, RenderType> sprites = new HashMap<>();
    private final Matrix4f transform = new Matrix4f();
    private final Matrix4f composed = new Matrix4f();

    private static ResourceLocation resource(String path) {
        return ResourceLocation.fromNamespaceAndPath("purified_undead", path);
    }

    private static final ResourceLocation SURFACE = resource("textures/ultimate/surface.png");
    private static final ResourceLocation WAVE = resource("textures/ultimate/wave_membrane.png");
    private static final float[] SCALE = {.18F, 1F, .355F, .195F, .36F, .083F, .125F, .205F};

    public UltimateRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    private static int bounded(DataInputStream in, int max) throws IOException {
        int n = in.readInt();
        if (n < 1 || n > max) throw new IOException("Invalid ultimate mesh count: " + n);
        return n;
    }

    private static float finite(DataInputStream in) throws IOException {
        float value = in.readFloat();
        if (!Float.isFinite(value)) throw new IOException("Non-finite ultimate geometry");
        return value;
    }

    private static Mesh load(UltimateArt art) {
        var id = resource("ultimates/" + art.id + ".gz");
        try (var stream = Minecraft.getInstance().getResourceManager().open(id);
                var in =
                        new DataInputStream(new BufferedInputStream(new GZIPInputStream(stream)))) {
            int count = bounded(in, 128), frames = bounded(in, 256);
            List<Part> parts = new ArrayList<>(count);
            int budget = 1500000;
            for (int j = 0; j < count; j++) {
                int surface = in.readUnsignedByte(),
                        verts = bounded(in, 65535),
                        indices = bounded(in, 100000);
                if ((budget -= verts * 5 + indices + frames * 16) < 0 || indices % 3 != 0)
                    throw new IOException("Invalid geometry");
                float[] data = new float[verts * 5];
                for (int i = 0; i < data.length; i++) data[i] = finite(in);
                int[] triangles = new int[indices];
                for (int i = 0; i < indices; i++) {
                    triangles[i] = in.readUnsignedShort();
                    if (triangles[i] >= verts) throw new IOException("Invalid vertex");
                }
                int[] corners = new int[indices / 3 * 4];
                int used = 0;
                for (int i = 0; i < indices; i += 3) {
                    corners[used++] = triangles[i];
                    corners[used++] = triangles[i + 1];
                    corners[used++] = triangles[i + 2];
                    if (i + 5 < indices
                            && triangles[i] == triangles[i + 3]
                            && triangles[i + 2] == triangles[i + 4]) {
                        corners[used++] = triangles[i + 5];
                        i += 3;
                    } else corners[used++] = triangles[i + 2];
                }
                Matrix4f[] poses = new Matrix4f[frames];
                float[] matrix = new float[16];
                for (int f = 0; f < frames; f++) {
                    for (int k = 0; k < 16; k++) matrix[k] = finite(in);
                    poses[f] = new Matrix4f().set(matrix);
                }
                parts.add(new Part(surface, data, Arrays.copyOf(corners, used), poses));
            }
            return new Mesh(frames, parts);
        } catch (IOException problem) {
            com.mojang.logging.LogUtils.getLogger()
                    .error("Cannot load ultimate effect {}", id, problem);
            return new Mesh(1, List.of());
        }
    }

    @Override
    public void render(
            UltimateCast e,
            float yaw,
            float partial,
            PoseStack p,
            MultiBufferSource buffers,
            int light) {
        var art = e.art();
        float age = e.age() + partial;
        var mesh = meshes.computeIfAbsent(art, UltimateRenderer::load);
        float seconds =
                switch (art) {
                    case BLASPHEMOUS_LANCE ->
                            age < 30
                                    ? age * .015F
                                    : age < 110
                                            ? .45F + (age - 30) * .009F
                                            : 1.17F + (age - 110) * .075F;
                    case WOLF_SLAM -> age * 24F / (20F * e.lifetime());
                    case WRAITH_TALONS -> age < 8 ? age * .03625F : .29F + (age - 8) * .059F;
                    case LIONS_BLOOD_ROAR -> Math.max(0, (age - 6) * .052F + .12F);
                    default -> age / 20F;
                };
        float frame = Math.min(mesh.frames - 1, seconds * 30);
        int f = (int) frame, next = Math.min(f + 1, mesh.frames - 1);
        p.pushPose();
        try {
            p.mulPose(Axis.YP.rotationDegrees(-90 - e.getYRot()));
            float scale =
                    art == UltimateArt.LIONS_BLOOD_ROAR
                            ? UltimateArt.roarRadius(e.rank()) / 23.1F
                            : SCALE[art.ordinal()];
            if (art == UltimateArt.BLASPHEMOUS_LANCE || art == UltimateArt.CLEANSING_NEEDLE_RAIN) {
                p.mulPose(Axis.ZP.rotationDegrees(-e.getXRot()));
                p.scale(scale, scale, scale);
                p.translate(
                        art == UltimateArt.BLASPHEMOUS_LANCE ? -5 : -9,
                        art == UltimateArt.BLASPHEMOUS_LANCE ? -12 : -11,
                        0);
            } else p.scale(scale, scale, scale);
            if (art == UltimateArt.BLIGHTED_ORBS) {
                float growth = Math.min(1, (age + 1) / 5);
                p.scale(growth, growth, growth);
                p.mulPose(Axis.YP.rotationDegrees(age * 8 + e.index() * 36));
            }
            for (Part part : mesh.parts) {
                var pose = part.frames[f];
                if (Math.abs(pose.determinant3x3()) < .000001F
                        && Math.abs(part.frames[next].determinant3x3()) < .000001F) continue;
                transform.set(pose).lerp(part.frames[next], frame - f);
                p.last().pose().mul(transform, composed);
                var out =
                        buffers.getBuffer(
                                part.surface == 0
                                        ? RenderType.entityCutoutNoCull(SURFACE)
                                        : RenderType.entityTranslucent(
                                                part.surface == 1 ? WAVE : SURFACE));
                int alpha =
                        switch (part.surface) {
                            case 1 -> 94;
                            case 2 -> 180;
                            case 3 -> 138;
                            default -> 255;
                        };
                float[] v = part.vertices;
                var mat = composed;
                for (int k : part.corners) {
                    int j = k * 5;
                    vertex(out, mat, v[j], v[j + 1], v[j + 2], v[j + 3], v[j + 4], alpha);
                }
            }
            layers(art, seconds, p, buffers, e.index());
        } finally {
            p.popPose();
        }
    }

    private void layers(UltimateArt art, float t, PoseStack p, MultiBufferSource b, int index) {
        switch (art) {
            case THORN_CLEAVE -> {
                sheet("bramble", t - .367F, .54F, p, b, 16, .2F, 0, 38, 38, 0, 0);
                sheet("ash", t - .40F, .47F, p, b, 16, 3 * t, 0, 10, 7, 2, 0);
            }
            case LIONS_BLOOD_ROAR -> {
                for (int i = 0; i < 4; i++) {
                    float u = (t - (.12F + i * .316F)) / .67F;
                    sheet("pressure", u, 1, p, b, 0, .22F, 0, 46.2F * u, 46.2F * u, 0, i * 35);
                }
            }
            case BLASPHEMOUS_LANCE -> {
                sheet("corona", t - .10F, 1.48F, p, b, 5, 12, 0, 15, 15, 1, 200 * t);
                for (int i = 0; i < 3; i++) {
                    float u = (t - .47F - i * .25F) / .3F;
                    sheet("corona", u, 1, p, b, 6 + 33 * u, 12, 0, 8, 8, 1, i * 43);
                }
            }
            case CLEANSING_NEEDLE_RAIN ->
                    sheet("wheel", t - .1F, 1.31F, p, b, 9, 11, .3F, 21, 21, 2, -540 * t);
            case BLIGHTED_HOWL -> {
                sheet("pressure", t - .08F, 1.58F, p, b, 0, .24F, 0, 28, 28, 0, 0);
                for (int i = 0; i < 13; i++) {
                    double a = i * Math.PI * 2 / 13;
                    float u = (t - .46F) / 1.19F;
                    if (u <= 0 || u >= 1) continue;
                    float h = (12 + i * 7 % 9) * Math.min(1, Math.min(u * 5, (1 - u) * 4));
                    sheet(
                            "balefire",
                            (u * 3 + i * .17F) % 1,
                            1,
                            p,
                            b,
                            (float) Math.cos(a) * 12.9F,
                            h * .5F,
                            (float) Math.sin(a) * 12.9F,
                            7,
                            h,
                            3,
                            90 - i * 360F / 13);
                }
            }
            case BLIGHTED_ORBS ->
                    sheet(
                            "coagulate",
                            (t + index * .03F) % .55F,
                            .55F,
                            p,
                            b,
                            0,
                            0,
                            0,
                            13,
                            13,
                            2,
                            t * 90);
            case WOLF_SLAM -> {
                sheet("rake", t - .52F, .53F, p, b, 24, .24F, 0, 28, 16, 0, 0);
                sheet("ash", t - .55F, .46F, p, b, 16 + 6 * t, 2 * t, 0, 9, 6, 2, 0);
            }
            case WRAITH_TALONS -> {
                float[] z = {-5, 2.8F, -2, 5.4F, .7F};
                for (int i = 0; i < 5; i++)
                    sheet(
                            "puncture",
                            t - .29F - i * .037F,
                            .5F,
                            p,
                            b,
                            1 + 5 * i,
                            .98F,
                            z[i],
                            15,
                            13,
                            0,
                            i * 24);
            }
        }
    }

    private void sheet(
            String name,
            float t,
            float duration,
            PoseStack p,
            MultiBufferSource b,
            float x,
            float y,
            float z,
            float w,
            float h,
            int axis,
            float angle) {
        if (t < 0 || t >= duration) return;
        int tile = Math.min(15, (int) (16 * t / duration));
        float u = (tile % 4) * .25F, v = (tile / 4) * .25F;
        p.pushPose();
        try {
            p.translate(x, y, z);
            if (axis == 0) p.mulPose(Axis.XP.rotationDegrees(-90));
            if (axis == 1) p.mulPose(Axis.YP.rotationDegrees(90));
            if (axis == 3) p.mulPose(Axis.YP.rotationDegrees(angle));
            else p.mulPose(Axis.ZP.rotationDegrees(angle));
            var out =
                    b.getBuffer(
                            sprites.computeIfAbsent(
                                    name,
                                    n ->
                                            RenderType.entityTranslucent(
                                                    resource("textures/ultimate/" + n + ".png"))));
            Matrix4f m = p.last().pose();
            int alpha = (int) (245 * Math.min(1, (1 - t / duration) * 6));
            vertex(out, m, -w / 2, -h / 2, 0, u, v + .25F, alpha);
            vertex(out, m, w / 2, -h / 2, 0, u + .25F, v + .25F, alpha);
            vertex(out, m, w / 2, h / 2, 0, u + .25F, v, alpha);
            vertex(out, m, -w / 2, h / 2, 0, u, v, alpha);
        } finally {
            p.popPose();
        }
    }

    private static void vertex(
            VertexConsumer out,
            Matrix4f m,
            float x,
            float y,
            float z,
            float u,
            float v,
            int alpha) {
        EffectVertex.write(out, m, x, y, z)
                .color(255, 255, 255, alpha)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(15728880)
                .normal(0, 1, 0)
                .endVertex();
    }

    @Override
    public boolean shouldRender(UltimateCast e, Frustum frustum, double x, double y, double z) {
        return e.distanceToSqr(x, y, z) < 96 * 96
                && frustum.isVisible(
                        e.getBoundingBox()
                                .inflate(
                                        switch (e.art()) {
                                            case BLASPHEMOUS_LANCE -> 18;
                                            case LIONS_BLOOD_ROAR ->
                                                    UltimateArt.roarRadius(e.rank()) + 1;
                                            default -> 9;
                                        }));
    }

    @Override
    public ResourceLocation getTextureLocation(UltimateCast entity) {
        return SURFACE;
    }
}
