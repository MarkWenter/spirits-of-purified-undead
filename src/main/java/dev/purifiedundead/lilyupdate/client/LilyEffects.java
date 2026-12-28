package dev.purifiedundead.lilyupdate.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.purifiedundead.lilyupdate.LilyUpdateContent;
import dev.purifiedundead.lilyupdate.LilyFigure;
import dev.purifiedundead.lilyupdate.LilyForm;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** Render the pendant and the PixelFX motion cues after the GeckoLib figure. */
final class LilyEffects extends GeoEntityRenderer<LilyFigure> {
    private static final int BRIGHT = 0xF000F0;
    private static final ResourceLocation MASK =
            ResourceLocation.fromNamespaceAndPath(LilyUpdateContent.ID, "textures/entity/lily/glint.png");
    private static final RenderType GLOW = RenderType.entityTranslucentEmissive(MASK);
    private final Matrix4f inverse = new Matrix4f();
    private final Vector3f pendant = new Vector3f();
    private boolean found;
    private float opacity = 1;

    @Override public RenderType getRenderType(LilyFigure e, ResourceLocation texture,
                                              MultiBufferSource buffers, float partial) {
        return opacity < 1 && !e.isInvisible() ? RenderType.entityTranslucent(texture)
                : super.getRenderType(e, texture, buffers, partial);
    }
    private final Featherlight feathers;
    private final LilyMount mount = new LilyMount();

    // Each form has its own baked skeleton, pose cache and effects.
    private final Map<LilyForm, GeoEntityRenderer<LilyFigure>> variants;

    LilyEffects(EntityRendererProvider.Context context, GeoModel<LilyFigure> model,
                Map<LilyForm, GeoEntityRenderer<LilyFigure>> variants, int[][][] score) {
        super(context, model);
        this.variants = variants;
        this.feathers = new Featherlight(score);
    }

    @Override public void renderCubesOfBone(PoseStack stack, GeoBone bone, VertexConsumer buffer,
            int light, int overlay, float red, float green, float blue, float alpha) {
        if ("Pendant".equals(bone.getName())) {
            light = BRIGHT;
            // Local point on the jewel face. Includes the torso, pendant swing and renderer scale.
            pendant.set(0, 24.43f / 16, -2.745f / 16).mulPosition(stack.last().pose()).mulPosition(inverse);
            found = true;
        }
        super.renderCubesOfBone(stack, bone, buffer, light, overlay, red, green, blue, alpha * opacity);
    }

    @Override public void render(LilyFigure e, float yaw, float partial, PoseStack stack,
                                 MultiBufferSource source, int light) {
        var variant = variants.isEmpty() ? null : variants.get(e.form());
        if (variant != null) {
            variant.render(e, yaw, partial, stack, source, light);
            return;
        }
        stack.pushPose();
        try {
            feathers.stage(e,partial);
            drawFigure(e,yaw,partial,stack,source,light);
        } finally {
            stack.popPose();
        }
    }

    private void drawFigure(LilyFigure e, float yaw, float partial, PoseStack stack,
                            MultiBufferSource source, int light) {
        LilyMotion m = LilyMotion.of(e);
        found = false;
        var camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        double d2 = camera.getPosition().distanceToSqr(e.getX(), e.getY(), e.getZ());
        if (d2 < 1024) inverse.set(stack.last().pose()).invert();
        // One ordinary depth-tested pass. Ease the body into a spirit silhouette at
        // a wall and soften close camera crossings without hiding the whole model.
        var eye = camera.getPosition();
        double dx = eye.x - (e.xo + (e.getX() - e.xo) * partial);
        double dz = eye.z - (e.zo + (e.getZ() - e.zo) * partial);
        double dy = Math.max(0, Math.abs(eye.y - (e.yo + (e.getY() - e.yo) * partial) - .8) - .85);
        float proximity = (float)Math.min(1, (dx*dx + dy*dy + dz*dz) / .81);
        opacity = (1 - .56f * m.veil(partial)) * (.22f + .78f * proximity);
        super.render(e, yaw, partial, stack, source, light);
        float riding = m.riding(e, partial);
        if (riding > 0 && !e.isInvisible() && !m.vanish) {
            GeoBone dog = mount.sample(m.ride, partial);
            if (dog != null) drawMount(e, m, dog, partial, riding, stack, source, light);
        }
        if (opacity < .95f || d2 >= 1024 || e.isInvisible() || (m.vanish && m.flash == 0)) return;
        feathers.render(e,stack,source,d2);
        VertexConsumer v = source.getBuffer(GLOW);
        double t = (e.tickCount + partial) * .05;
        if (found && !m.vanish) {
            stack.pushPose();
            stack.translate(pendant.x, pendant.y, pendant.z);
            stack.mulPose(camera.rotation());
            stack.translate(0, 0, .037);
            float flare = m.flash;
            quad(stack,v,BRIGHT,.116f+.12f*flare,31,207,255,146+(int)(22*Math.sin(3.2*t)+77*flare));
            quad(stack,v,BRIGHT,.041f,163,254,255,242);
            stack.popPose();
        }
        // Use the old alpha-blended flash only if the additive score is unavailable.
        if (m.flash > 0 && feathers.missingScore()) {
            stack.pushPose();
            stack.translate(0,.77 + m.localY,0);
            stack.mulPose(camera.rotation());
            stack.translate(0,0,.43);
            quad(stack,v,BRIGHT,.82f*m.flash,236,253,255,(int)(194*m.flash));
            stack.popPose();
        }
    }

    private void drawMount(LilyFigure e, LilyMotion motion, GeoBone dog, float partial, float weight,
                           PoseStack stack, MultiBufferSource buffers, int light) {
        stack.pushPose();
        try {
            stack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(180 - motion.yaw(e, partial)));
            // Emerge under the rising seat over four ticks. Never carry a fading dog into a jump.
            float scale = LilyRide.HOUND_SCALE * (.82f + .18f * weight);
            stack.scale(scale, scale, scale);
            RenderType type = weight < 1 || opacity < 1 ? RenderType.entityTranslucent(LilyMount.SKIN)
                    : RenderType.entityCutoutNoCull(LilyMount.SKIN);
            super.renderRecursively(stack, e, dog, type, buffers, buffers.getBuffer(type), true,
                    partial, light, OverlayTexture.NO_OVERLAY, 1, 1, 1, weight);
        } finally {
            stack.popPose();
        }
    }

    private static void quad(PoseStack s, VertexConsumer v, int light, float r,
                             int red, int green, int blue, int alpha) {
        vertex(s,v,-r,-r,0,1,light,red,green,blue,alpha);
        vertex(s,v, r,-r,1,1,light,red,green,blue,alpha);
        vertex(s,v, r, r,1,0,light,red,green,blue,alpha);
        vertex(s,v,-r, r,0,0,light,red,green,blue,alpha);
    }

    private static void vertex(PoseStack s, VertexConsumer v, float x, float y, float u, float t,
                               int light, int red, int green, int blue, int alpha) {
        v.vertex(s.last().pose(),x,y,0).color(red,green,blue,alpha).uv(u,t)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(s.last().normal(),0,0,1).endVertex();
    }
}
