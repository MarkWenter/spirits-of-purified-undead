package dev.purifiedundead.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;

/** Closed, tapered wind bands in sword-local space. The animated vortex bone supplies the rotation. */
final class GuardianVortex {
    // Sample the 64px atlas's brightest steel. Keep wind and flecks in the same translucent batch.
    private static final float U = 62.5f / 64, V = 43.5f / 64;
    private static final Strip[] WIND = {
            new Strip(43, 0, 1, 0, 0, 1),
            new Strip(7, .075, .255, .34, -.51, .25),
            new Strip(6, .405, .57, .31, .43, .22),
            new Strip(6, .705, .894, .28, -.36, .28)
    };

    private GuardianVortex() {}

    static void draw(Matrix4f pose, VertexConsumer out, int light, int overlay) {
        for (Strip s : WIND) s.draw(pose, out, light, overlay);
    }

    private record Point(float x, float y, float z, int color, int opacity) {
        void emit(Matrix4f pose, VertexConsumer out, int light, int overlay) {
            out.vertex(pose, x, y, z).color(color >> 16, color >> 8 & 255, color & 255, opacity)
                    .uv(U, V).overlayCoords(overlay).uv2(light).normal(0, 1, 0).endVertex();
        }
    }

    // A triangular cross section keeps an edge visible when looking straight along the blade.
    // Each span shares both its position and colour with the next. Build once, never per frame.
    private static final class Strip {
        private final Point[] mesh;

        Strip(int spans, double start, double end, double offset, double lift, double size) {
            mesh = new Point[3 * (spans + 1)];
            for (int i = 0; i <= spans; i++) {
                double u = (double)i / spans;
                double t = start + (end - start) * u;
                double angle = 2 * Math.PI * (2.87 * t - .09);
                double radius = 2.48 - 1.26 * t + .21 * Math.sin(angle * 1.6) + offset;
                double y = 8.58 + 18.68 * t + lift;
                double taper = Math.min(1, Math.min(u * 7, (1 - u) * 8));
                double width = size * taper * (.48 + .18 * Math.cos(2 * angle) - .12 * t);
                int alpha = (int)(taper * 212);
                boolean ember = i % 13 == 3 || i % 13 == 4;
                mesh[3*i] = point(angle, radius + width * .46, y - width * .45, 0x392a42, alpha * 3 / 4);
                mesh[3*i+1] = point(angle, radius, y + width * .64, ember ? 0xff647e : 0xfff9ff, alpha);
                mesh[3*i+2] = point(angle, radius - width * .50, y - width * .35, 0x75647d, alpha * 2 / 3);
            }
        }

        private static Point point(double theta, double r, double y, int color, int alpha) {
            return new Point((float)(r * Math.cos(theta) / 16), (float)(y / 16),
                    (float)(r * Math.sin(theta) / 16), color, alpha);
        }

        void draw(Matrix4f pose, VertexConsumer out, int light, int overlay) {
            for (int i = 0; i < mesh.length - 3; i += 3) {
                for (int k = 0; k < 3; k++) {
                    int a = i + k, b = i + (k + 1) % 3;
                    mesh[a].emit(pose, out, light, overlay);
                    mesh[b].emit(pose, out, light, overlay);
                    mesh[b+3].emit(pose, out, light, overlay);
                    mesh[a+3].emit(pose, out, light, overlay);
                }
            }
        }
    }
}
