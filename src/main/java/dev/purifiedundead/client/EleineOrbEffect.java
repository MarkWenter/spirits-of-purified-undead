package dev.purifiedundead.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.purifiedundead.entity.EleineMagicOrbEntity;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Three rows of looping flame, then a ribbon profile and a loose violet spark. */
final class EleineOrbEffect {
    static final ResourceLocation ATLAS = ResourceLocation.fromNamespaceAndPath(
            "purified_undead", "textures/entity/eleine_orb.png");
    private static final RenderType TYPE = RenderType.entityTranslucentEmissive(ATLAS);
    private static final float TILE = .25F;
    private static final float LENGTH = 1.85F;
    private static final float SPACING = .35F;

    private EleineOrbEffect() {}

    static void draw(EleineMagicOrbEntity orb, float partial, PoseStack poses,
                     MultiBufferSource buffers, Camera camera, Quaternionf rotation) {
        Vec3 origin = orb.effectPosition(partial);
        Vec3 eye = camera.getPosition().subtract(origin);
        // The projectile spawns just in front of the caster's eyes.
        float visibility = fade((float) eye.length());
        if (visibility <= 0) return;
        poses.pushPose();
        try {
            // The dispatcher already translated to the raw packet-interpolated position.
            poses.translate(origin.x - Mth.lerp(partial, orb.xOld, orb.getX()),
                    origin.y - Mth.lerp(partial, orb.yOld, orb.getY()),
                    origin.z - Mth.lerp(partial, orb.zOld, orb.getZ()));
            // 1.20's camera has +X to the left. Match the atlas and 1.21's screen-right basis.
            Quaternionf basis = new Quaternionf(rotation).rotateY(Mth.PI);
            poses.mulPose(basis);
            Matrix4f matrix = poses.last().pose();
            VertexConsumer out = buffers.getBuffer(TYPE);
            Quaternionf inverse = basis.conjugate();
            Vector3f toEye = eye.toVector3f().rotate(inverse);
            float age = orb.tickCount + partial;
            trail(orb, age, origin, toEye, inverse, matrix, out);

            // The flame's long tongue points back along the projected flight direction.
            Vector3f back = orb.getDeltaMovement().toVector3f().negate().rotate(inverse);
            float projected = Mth.sqrt(back.x * back.x + back.y * back.y);
            int frame = (int) (age * 1.5F) % 12;
            float radius = .46F * (.6F + .4F * visibility);
            float dx = projected < .032F ? radius : radius * back.x / projected;
            float dy = projected < .032F ? 0 : radius * back.y / projected;
            sprite(out, matrix, 0, 0, 0, dx, dy,
                    (frame % 4) * TILE, (frame / 4) * TILE, visibility);
        } finally {
            poses.popPose();
        }
    }

    private static float fade(float distance) {
        return Mth.clamp((distance - .4F) / .85F, 0, 1);
    }

    private static void trail(EleineMagicOrbEntity orb, float age, Vec3 origin, Vector3f eye,
                              Quaternionf inverse, Matrix4f matrix, VertexConsumer out) {
        var history = orb.trailPositions();
        Vector3f a = new Vector3f(), b = new Vector3f();
        float length = 0, spark = .24F + SPACING * Mth.frac(age * .34F);
        final float start = .14F;
        for (int i = 0; i < history.size() && length < LENGTH; i++) {
            Vec3 q = history.get(i);
            b.set((float) (q.x - origin.x), (float) (q.y - origin.y), (float) (q.z - origin.z))
                    .rotate(inverse);
            float step = b.distance(a);
            if (step < .001F) continue;
            if (step > 1.5F) break; // Never bridge a position correction.
            // Clip the first and last segments so depth sorting cannot stripe the white core.
            if (length + step <= start) {
                length += step;
                a.set(b);
                continue;
            }
            if (length < start) {
                a.lerp(b, (start - length) / step);
                step -= start - length;
                length = start;
            }
            if (length + step > LENGTH) {
                b.lerp(a, 1 - (LENGTH - length) / step);
                step = LENGTH - length;
            }
            float end = length + step;
            float dx = b.x - a.x, dy = b.y - a.y;
            float projected = Mth.sqrt(dx * dx + dy * dy);
            float opacity = fade(eye.distance(a)) * (1 - length / LENGTH);
            float next = fade(eye.distance(b)) * Math.max(0, 1 - end / LENGTH);
            if (projected > .001F) {
                float nx = -dy / projected, ny = dx / projected;
                float wa = .105F * (1 - length / LENGTH), wb = .105F * Math.max(0, 1 - end / LENGTH);
                float side = .56F * Math.min(1, projected / step);
                vertex(out, matrix, a.x + nx*wa, a.y + ny*wa, a.z, .04F, .75F, opacity*side);
                vertex(out, matrix, a.x - nx*wa, a.y - ny*wa, a.z, .04F, .999F, opacity*side);
                vertex(out, matrix, b.x - nx*wb, b.y - ny*wb, b.z, .21F, .999F, next*side);
                vertex(out, matrix, b.x + nx*wb, b.y + ny*wb, b.z, .21F, .75F, next*side);

                // Space the embers by distance, independent of render and server tick rates.
                while (spark < end && spark < LENGTH) {
                    float t = (spark - length) / step;
                    float drift = .045F * Mth.sin(spark * 11 - age * .42F);
                    float glow = Mth.lerp(t, opacity, next);
                    sprite(out, matrix, a.x + t*dx + drift*nx, a.y + t*dy + drift*ny,
                            Mth.lerp(t, a.z, b.z), .035F + .075F * glow, 0,
                            .25F, .75F, Math.min(1, glow*1.7F) * Math.min(1, projected / step));
                    spark += SPACING;
                }
            }
            while (spark < end) spark += SPACING;
            a.set(b);
            length = end;
        }
    }

    private static void sprite(VertexConsumer out, Matrix4f m, float x, float y, float z,
                               float dx, float dy, float u, float v, float alpha) {
        vertex(out, m, x-dx+dy, y-dy-dx, z, u, v+TILE, alpha);
        vertex(out, m, x+dx+dy, y+dy-dx, z, u+TILE, v+TILE, alpha);
        vertex(out, m, x+dx-dy, y+dy+dx, z, u+TILE, v, alpha);
        vertex(out, m, x-dx-dy, y-dy+dx, z, u, v, alpha);
    }

    private static void vertex(VertexConsumer out, Matrix4f m, float x, float y, float z,
                               float u, float v, float alpha) {
        EffectVertex.write(out, m, x, y, z)
                .color(255, 255, 255, Math.round(255 * alpha))
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(15728880)
                .normal(0, 1, 0)
                .endVertex();
    }
}
