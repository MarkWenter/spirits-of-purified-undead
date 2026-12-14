package dev.purifiedundead.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import dev.purifiedundead.blightedarmaments.SiegridFlail;
import dev.purifiedundead.blightedarmaments.SpiritConfig;

import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/** Animates only the summoned copy. The Guardian wave keeps its original baked pose. */
final class SiegridSwingRenderer extends EntityRenderer<SiegridFlail> {
    private static final ResourceLocation SKIN =
            GuardianWaveWeapon.id("textures/effect/guardian_wave/siegrid_flail.png");
    private static final RenderType SOLID = RenderType.entityCutoutNoCull(SKIN);
    private static final RenderType STREAK =
            RenderType.entityTranslucentEmissive(
                    GuardianWaveWeapon.id("textures/effect/siegrid_swing.png"));
    private static final int GRIP_END = 176,
            LINK_FACES = 32,
            LINKS = 8,
            HEAD = GRIP_END + LINKS * LINK_FACES;
    private static final float LENGTH = 22.5F;
    private static final int SAMPLES = 22;
    private static final float[] SIN = new float[SAMPLES + 1], COS = new float[SAMPLES + 1];
    private final List<WeaponMesh.Face> mesh;
    private final boolean articulated;
    private static final ResourceLocation LEADER_SKIN =
            GuardianWaveWeapon.id("textures/effect/chief_flail.png");
    private static final RenderType LEADER_SOLID = RenderType.entityCutoutNoCull(LEADER_SKIN);
    private final List<WeaponMesh.Face> leader;

    static {
        for (int i = 0; i <= SAMPLES; i++) {
            double angle = i * 2.35 / SAMPLES;
            SIN[i] = (float) Math.sin(angle);
            COS[i] = (float) Math.cos(angle);
        }
    }

    SiegridSwingRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        mesh =
                WeaponMesh.load(
                        ctx.getResourceManager(),
                        GuardianWaveWeapon.id("guardian_wave/siegrid_flail.json"));
        articulated = matchesLinks(mesh);
        leader =
                WeaponMesh.load(
                        ctx.getResourceManager(),
                        GuardianWaveWeapon.id("guardian_wave/chief_flail.json"));
    }

    // The stock mesh packs one complete alternating link in each run of 32 faces.
    // A replacement mesh with different topology can still be drawn as one piece.
    private static boolean matchesLinks(List<WeaponMesh.Face> mesh) {
        if (mesh.size() <= HEAD) return false;
        for (int i = GRIP_END; i < HEAD; i++) {
            float center = 10.25F + (i - GRIP_END) / LINK_FACES * 1.12F;
            for (var vertex : mesh.get(i).vertices())
                if (Math.abs(vertex[1] - center) > .84F) return false;
        }
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(SiegridFlail e) {
        return e.leader() ? LEADER_SKIN : SKIN;
    }

    @Override
    public void render(
            SiegridFlail e,
            float yaw,
            float partial,
            PoseStack pose,
            MultiBufferSource buffers,
            int light) {
        float theta = e.angle(partial);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-e.getYRot()));
        // Both frames use +Y as the collision radius and +X as the instantaneous tangent.
        if (e.leader()) {
            pose.mulPose(Axis.XP.rotationDegrees(SiegridFlail.LEADER_TILT));
            pose.mulPose(Axis.YP.rotationDegrees(theta));
            pose.mulPose(Axis.XP.rotationDegrees(90));
            float unit = e.radius() / 88F;
            pose.scale(unit, unit, unit);
            var solid = buffers.getBuffer(LEADER_SOLID);
            // Only the articulated middle sags. Both the pivot and the head stay on their orbit.
            for (var face : leader) {
                var n = face.normal();
                for (var p : face.vertices()) {
                    float offset = Math.max(0, Math.min(1, (p[1] - 11) / 70F));
                    float bend = 4 * offset * (1 - offset);
                    point(
                            solid,
                            pose.last(),
                            p[0] - 3.35F * bend,
                            p[1],
                            p[2] - 2.7F * bend,
                            p[3],
                            p[4],
                            255,
                            n.x,
                            n.y,
                            n.z);
                }
            }
            float k = 88 / LENGTH;
            pose.scale(k, k, k);
            var trace = buffers.getBuffer(STREAK);
            float fade = Math.min(1, theta / 112F);
            ribbon(pose.last(), trace, fade, false);
            ribbon(pose.last(), trace, fade, true);
            pose.popPose();
            return;
        }
        if (e.vertical()) {
            pose.mulPose(Axis.XP.rotationDegrees(90 - theta));
            pose.mulPose(Axis.YP.rotationDegrees(90));
        } else {
            pose.mulPose(Axis.YP.rotationDegrees(theta));
            pose.mulPose(Axis.XP.rotationDegrees(90));
        }
        float scale = SpiritConfig.FLAIL_REACH / LENGTH;
        pose.scale(scale, scale, scale);
        var solid = buffers.getBuffer(SOLID);
        if (articulated) articulate(pose, solid, (float) Math.toRadians(theta));
        else part(pose.last(), solid, 0, mesh.size());
        var lightTrail = buffers.getBuffer(STREAK);
        float fade = Math.min(1F, Math.max(0, theta / 105F));
        ribbon(pose.last(), lightTrail, fade, false);
        ribbon(pose.last(), lightTrail, fade, true);
        pose.popPose();
    }

    private void articulate(PoseStack pose, VertexConsumer v, float angle) {
        // The grip leads the rotating weight. A bowed centreline fixes both ends, each ring
        // follows its tangent as a rigid body. Air and ground casts use the same local frame.
        float lead = 1.7F + .36F * (float) Math.cos(angle);
        float sag = 1.68F + .35F * (float) Math.sin(angle - .6F);
        pose.pushPose();
        pose.mulPose(Axis.ZP.rotation((float) -Math.atan2(lead, 9.55F)));
        part(pose.last(), v, 0, GRIP_END);
        pose.popPose();
        for (int j = 0; j < LINKS; j++) {
            float y = 10.25F + j * 1.12F;
            float t = (y - 9.55F) / 9.15F;
            float offset = lead * (1 - t) - sag * (float) Math.sin(Math.PI * t);
            float slope = -(lead + sag * (float) (Math.PI * Math.cos(Math.PI * t))) / 9.15F;
            pose.pushPose();
            pose.translate(offset, y - .13F * (1 - t), 0);
            pose.mulPose(Axis.ZP.rotation((float) -Math.atan(slope)));
            pose.translate(0, -y, 0);
            part(pose.last(), v, GRIP_END + LINK_FACES * j, GRIP_END + LINK_FACES * (j + 1));
            pose.popPose();
        }
        part(pose.last(), v, HEAD, mesh.size());
    }

    private void part(PoseStack.Pose pose, VertexConsumer out, int start, int end) {
        for (int i = start; i < end; i++) {
            var face = mesh.get(i);
            var n = face.normal();
            for (float[] p : face.vertices())
                point(out, pose, p[0], p[1], p[2], p[3], p[4], 255, n.x, n.y, n.z);
        }
    }

    // Crossed ribbons keep the stroke visible even from the edge of the orbit.
    private static void ribbon(PoseStack.Pose p, VertexConsumer v, float fade, boolean edge) {
        for (int i = 0; i < SAMPLES; i++) {
            vertex(p, v, i, -1, fade, edge);
            vertex(p, v, i, 1, fade, edge);
            vertex(p, v, i + 1, 1, fade, edge);
            vertex(p, v, i + 1, -1, fade, edge);
        }
    }

    private static void vertex(
            PoseStack.Pose p, VertexConsumer v, int i, int sign, float fade, boolean edge) {
        float t = i / (float) SAMPLES;
        float width = (1 - t) * sign * (edge ? 2.26F : 3.3F);
        float radius = LENGTH + (edge ? 0 : width);
        int alpha = Math.round((edge ? 206 : 240) * fade * (1 - t));
        point(
                v,
                p,
                -radius * SIN[i],
                radius * COS[i],
                edge ? width : 0,
                t,
                sign == 1 ? .98F : .02F,
                alpha,
                0,
                0,
                1);
    }

    private static void point(
            VertexConsumer v,
            PoseStack.Pose p,
            float x,
            float y,
            float z,
            float u,
            float t,
            int alpha,
            float nx,
            float ny,
            float nz) {
        v.vertex(p.pose(), x, y, z)
                .color(255, 255, 255, alpha)
                .uv(u, t)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT)
                .normal(p.normal(), nx, ny, nz)
                .endVertex();
    }
}
