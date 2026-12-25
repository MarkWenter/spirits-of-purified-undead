package dev.purifiedundead.client;

import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import dev.purifiedundead.blightedarmaments.PhantomStrike;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import org.joml.Matrix4f;
import java.io.*;
import java.util.List;
import java.util.zip.GZIPInputStream;

/** Short clips exported from Blockbench at 30 fps. No client damage or hit packets. */
final class SpiritEffectRenderer<T extends Entity> extends EntityRenderer<T> {
    private static final ResourceLocation SURFACE = id("textures/effect/spirit_palette.png");
    private final UltimateMesh[] meshes;
    private final net.minecraft.world.item.ItemStack arrow =
            new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ARROW);
    private final Matrix4f composed = new Matrix4f(), local = new Matrix4f();

    SpiritEffectRenderer(EntityRendererProvider.Context context, String... clips) {
        super(context);
        meshes = new UltimateMesh[clips.length];
        for (int i = 0; i < clips.length; i++) meshes[i] = load(clips[i]);
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("purified_undead", path);
    }

    private static UltimateMesh load(String name) {
        var id = id("spirit_effects/" + name + ".gz");
        try (var stream = Minecraft.getInstance().getResourceManager().open(id);
                var in =
                        new DataInputStream(new BufferedInputStream(new GZIPInputStream(stream)))) {
            return UltimateMesh.read(in);
        } catch (IOException problem) {
            com.mojang.logging.LogUtils.getLogger()
                    .error("Cannot load spirit effect {}", id, problem);
            return new UltimateMesh(1, List.of());
        }
    }

    @Override
    public ResourceLocation getTextureLocation(T e) {
        return SURFACE;
    }

    @Override
    public boolean shouldRender(T e, Frustum f, double x, double y, double z) {
        if (e.distanceToSqr(x, y, z) > 80 * 80) return false;
        var strike = (PhantomStrike) e;
        return f.isVisible(e.getBoundingBox().inflate(strike.size() + 2));
    }

    @Override
    public void render(
            T e, float yaw, float partial, PoseStack p, MultiBufferSource buffers, int light) {
        p.pushPose();
        try {
            var s = (PhantomStrike) e;
            float age = s.elapsed(partial);
            if (s.form() == PhantomStrike.ARROW) {
                p.mulPose(Axis.YP.rotationDegrees(-s.getYRot()));
                p.mulPose(Axis.XP.rotationDegrees(s.getXRot()));
                p.translate(0, 0, s.size() * Math.min(1F, age / 2.5F));
                p.mulPose(Axis.YP.rotationDegrees(-90));
                p.mulPose(Axis.ZP.rotationDegrees(-45));
                Minecraft.getInstance().getItemRenderer().renderStatic(null, arrow,
                        net.minecraft.world.item.ItemDisplayContext.NONE, false, p, buffers, e.level(),
                        LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, e.getId());
            } else if (s.form() == PhantomStrike.SWORD) {
                float t = Math.min(1, age / PhantomStrike.FLIGHT);
                p.mulPose(Axis.YP.rotationDegrees(-s.getYRot()));
                p.mulPose(Axis.XP.rotationDegrees(s.getXRot()));
                p.translate(0, 0, Math.max(.9F, t * s.size()));
                p.scale(.102F, .102F, .102F);
                draw(
                        0,
                        t * 12,
                        p,
                        buffers,
                        (int) (224 * Math.min(1, (PhantomStrike.FLIGHT + 2 - age) / 2)));
            } else if (s.form() == PhantomStrike.AXE) {
                p.mulPose(Axis.YP.rotationDegrees(-s.getYRot()));
                p.scale(.108F, .108F, .108F);
                draw(1, age * 1.5F, p, buffers, 225);
            } else {
                float scale = s.size() / 16;
                p.translate(0, -.65, 0);
                p.scale(scale, scale, scale);
                draw(
                        2,
                        age * 1.5F,
                        p,
                        buffers,
                        (int) (187 * Math.min(1, (PhantomStrike.RIPPLE - age) / 5)));
            }
        } finally {
            p.popPose();
        }
    }

    private void draw(int index, float frame, PoseStack p, MultiBufferSource buffers, int alpha) {
        if (alpha <= 0 || index < 0 || index >= meshes.length) return;
        var mesh = meshes[index];
        frame = Math.min(mesh.frames() - 1, frame);
        int a = (int) frame, b = Math.min(a + 1, mesh.frames() - 1);
        var out = buffers.getBuffer(RenderType.entityTranslucent(SURFACE));
        for (var part : mesh.parts()) {
            local.set(part.frames()[a]).lerp(part.frames()[b], frame - a);
            p.last().pose().mul(local, composed);
            var v = part.vertices();
            for (int corner : part.corners()) {
                int j = corner * 5;
                vertex(out, composed, v[j], v[j + 1], v[j + 2], v[j + 3], v[j + 4], alpha);
            }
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
}
