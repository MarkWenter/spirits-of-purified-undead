package dev.purifiedundead.lilyupdate.client;

import dev.purifiedundead.lilyupdate.LilyUpdateContent;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.loading.object.BakedAnimations;

/**
 * Visual attachment for Lily. Read the existing hound's baked cubes and clips without
 * creating a pet or changing the bones used by the ordinary summon.
 */
final class LilyMount {
    static final ResourceLocation SKIN = id("textures/entity/castle_hound.png");
    private static final ResourceLocation MODEL = id("geo/castle_hound.geo.json");
    private static final ResourceLocation CLIPS = id("animations/castle_hound.animation.json");
    private BakedGeoModel source;
    private BakedAnimations clips;
    private GeoBone[] bones;
    private LilyPlayer.Take walk, run;
    private float[] pose;

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(LilyUpdateContent.ID, path);
    }

    private static GeoBone copy(GeoBone src, GeoBone parent, Map<String, GeoBone> rig) {
        GeoBone bone = new GeoBone(parent, src.getName(), false, 0d, false, false);
        rig.put(bone.getName(), bone);
        bone.setPivotX(src.getPivotX());
        bone.setPivotY(src.getPivotY());
        bone.setPivotZ(src.getPivotZ());
        bone.getCubes().addAll(src.getCubes());
        for (GeoBone child : src.getChildBones()) bone.getChildBones().add(copy(child, bone, rig));
        return bone;
    }

    private void bind(BakedGeoModel model, BakedAnimations animations) {
        var rig = new LinkedHashMap<String, GeoBone>();
        copy(model.topLevelBones().get(0), null, rig);
        bones = rig.values().toArray(GeoBone[]::new);
        var ids = new LinkedHashMap<String, Integer>();
        for (GeoBone bone : bones) ids.put(bone.getName(), ids.size());
        // The hound rig has zero rest angles and no animated scales.
        pose = new float[bones.length * LilyPlayer.STRIDE];
        walk = LilyPlayer.bake(animations.getAnimation("animation.castle_hound.walk"), ids, pose);
        run = LilyPlayer.bake(animations.getAnimation("animation.castle_hound.run"), ids, pose);
        source = model;
        clips = animations;
    }

    GeoBone sample(LilyRide ride, float partial) {
        var model = GeckoLibCache.getBakedModels().get(MODEL);
        var animations = GeckoLibCache.getBakedAnimations().get(CLIPS);
        if (model == null || animations == null) return null;
        if (source != model || clips != animations) bind(model, animations);
        float stride = ride.stride(partial), speed = ride.run(partial);
        java.util.Arrays.fill(pose, 0);
        if (speed < 1) walk.sample(pose, stride * 18, 1);
        if (speed > 0) run.sample(pose, stride * 10, speed);
        for (int i = 0, j = 0; i < bones.length; i++, j += LilyPlayer.STRIDE) {
            GeoBone b = bones[i];
            b.setRotX(pose[j]); b.setRotY(pose[j+1]); b.setRotZ(pose[j+2]);
            b.setPosX(pose[j+3]); b.setPosY(pose[j+4]); b.setPosZ(pose[j+5]);
        }
        return bones[0];
    }
}
