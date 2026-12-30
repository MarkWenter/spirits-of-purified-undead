package dev.purifiedundead.client;

import dev.purifiedundead.respiteupdate.mob.*;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;

import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

final class ForestMobRenderer<T extends Mob & GeoEntity> extends GeoEntityRenderer<T> {
    ForestMobRenderer(EntityRendererProvider.Context ctx, String name, float shadow) {
        super(ctx, new Skin<>(name));
        this.shadowRadius = shadow;
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    private static final class Skin<T extends Mob & GeoEntity> extends GeoModel<T> {
        private final ResourceLocation model, skin, animation;

        Skin(String name) {
            model = id("geo/" + name + ".geo.json");
            skin = id("textures/entity/" + name + ".png");
            animation = id("animations/" + name + ".animation.json");
        }

        private static ResourceLocation id(String path) {
            return ResourceLocation.fromNamespaceAndPath("purified_undead", path);
        }

        @Override
        public ResourceLocation getModelResource(T entity) {
            return model;
        }

        @Override
        public ResourceLocation getTextureResource(T entity) {
            return skin;
        }

        @Override
        public ResourceLocation getAnimationResource(T entity) {
            return animation;
        }
    }
}
