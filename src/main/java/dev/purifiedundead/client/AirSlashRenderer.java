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
    private static final Blade CLAW = new Blade(14);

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
        // Dim only the owner's view, so the spiral and the upward fan never obscure aiming.
        float fade = sat((1 - t) * 3.45F) * (inside ? .31F : 1F);
        float open = 1 - sq(1 - sat(t * 4.7F));
        if (fin) {
            pose.mulPose(Axis.XP.rotationDegrees(e.getXRot()));
            surge(pose, buffers.getBuffer(METAL), t, open, fade);
            return;
        }
        // Obtain one buffer per pass, never one buffer per facet.
        for (int pass = 0; pass < 2; pass++) {
            boolean ghost = pass == 0;
            var out = buffers.getBuffer(ghost ? echo : METAL);
            fans(pose, out, t, open, fade, ghost, inside);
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

    // A hollow corkscrew follows the pitch of the actual dash. Leave the sight line open.
    private static void surge(PoseStack pose, VertexConsumer out, float t, float open, float fade) {
        pose.mulPose(Axis.ZP.rotationDegrees(-480 * t));
        float r = .78F + .22F * open;
        pose.scale(r, r, 1);
        for (int arm = 0; arm < 3; arm++) {
            pose.mulPose(Axis.ZP.rotationDegrees(120));
            var p = pose.last();
            for (int j = 0; j < 24; j++) {
                int k = j + 1;
                for (int band = 0; band < 2; band++) {
                    coil(p, out, j, band, fade);
                    coil(p, out, k, band, fade);
                    coil(p, out, k, band + 1, fade);
                    coil(p, out, j, band + 1, fade);
                }
            }
            for (int i = 0; i < 9; i++) {
                float age = (t + i * .117F) % 1;
                float angle = age * 6.28F;
                float width = 1.02F + .18F * (i % 3);
                shard(
                        p,
                        out,
                        (float) Math.cos(angle) * width,
                        (float) Math.sin(angle) * width,
                        1.3F - 3.1F * age,
                        .037F,
                        .14F + .25F * age,
                        i % 2 == 0 ? 0x76e6ff : 0xe5fcff,
                        fade * (1 - age));
            }
        }
    }

    private static final Point[][] WATER = new Point[25][3];

    static {
        for (int j = 0; j <= 24; j++) {
            float u = j / 24F;
            float v = 4 * u * (1 - u);
            for (int band = 0; band < 3; band++) {
                double angle = u * 7.75 + (band == 0 ? 0 : band == 1 ? .115 : .63) * v;
                double radius = .36 + .84 * Math.sqrt(u) + .07 * band * v;
                WATER[j][band] =
                        new Point(
                                (float) (Math.cos(angle) * radius),
                                (float) (Math.sin(angle) * radius),
                                1.8F - u * 3.92F,
                                band == 0 ? 0xf4ffff : band == 1 ? 0x67dfff : 0x383db6,
                                Math.round(v * (band == 0 ? 235 : band == 1 ? 184 : 12)));
            }
        }
    }

    private static void coil(PoseStack.Pose p, VertexConsumer out, int j, int band, float fade) {
        WATER[j][band].put(p, out, fade);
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
        private final Point[][] slices;
        private final int steps;

        Blade(int steps) {
            this.steps = steps;
            slices = new Point[steps + 1][];
            for (int i = 0; i <= steps; i++) {
                float s = i * 2F / steps - 1;
                float bell = 1 - s * s, width = bell * (1 - .21F * s);
                float x = .29F * s * s + .08F * s;
                float y = 1.31F * s;
                float z = -.46F * s * s + .105F * s;
                float w = (.088F) * width;
                float h = (.096F) * width;
                int lip = 0xff8753, pearl = 0xffffea;
                int shadow = 0x490e23, ridge = 0xe11e30;
                int reflected = 0xff6039;
                // Local profile wraps back to 0. Values 6 and 7 are the two fading wake ridges.
                slices[i] =
                        new Point[] {
                            at(x, y, z, w, 0, lip, 250),
                            at(x, y, z, w * .3F, h, pearl, 255),
                            at(x, y, z, -w * .66F, h * .52F, ridge, 246),
                            at(x, y, z, -w, -h * .45F, shadow, 233),
                            at(x, y, z, w * .14F, -h, reflected, 245),
                            at(x, y, z, w * .56F, -h * .63F, pearl, 255),
                            at(x, y - (.39F * bell), z, -w * 1.8F, -h * 3.4F, ridge, 125),
                            at(x, y - (.69F * bell), z, -w * 2.6F, -h * (4.5F), shadow, 0)
                        };
            }
        }

        private Point at(float x, float y, float z, float side, float depth, int color, int alpha) {
            return new Point(x - side, y, z + depth, color, alpha);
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
            float side = (.5F - edge) * (.52F);
            vertex(
                    p,
                    out,
                    axis.x - side,
                    axis.y,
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
