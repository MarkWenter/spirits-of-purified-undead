package dev.purifiedundead.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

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
                SpiritWeapons.CLOUD.get(),
                ctx -> new SpiritEffectRenderer<>(ctx, "rose_wind", "fused_mist", "distant_garden"));
        e.registerEntityRenderer(
                SpiritWeapons.STRIKE.get(),
                ctx -> new SpiritEffectRenderer<>(ctx, "spiral_sword", "shade_axe", "vat_wave"));
        e.registerEntityRenderer(SpiritWeapons.SHELL.get(), ctx -> new ShellRenderer(ctx));
    }

    static void bow() {
        ItemProperties.register(
                SpiritWeapons.SUBJECT.get(),
                ResourceLocation.fromNamespaceAndPath("minecraft", "blocking"),
                (s, w, e, id) -> e != null && e.isUsingItem() && e.getUseItem() == s ? 1 : 0);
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

        @Override
        protected void applyRotations(T pet, PoseStack pose, float age, float yaw, float partial) {
            // GeckoLib derives body yaw from living entities only.
            if (pet instanceof MerchantRaven raven) yaw = raven.renderHeading(partial);
            super.applyRotations(pet, pose, age, yaw, partial);
        }
    }

    private static final class ShellRenderer extends EntityRenderer<CryptShell> {
        private final ResourceLocation texture = id("textures/effect/crypt_shell.png");
        private final RenderType material = RenderType.entityTranslucent(texture);

        ShellRenderer(EntityRendererProvider.Context ctx) {
            super(ctx);
        }

        @Override
        public ResourceLocation getTextureLocation(CryptShell entity) {
            return texture;
        }

        @Override
        public void render(
                CryptShell e,
                float yaw,
                float partial,
                PoseStack pose,
                MultiBufferSource buffers,
                int light) {
            pose.pushPose();
            pose.mulPose(entityRenderDispatcher.cameraOrientation());
            quad(buffers.getBuffer(material), pose.last(), .79F, .79F, e.tickCount % 12, 12, 255);
            pose.popPose();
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
