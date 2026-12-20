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
    private final EnumMap<UltimateArt, UltimateMesh> meshes = new EnumMap<>(UltimateArt.class);
    private final Map<String, RenderType> sprites = new HashMap<>();
    private final Matrix4f transform = new Matrix4f();
    private final Matrix4f composed = new Matrix4f();

    private static ResourceLocation resource(String path) {
        return ResourceLocation.fromNamespaceAndPath("purified_undead", path);
    }

    private static final ResourceLocation SURFACE = resource("textures/ultimate/surface.png");
    private static final ResourceLocation WAVE = resource("textures/ultimate/wave_membrane.png");
    private static final float[] SCALE = {
        .18F,
        1F,
        UltimatePlayback.LANCE_SCALE,
        .195F,
        .36F,
        .083F,
        .125F,
        UltimatePlayback.TALON_SCALE
    };

    public UltimateRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    private static UltimateMesh load(UltimateArt art) {
        var id = resource("ultimates/" + art.id + ".gz");
        try (var stream = Minecraft.getInstance().getResourceManager().open(id);
                var in =
                        new DataInputStream(new BufferedInputStream(new GZIPInputStream(stream)))) {
            return UltimateMesh.read(in);
        } catch (IOException problem) {
            com.mojang.logging.LogUtils.getLogger()
                    .error("Cannot load ultimate effect {}", id, problem);
            return new UltimateMesh(1, List.of());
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
                art == UltimateArt.WOLF_SLAM
                        ? UltimatePlayback.wolfSeconds(age, e.rank())
                        : age / 20F;
        float frame = Math.min(mesh.frames() - 1, seconds * 30);
        int f = (int) frame, next = Math.min(f + 1, mesh.frames() - 1);
        p.pushPose();
        try {
            if (art == UltimateArt.BLIGHTED_ORBS) orbWake(e, p.last().pose(), buffers);
            p.mulPose(Axis.YP.rotationDegrees(-90 - e.getYRot()));
            float scale =
                    art == UltimateArt.LIONS_BLOOD_ROAR
                            ? UltimateArt.roarRadius(e.rank()) / UltimatePlayback.ROAR_RADIUS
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
            boolean nearCast =
                    (art == UltimateArt.BLASPHEMOUS_LANCE
                                    || art == UltimateArt.CLEANSING_NEEDLE_RAIN)
                            && Minecraft.getInstance()
                                            .gameRenderer
                                            .getMainCamera()
                                            .getPosition()
                                            .distanceToSqr(e.getX(), e.getY(), e.getZ())
                                    < 10.24;
            for (int partIndex = 0; partIndex < mesh.parts().size(); partIndex++) {
                var part = mesh.parts().get(partIndex);
                // Each of the four domes owns a membrane and a rim in the baked file.
                float opacity =
                        art == UltimateArt.LIONS_BLOOD_ROAR && mesh.parts().size() == 8
                                ? UltimatePlayback.roarOpacity(age, partIndex / 2)
                                : 1;
                if (opacity <= 0) continue;
                var pose = part.frames()[f];
                if (Math.abs(pose.determinant3x3()) < .000001F
                        && Math.abs(part.frames()[next].determinant3x3()) < .000001F) continue;
                transform.set(pose).lerp(part.frames()[next], frame - f);
                p.last().pose().mul(transform, composed);
                int alpha =
                        (int)
                                (opacity
                                        * switch (part.surface()) {
                                            case 1 -> 120;
                                            case 2 -> 184;
                                            case 3 -> nearCast ? 35 : 160;
                                            default -> nearCast ? nearAlpha(art, partIndex) : 255;
                                        });
                var out =
                        buffers.getBuffer(
                                alpha == 255 && part.surface() == 0
                                        ? RenderType.entityCutoutNoCull(SURFACE)
                                        : RenderType.entityTranslucent(
                                                part.surface() == 1 ? WAVE : SURFACE));
                float[] v = part.vertices();
                var mat = composed;
                for (int k : part.corners()) {
                    int j = k * 5;
                    vertex(out, mat, v[j], v[j + 1], v[j + 2], v[j + 3], v[j + 4], alpha);
                }
            }
            layers(art, seconds, age, p, buffers, e);
        } finally {
            p.popPose();
        }
    }

    // Keep the sightline open through the wide rolling blade and beam. Preserve the
    // contrast of the four launch ports and the projectiles crossing them.
    private static int nearAlpha(UltimateArt art, int partIndex) {
        if (art == UltimateArt.CLEANSING_NEEDLE_RAIN) return partIndex == 0 ? 48 : 255;
        return partIndex == 11 ? 25 : 62;
    }

    // Use the last observed displacement, including turns. No prediction, extra
    // entity, history buffer or world search is needed for these two tapering fins.
    private static void orbWake(UltimateCast orb, Matrix4f pose, MultiBufferSource buffers) {
        float x = (float) (orb.xo - orb.getX()),
                y = (float) (orb.yo - orb.getY()),
                z = (float) (orb.zo - orb.getZ());
        float length2 = x * x + y * y + z * z;
        if (!(length2 > .0004F && length2 < 4F)) return;
        float length = (float) Math.sqrt(length2);
        x /= length;
        y /= length;
        z /= length;
        float horizontal = (float) Math.sqrt(x * x + z * z);
        float nx = horizontal > .001F ? z / horizontal : 1;
        float nz = horizontal > .001F ? -x / horizontal : 0;
        var out = buffers.getBuffer(RenderType.entityTranslucent(SURFACE));
        float reach = Math.min(1.15F, length * 1.75F);
        wakeFin(out, pose, x, y, z, nx, 0, nz, reach);
        wakeFin(out, pose, x, y, z, y * nz, z * nx - x * nz, -y * nx, reach * .83F);
    }

    private static void wakeFin(
            VertexConsumer out,
            Matrix4f m,
            float x,
            float y,
            float z,
            float u,
            float v,
            float w,
            float reach) {
        vertex(
                out,
                m,
                x * .12F - u * .14F,
                y * .12F - v * .14F,
                z * .12F - w * .14F,
                .67F,
                .14F,
                173);
        vertex(
                out,
                m,
                x * .12F + u * .14F,
                y * .12F + v * .14F,
                z * .12F + w * .14F,
                .69F,
                .14F,
                173);
        vertex(
                out,
                m,
                x * reach + u * .014F,
                y * reach + v * .014F,
                z * reach + w * .014F,
                .69F,
                .19F,
                0);
        vertex(
                out,
                m,
                x * reach - u * .014F,
                y * reach - v * .014F,
                z * reach - w * .014F,
                .67F,
                .19F,
                0);
    }

    private void layers(
            UltimateArt art,
            float t,
            float age,
            PoseStack p,
            MultiBufferSource b,
            UltimateCast cast) {
        switch (art) {
            case THORN_CLEAVE -> {
                float hit = t - UltimatePlayback.THORN_CONTACT;
                sheet("bramble", hit, .62F, p, b, 16, .18F, 0, 23, 23, 0, 0);
                sheet("ash", hit - .03F, .57F, p, b, 16, 4 * t, 0, 12, 8, 2, 0);
            }
            case LIONS_BLOOD_ROAR -> {
                for (int i = 0; i < 4; i++) {
                    float u = (age - 6 * (i + 1)) / 12;
                    if (u < 0 || u >= 1) continue;
                    float size = 2 * UltimatePlayback.ROAR_RADIUS * Math.min(1, .23F + 1.50F * u);
                    sheet("pressure", u, 1, p, b, 0, .22F, 0, size, size, 0, i * 35);
                }
            }
            case BLASPHEMOUS_LANCE -> {
                sheet("corona", t - .06F, 1.44F, p, b, 5, 12, 0, 14, 14, 1, 200 * t);
                if (age >= 30 && age < 110) {
                    float pulse = (age - 30) % 10 / 10;
                    sheet("corona", pulse, 1, p, b, 5, 12, 0, 13, 13, 1, 140 * t);
                    sheet(
                            "corona",
                            pulse,
                            1,
                            p,
                            b,
                            5 + 16 / UltimatePlayback.LANCE_SCALE * pulse,
                            12,
                            0,
                            9,
                            9,
                            1,
                            180 * t);
                }
            }
            case CLEANSING_NEEDLE_RAIN -> {
                sheet("wheel", t, 1.42F, p, b, 9, 11, .3F, 18, 18, 2, -900 * t);
                if (age < 27)
                    sheet("wheel", age % 3 / 3, 1, p, b, 9, 11, 0, 9, 9, 1, t * 649.35217F);
            }
            case BLIGHTED_HOWL -> {
                sheet("pressure", t - .04F, 1.66F, p, b, 0, .24F, 0, 26, 26, 0, 0);
                float u = (t - .41F) / 1.32F;
                if (u <= 0 || u >= 1) break;
                for (int i = 0; i < 13; i++) {
                    double a = i * Math.PI * 2 / 13;
                    float h = (11 + i * 7 % 8) * Math.min(1, Math.min(u * 7, (1 - u) * 4));
                    sheet(
                            "balefire",
                            (u * 3 + i * .17F) % 1,
                            1,
                            p,
                            b,
                            (float) Math.cos(a) * 12.45F,
                            h * .5F,
                            (float) Math.sin(a) * 12.45F,
                            7,
                            h,
                            3,
                            90 - i * 360F / 13);
                }
            }
            case BLIGHTED_ORBS -> {
                float phase = (t + cast.index() * .03F) % .55F;
                sheet("coagulate", phase, .55F, p, b, 0, 0, 0, 13, 13, 2, t * 90);
                sheet("coagulate", phase, .55F, p, b, 0, 0, 0, 12, 12, 1, -t * 90);
            }
            case WOLF_SLAM -> {
                float hit = t - UltimatePlayback.WOLF_CONTACT;
                sheet("rake", hit, .65F, p, b, 20, .24F, 0, 20, 15, 0, 0);
                sheet("ash", hit - .025F, .58F, p, b, 16 + 6 * t, 3 * t, 0, 10, 6, 2, 0);
                if (age >= 3 && age < 3 * cast.rank()) {
                    float pulse = age % 3 / 3;
                    sheet("rake", pulse, 1, p, b, 16 + 5 * pulse, .40F, 0, 14, 12, 0, 0);
                }
            }
            case WRAITH_TALONS -> {
                for (int i = 0; i < 5; i++) {
                    float since = (age - 8 - 2 * i) / 20;
                    sheet(
                            "puncture",
                            since,
                            .50F,
                            p,
                            b,
                            UltimatePlayback.talonX(i),
                            .49F,
                            UltimatePlayback.talonZ(i),
                            8,
                            7,
                            0,
                            i * 24);
                }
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
                                            case CLEANSING_NEEDLE_RAIN -> 11;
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
