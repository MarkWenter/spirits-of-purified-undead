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
        e.registerEntityRenderer(
                SpiritWeapons.DRAGON.get(), ctx -> new Pet<RotDragon>(ctx, "rot_dragon", 0));
        e.registerEntityRenderer(SpiritWeapons.CAST.get(), CastRenderer::new);
        e.registerEntityRenderer(SpiritWeapons.MIST.get(), MistRenderer::new);
        e.registerEntityRenderer(SpiritWeapons.FLAIL.get(), SiegridSwingRenderer::new);
        e.registerEntityRenderer(
                SpiritWeapons.CLOUD.get(),
                ctx ->
                        new SpiritEffectRenderer<>(
                                ctx, "rose_wind", "fused_mist", "distant_garden"));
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
            if (pet instanceof RotDragon) yaw = pet.getYRot();
            if (pet instanceof MerchantRaven raven) yaw = raven.renderHeading(partial);
            super.applyRotations(pet, pose, age, yaw, partial);
        }
    }

    private static final class CastRenderer extends EntityRenderer<ArsenalCast> {
        private static final ResourceLocation RING = id("textures/effect/king_impact.png");
        private static final RenderType SEISMIC = RenderType.entityTranslucentEmissive(RING);
        private static final ResourceLocation FIN = id("textures/effect/fin_arc.png"),
                CLAW = id("textures/effect/talon_arc.png"),
                FIRE = id("textures/effect/chief_flame.png");
        private static final RenderType EDGE = RenderType.entityTranslucentEmissive(FIN),
                TALON = RenderType.entityTranslucentEmissive(CLAW),
                FLAME = RenderType.entityTranslucentEmissive(FIRE);

        CastRenderer(EntityRendererProvider.Context ctx) {
            super(ctx);
        }

        @Override
        public ResourceLocation getTextureLocation(ArsenalCast e) {
            return e.form() == ArsenalCast.IMPACT
                    ? RING
                    : e.form() == ArsenalCast.FIN
                            ? FIN
                            : e.form() == ArsenalCast.CLAW ? CLAW : FIRE;
        }

        @Override
        public void render(
                ArsenalCast e,
                float yaw,
                float partial,
                PoseStack pose,
                MultiBufferSource buffers,
                int light) {
            var camera = entityRenderDispatcher.cameraOrientation();
            pose.pushPose();
            if (e.form() == ArsenalCast.IMPACT) {
                var q = buffers.getBuffer(SEISMIC);
                float tick = e.tickCount + partial;
                pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-90));
                for (int k = 0; k < 2; k++) {
                    float t = tick - 2.3F * k;
                    if (t < 0 || t >= 10) continue;
                    float u = Math.min(1, t / 8);
                    float d = e.radius() * 2.16F * u * (2 - u) * (k == 0 ? 1 : .73F);
                    int a = (int) ((k == 0 ? 255 : 162) * Math.min(1, (10 - t) / 4));
                    pose.translate(0, 0, k == 0 ? .01 : .07);
                    pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(k == 0 ? 0 : 24));
                    ShellRenderer.quad(q, pose.last(), d, d, 0, 1, a);
                }
            } else if (e.form() == ArsenalCast.FIRE) {
                var q = buffers.getBuffer(FLAME);
                pose.mulPose(camera);
                float size = 2.35F + .11F * (float) Math.sin((e.tickCount + partial) * 1.6);
                // Orient the tail against screen-space travel.
                var v =
                        new org.joml.Vector3f(
                                (float) (e.getX() - e.xo),
                                (float) (e.getY() - e.yo),
                                (float) (e.getZ() - e.zo));
                camera.transformInverse(v);
                pose.mulPose(com.mojang.math.Axis.ZP.rotation((float) Math.atan2(v.y, v.x)));
                pose.translate(-.22, 0, 0);
                ShellRenderer.quad(q, pose.last(), size, size, 0, 1, 255);
            } else {
                if (e.form() == ArsenalCast.FIN || e.form() == ArsenalCast.CLAW)
                    AirSlashRenderer.draw(
                            e, partial, pose, buffers, e.form() == ArsenalCast.FIN ? EDGE : TALON);
            }
            pose.popPose();
        }
    }

    private static final class MistRenderer extends EntityRenderer<DragonMist> {
        private static final ResourceLocation SKIN = id("textures/effect/rot_vapour.png");
        private static final RenderType CLOUD = RenderType.entityTranslucentEmissive(SKIN);

        MistRenderer(EntityRendererProvider.Context ctx) {
            super(ctx);
        }

        @Override
        public ResourceLocation getTextureLocation(DragonMist e) {
            return SKIN;
        }

        @Override
        public void render(
                DragonMist e,
                float yaw,
                float partial,
                PoseStack pose,
                MultiBufferSource buffers,
                int light) {
            float t = e.age() + partial;
            if (t < 0 || t >= e.duration()) return;
            var q = buffers.getBuffer(CLOUD);
            float r = (float) e.radius();
            float spread = Math.min(1, .32F + t / 12);
            float fade = Math.min(1, Math.min(t / 6, (e.duration() - t) / 14));
            // Low drifting puffs. Keep them vertical when the camera looks down.
            for (int j = 0; j < 34; j++) {
                double phase = t * .031 + j * 4.81;
                double x = ((j % 6 - 2.5) * .31 + .094 * Math.cos(phase)) * r * spread;
                double z =
                        (((j / 6 + j % 6 * 2) % 6 - 2.5) * .31 + .098 * Math.sin(phase))
                                * r
                                * spread;
                pose.pushPose();
                pose.translate(x, .81 + (j + j / 6) % 4 * .47 + Math.sin(phase) * .25, z);
                pose.mulPose(
                        com.mojang.math.Axis.YP.rotationDegrees(
                                180 - entityRenderDispatcher.camera.getYRot()));
                ShellRenderer.quad(
                        q,
                        pose.last(),
                        r * (.75F + .15F * (j % 3)),
                        2.51F + j % 3 * .51F,
                        0,
                        1,
                        (int) (fade * (150 + 16 * (j % 3))));
                pose.popPose();
            }
            if (t < 29) {
                pose.pushPose();
                pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-e.getYRot()));
                for (int i = 0; i < 15; i++) {
                    float life = t - i * 1.33F;
                    if (life < 0 || life > 10) continue;
                    float d = life / 10;
                    pose.pushPose();
                    pose.translate(
                            Math.sin(i * 3.94) * d * 1.75,
                            4.76 + d * .58 - d * d * 3.52,
                            .72 + d * 2.5);
                    pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(e.getYRot()));
                    pose.mulPose(entityRenderDispatcher.cameraOrientation());
                    ShellRenderer.quad(
                            q,
                            pose.last(),
                            .88F + 3.5F * d,
                            .67F + 2.6F * d,
                            0,
                            1,
                            (int) (255 * (1 - d * d)));
                    pose.popPose();
                }
                pose.popPose();
            }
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
