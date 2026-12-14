package dev.purifiedundead.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.purifiedundead.blightedarmaments.ArsenalCast;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** Air cuts use tapered, closed blade profiles. Only the faint second stroke uses the painted arc. */
final class AirSlashRenderer {
    private AirSlashRenderer() {}

    // Write the shell to the depth buffer. The vanilla cloud pass otherwise draws through it.
    private static final RenderType METAL =
            RenderType.entityTranslucent(
                    ResourceLocation.fromNamespaceAndPath(
                            "purified_undead", "textures/entity/ferin_slash_white.png"));
    private static final Blade FIN = new Blade(true, 20);
    private static final Blade CLAW = new Blade(false, 14);

    static void draw(
            ArsenalCast e,
            float partial,
            PoseStack pose,
            MultiBufferSource buffers,
            RenderType echo) {
        boolean fin = e.form() == ArsenalCast.FIN;
        var player = e.owner();
        boolean inside =
                player != null
                        && player == Minecraft.getInstance().getCameraEntity()
                        && Minecraft.getInstance().options.getCameraType().isFirstPerson();
        if (player != null) {
            // Follow the rendered hands even when the player and the cast receive different
            // position packets.
            double dx = lerp(player.xo - e.xo, player.getX() - e.getX(), partial);
            double dy = lerp(player.yo - e.yo, player.getY() - e.getY(), partial);
            double dz = lerp(player.zo - e.zo, player.getZ() - e.getZ(), partial);
            if (dx * dx + dy * dy + dz * dz <= 144)
                pose.translate(dx, dy + player.getBbHeight() * .55, dz);
        }
        pose.mulPose(Axis.YP.rotationDegrees(-e.getYRot()));
        float t = sat((e.tickCount + partial) / Math.max(1, e.life()));
        if (t >= 1) return;
        // Dim only the owner's view, so the cross and the upward fan never obscure aiming.
        float fade = sat((1 - t) * 3.45F) * (inside ? .31F : 1F);
        float open = 1 - sq(1 - sat(t * 4.7F));
        // Obtain one buffer per pass, never one buffer per facet.
        for (int pass = 0; pass < 2; pass++) {
            boolean ghost = pass == 0;
            var out = buffers.getBuffer(ghost ? echo : METAL);
            if (fin) cross(pose, out, t, open, fade, ghost, inside);
            else fans(pose, out, t, open, fade, ghost, inside);
        }
    }

    private static double lerp(double a, double b, float t) {
        return a + (b - a) * t;
    }

    private static float sat(float x) {
        return Math.min(1, Math.max(0, x));
    }

    private static float sq(float x) {
        return x * x;
    }

    private static void cross(
            PoseStack pose,
            VertexConsumer out,
            float t,
            float open,
            float fade,
            boolean ghost,
            boolean inside) {
        float reach = .69F + .31F * open;
        for (int i = 0; i < 2; i++) {
            float sign = i == 0 ? -1 : 1;
            pose.pushPose();
            pose.translate(0, .16F - .3F * t, 1.59F + .14F * open + sign * .074F);
            pose.mulPose(Axis.ZP.rotationDegrees(sign * (57 - 12 * open - 8 * t)));
            pose.scale(reach, 1, 1);
            if (ghost) {
                pose.translate(0, -.15F - .24F * t, -.28F - .46F * t);
                FIN.echo(pose.last(), out, fade * .52F);
            } else {
                FIN.draw(pose.last(), out, fade, inside);
                // Short chips break off at the two trailing tips of each fin.
                for (int j = 0; j < 6; j++) {
                    float age = (t + j * .161F) % 1;
                    int side = (j & 1) * 2 - 1;
                    float x = side * (.96F + .12F * (j % 3) + age * .39F);
                    shard(
                            pose.last(),
                            out,
                            x,
                            .04F - .19F * (j % 3),
                            -.41F - age * 1.65F,
                            .032F * (1 - age),
                            .13F + .29F * age,
                            j % 3 == 1 ? 0xc389ff : 0x93eaff,
                            fade * (1 - age));
                }
            }
            pose.popPose();
        }
        if (!ghost && !inside && t < .45F) {
            pose.pushPose();
            pose.translate(0, .16F - .3F * t, 1.77F);
            pose.mulPose(Axis.ZP.rotationDegrees(t * 54));
            float bloom = sat(1 - t / .45F);
            for (int i = 0; i < 2; i++) {
                pose.mulPose(Axis.YP.rotationDegrees(90));
                shard(pose.last(), out, 0, 0, 0, .077F * bloom, .65F * bloom, 0xffefff, bloom);
            }
            pose.popPose();
        }
    }

    private static void fans(
            PoseStack pose,
            VertexConsumer out,
            float t,
            float open,
            float fade,
            boolean ghost,
            boolean inside) {
        float lift = 1 - sq(1 - t);
        for (int fan = 0; fan < 3; fan++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(120 * fan - 34 + lift * 66));
            for (int i = -1; i <= 1; i++) {
                // A slight delay and splay separate the three talons in every rake.
                float phase = sat(1.11F * t - .055F * (i + 1));
                float strength = fade * sat((1 - phase) * 4);
                if (strength <= 0) continue;
                pose.pushPose();
                pose.translate(
                        .342F * i,
                        -.64F + 1.53F * (1 - sq(1 - phase)) - .094F * i,
                        1.26F - .06F * i * i + .08F * open);
                pose.mulPose(Axis.ZP.rotationDegrees(-28 - 5 * i + 10 * phase));
                pose.scale(1, (.57F + .43F * open) * (1 - .1F * i * i), 1);
                if (ghost) {
                    pose.translate(.085F + .13F * phase, -.29F, -.12F);
                    CLAW.echo(pose.last(), out, strength * .46F);
                } else {
                    CLAW.draw(pose.last(), out, strength, inside);
                    if (!inside) {
                        pose.translate(.14F, .94F - .17F * i * i, -.19F);
                        pose.mulPose(Axis.XP.rotationDegrees(73));
                        shard(pose.last(), out, 0, 0, 0, .045F, .22F, 0xffb183, strength);
                        shard(
                                pose.last(),
                                out,
                                -.12F - i * .025F,
                                .17F,
                                phase * 1.1F + .18F,
                                .03F,
                                .19F,
                                0xff4434,
                                strength * (1 - phase));
                    }
                }
                pose.popPose();
            }
            pose.popPose();
        }
    }

    private record Point(float x, float y, float z, int rgb, int alpha) {
        void put(PoseStack.Pose pose, VertexConsumer out, float opacity) {
            vertex(pose, out, x, y, z, rgb, (int) (opacity * alpha), .5F, .5F);
        }
    }

    /** Precompute the arc in depth, the two bevels and the taper only once per client. */
    private static final class Blade {
        private final boolean fin;
        private final Point[][] slices;
        private final int steps;

        Blade(boolean fin, int steps) {
            this.fin = fin;
            this.steps = steps;
            slices = new Point[steps + 1][];
            for (int i = 0; i <= steps; i++) {
                float s = i * 2F / steps - 1;
                float bell = 1 - s * s, width = bell * (1 - .21F * s);
                float x = fin ? 1.73F * s : .29F * s * s + .08F * s;
                float y = fin ? -.29F * s * s : 1.31F * s;
                float z = fin ? -.65F * s * s : -.46F * s * s + .105F * s;
                float w = (fin ? .158F : .088F) * width;
                float h = (fin ? .145F : .096F) * width;
                int lip = fin ? 0x96e6ff : 0xff8753, pearl = fin ? 0xfffdff : 0xffffea;
                int shadow = fin ? 0x432168 : 0x490e23, ridge = fin ? 0xa371fa : 0xe11e30;
                int reflected = fin ? 0x8cceff : 0xff6039;
                // Local profile wraps back to 0. Values 6 and 7 are the two fading wake ridges.
                slices[i] =
                        new Point[] {
                            at(x, y, z, w, 0, lip, 250),
                            at(x, y, z, w * .3F, h, pearl, 255),
                            at(x, y, z, -w * .66F, h * .52F, ridge, 246),
                            at(x, y, z, -w, -h * .45F, shadow, 233),
                            at(x, y, z, w * .14F, -h, reflected, 245),
                            at(x, y, z, w * .56F, -h * .63F, pearl, 255),
                            at(x, y - (fin ? 0 : .39F * bell), z, -w * 1.8F, -h * 3.4F, ridge, 125),
                            at(
                                    x,
                                    y - (fin ? 0 : .69F * bell),
                                    z,
                                    -w * 2.6F,
                                    -h * (fin ? 8.3F : 4.5F),
                                    shadow,
                                    0)
                        };
            }
        }

        private Point at(float x, float y, float z, float side, float depth, int color, int alpha) {
            return new Point(fin ? x : x - side, fin ? y + side : y, z + depth, color, alpha);
        }

        void draw(PoseStack.Pose p, VertexConsumer out, float alpha, boolean inside) {
            for (int j = 0; j < steps; j++) {
                Point[] a = slices[j], b = slices[j + 1];
                for (int k = 0; k < 6; k++) {
                    int next = k == 5 ? 0 : k + 1;
                    band(p, out, a[k], a[next], b[k], b[next], alpha);
                }
                if (!inside) {
                    band(p, out, a[3], a[6], b[3], b[6], alpha * .81F);
                    band(p, out, a[6], a[7], b[6], b[7], alpha * .8F);
                }
            }
        }

        private static void band(
                PoseStack.Pose p,
                VertexConsumer out,
                Point a,
                Point b,
                Point c,
                Point d,
                float alpha) {
            a.put(p, out, alpha);
            b.put(p, out, alpha);
            d.put(p, out, alpha);
            c.put(p, out, alpha);
        }

        void echo(PoseStack.Pose p, VertexConsumer out, float alpha) {
            for (int i = 0; i < steps; i += 2) {
                echoPoint(p, out, i, 0, alpha);
                echoPoint(p, out, i, 1, alpha);
                echoPoint(p, out, i + 2, 1, alpha);
                echoPoint(p, out, i + 2, 0, alpha);
            }
        }

        private void echoPoint(PoseStack.Pose p, VertexConsumer out, int i, int edge, float alpha) {
            Point axis = slices[i][0];
            float side = (.5F - edge) * (fin ? .98F : .52F);
            vertex(
                    p,
                    out,
                    fin ? axis.x : axis.x - side,
                    fin ? axis.y + side : axis.y,
                    axis.z,
                    0xffffff,
                    (int) (255 * alpha),
                    i / (float) steps,
                    edge);
        }
    }

    private static void shard(
            PoseStack.Pose pose,
            VertexConsumer out,
            float x,
            float y,
            float z,
            float w,
            float length,
            int rgb,
            float alpha) {
        int a = (int) (255 * alpha);
        for (int j = 0; j < 2; j++) {
            float dx = j == 0 ? w : 0, dy = j == 0 ? 0 : w;
            vertex(pose, out, x, y, z + length, 0xffffff, 0, .5F, .5F);
            vertex(pose, out, x + dx, y + dy, z, rgb, a, .5F, .5F);
            vertex(pose, out, x, y, z - length, rgb, 0, .5F, .5F);
            vertex(pose, out, x - dx, y - dy, z, 0xffffff, a, .5F, .5F);
        }
    }

    private static void vertex(
            PoseStack.Pose p,
            VertexConsumer v,
            float x,
            float y,
            float z,
            int rgb,
            int a,
            float u,
            float t) {
        int r = rgb >>> 16, g = rgb >>> 8 & 255, b = rgb & 255;
        v.vertex(p.pose(), x, y, z)
                .color(r, g, b, a)
                .uv(u, t)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT)
                .normal(0, 1, 0)
                .endVertex();
    }
}
