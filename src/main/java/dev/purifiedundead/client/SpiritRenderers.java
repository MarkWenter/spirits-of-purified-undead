package dev.purifiedundead.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import dev.purifiedundead.blightedarmaments.*;

import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.client.event.EntityRenderersEvent;

import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

final class SpiritRenderers {
    private SpiritRenderers() {}

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("purified_undead", path);
    }

    static void register(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(
                SpiritWeapons.HOUND.get(), ctx -> new Pet<CastleHound>(ctx, "castle_hound", .36F));
        e.registerEntityRenderer(
                SpiritWeapons.RAVEN.get(), ctx -> new Pet<MerchantRaven>(ctx, "merchant_raven", 0));
        e.registerEntityRenderer(SpiritWeapons.FLAIL.get(), SiegridSwingRenderer::new);
        e.registerEntityRenderer(
                SpiritWeapons.CLOUD.get(), ctx -> new Sprite<SporeCloud>(ctx, true));
        e.registerEntityRenderer(
                SpiritWeapons.SHELL.get(), ctx -> new Sprite<CryptShell>(ctx, false));
    }

    static void bow() {
        ItemProperties.register(
                SpiritWeapons.ARCHER.get(),
                ResourceLocation.fromNamespaceAndPath("minecraft", "pulling"),
                (s, w, e, id) -> e != null && e.isUsingItem() && e.getUseItem() == s ? 1 : 0);
        ItemProperties.register(
                SpiritWeapons.ARCHER.get(),
                ResourceLocation.fromNamespaceAndPath("minecraft", "pull"),
                (s, w, e, id) ->
                        e != null && e.getUseItem() == s
                                ? (s.getUseDuration() - e.getUseItemRemainingTicks()) / 20F
                                : 0);
    }

    private static final class Pet<T extends Entity & GeoEntity> extends GeoEntityRenderer<T> {
        Pet(EntityRendererProvider.Context ctx, String name, float radius) {
            super(
                    ctx,
                    new GeoModel<T>() {
                        private final ResourceLocation geometry = id("geo/" + name + ".geo.json");
                        private final ResourceLocation skin =
                                id("textures/entity/" + name + ".png");
                        private final ResourceLocation clips =
                                id("animations/" + name + ".animation.json");

                        @Override
                        public ResourceLocation getModelResource(T pet) {
                            return geometry;
                        }

                        @Override
                        public ResourceLocation getTextureResource(T pet) {
                            return skin;
                        }

                        @Override
                        public ResourceLocation getAnimationResource(T pet) {
                            return clips;
                        }
                    });
            shadowRadius = radius;
        }
    }

    private static final class Sprite<T extends Entity> extends EntityRenderer<T> {
        private final ResourceLocation texture;
        private final RenderType material;
        private final boolean mist;

        Sprite(EntityRendererProvider.Context ctx, boolean mist) {
            super(ctx);
            this.mist = mist;
            texture = id("textures/effect/" + (mist ? "spore_cloud" : "crypt_shell") + ".png");
            material = RenderType.entityTranslucent(texture);
        }

        @Override
        public ResourceLocation getTextureLocation(T entity) {
            return texture;
        }

        @Override
        public void render(
                T e,
                float yaw,
                float partial,
                PoseStack pose,
                MultiBufferSource buffers,
                int light) {
            var vertices = buffers.getBuffer(material);
            if (mist) {
                float side = SpiritConfig.CLOUD_SIDE;
                for (int i = -1; i <= 1; i++) {
                    pose.pushPose();
                    pose.translate(0, .97, i * side * .28);
                    quad(
                            vertices,
                            pose.last(),
                            side,
                            side * .7F,
                            Math.floorMod(e.tickCount / 3 + i * 5, 20),
                            20,
                            185);
                    pose.popPose();
                    pose.pushPose();
                    pose.translate(i * side * .28, .97, 0);
                    pose.mulPose(Axis.YP.rotationDegrees(90));
                    quad(
                            vertices,
                            pose.last(),
                            side,
                            side * .7F,
                            Math.floorMod(e.tickCount / 3 + i * 4, 20),
                            20,
                            165);
                    pose.popPose();
                }
            } else {
                pose.pushPose();
                pose.mulPose(entityRenderDispatcher.cameraOrientation());
                quad(vertices, pose.last(), .79F, .79F, e.tickCount % 12, 12, 255);
                pose.popPose();
            }
        }

        private static void quad(
                VertexConsumer v,
                PoseStack.Pose p,
                float w,
                float h,
                int frame,
                int count,
                int alpha) {
            float u = frame / (float) count, end = (frame + 1F) / count;
            point(v, p, -w / 2, -h / 2, u, 1, alpha);
            point(v, p, w / 2, -h / 2, end, 1, alpha);
            point(v, p, w / 2, h / 2, end, 0, alpha);
            point(v, p, -w / 2, h / 2, u, 0, alpha);
        }

        private static void point(
                VertexConsumer v, PoseStack.Pose p, float x, float y, float u, float t, int alpha) {
            v.vertex(p.pose(), x, y, 0)
                    .color(255, 255, 255, alpha)
                    .uv(u, t)
                    .overlayCoords(OverlayTexture.NO_OVERLAY)
                    .uv2(LightTexture.FULL_BRIGHT)
                    .normal(p.normal(), 0, 0, 1)
                    .endVertex();
        }
    }
}
