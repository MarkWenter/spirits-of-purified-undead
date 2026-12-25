package dev.purifiedundead.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.purifiedundead.combat.FerinBladeTrajectory;
import dev.purifiedundead.combat.FerinFlightMotion;
import dev.purifiedundead.entity.FerinEntity;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Camera-facing plumes left at world positions, independent of Lily's rig and of ring spin. */
final class LilyFeatherWake {
    private static final ResourceLocation ATLAS = ResourceLocation.fromNamespaceAndPath(
            "purified_undead", "textures/entity/lily/featherlight.png");
    private static final int COUNT = 6;
    private record Plume(Vec3 position, int born, double angle) {}
    // Each value retains coordinates only, never its entity or client level.
    private final Map<FerinEntity, Plume[]> history = new WeakHashMap<>();

    void render(FerinEntity blade, PoseStack poses, MultiBufferSource buffers,
            double age, float partial, double x, double y, double z) {
        int life = blade.flightLifetime();
        if (age < 0 || age >= life) return;
        int tick = (int) age;
        Plume[] trail = history.computeIfAbsent(blade, ignored -> new Plume[COUNT]);
        Plume last = trail[tick % COUNT];
        if (last == null || last.born != tick) {
            // Reconstruct a short initial trace when first seen in mid-flight.
            // Thereafter leave one world-space anchor per observed tick. Camera
            // passes, high frame rates and lag do not increase the density.
            var basis = FerinFlightMotion.basis(blade.visualHeading(partial));
            var center = blade.predictedFlightPosition(partial);
            double speed = Math.min(1.6, center.distanceTo(blade.releasePosition()) / Math.max(.01, age));
            int first = trail[(tick + COUNT - 1) % COUNT] == null ? Math.max(0, tick - 4) : tick;
            for (int i = first; i <= tick; i++) {
                Plume old = trail[i % COUNT];
                if (old != null && old.born == i) continue;
                double phase = (i * .618034 + blade.getStage() * .13) % 1;
                double spread = .26 + .46 * phase;
                double p = FerinBladeTrajectory.progress(blade.getStage(), 1 + i) * spread;
                var tip = FerinBladeTrajectory.blade(blade.getStage(), p, 0).tip();
                double radius = .49 + .24 * Math.cos(i * 2.4);
                var point = basis.point(center, tip.right() * radius,
                        1.05 + (tip.up() - 1.05) * radius,
                        tip.forward() * radius - .28 - speed * (age - i));
                trail[i % COUNT] = new Plume(point, i, phase * Math.PI * 2);
            }
        }
        var out = buffers.getBuffer(RenderType.entityTranslucentEmissive(ATLAS));
        var camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        for (Plume plume : trail) {
            if (plume == null) continue;
            double t = (age - plume.born) / COUNT;
            if (t <= 0 || t >= 1) continue;
            double flutter = plume.angle + 3.8 * t;
            double opacity = Math.min(1, (life - age) * .65) * Math.min(1, t * 8) * (1 - t*t);
            int alpha = (int)(250 * opacity);
            if (alpha < 8 || plume.position.distanceToSqr(camera.getPosition()) < .36) continue;
            poses.pushPose();
            try {
                poses.translate(plume.position.x - x + .21 * t * Math.sin(flutter),
                        plume.position.y - y + .12 * Math.sin(4*t) - .46*t*t,
                        plume.position.z - z + .21 * t * Math.cos(flutter));
                poses.mulPose(camera.rotation());
                poses.mulPose(com.mojang.math.Axis.ZP.rotation((float)(plume.angle + 1.6*t)));
                float size = (float)((.47 + .085 * Math.sin(plume.angle)) * (1 - .35*t));
                poses.scale(size, size * (float)(.81 + .19*Math.sin(flutter)), size);
                Matrix4f pose = poses.last().pose();
                // The first two cells are the large and small flight feathers.
                float u = plume.born % 3 == 1 ? .25f : 0;
                corner(out, pose, -1, -1, u+.002f, .248f, alpha);
                corner(out, pose,  1, -1, u+.248f, .248f, alpha);
                corner(out, pose,  1,  1, u+.248f, .002f, alpha);
                corner(out, pose, -1,  1, u+.002f, .002f, alpha);
            } finally {
                poses.popPose();
            }
        }
    }

    private static void corner(VertexConsumer out, Matrix4f pose, float x, float y,
            float u, float v, int alpha) {
        out.vertex(pose, x, y, 0).color(255, 255, 255, alpha).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xf000f0).normal(0, 0, 1).endVertex();
    }
}
