package dev.purifiedundead.client;

import com.google.gson.Gson;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.purifiedundead.entity.BlightedWarden;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.client.model.WardenModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.WardenEmissiveLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Keep the vanilla Warden's pose controller. New joints are children of the moving limbs. */
public final class BlightedWardenRenderer
        extends MobRenderer<BlightedWarden, BlightedWardenRenderer.Rig> {
    private static final ResourceLocation SKIN = ResourceLocation.fromNamespaceAndPath(
            "purified_undead", "textures/entity/blighted_warden.png");
    private static final ResourceLocation GLOW = ResourceLocation.fromNamespaceAndPath(
            "purified_undead", "textures/entity/blighted_warden_glow.png");

    public BlightedWardenRenderer(EntityRendererProvider.Context context) {
        super(context, new Rig(load()), 1.17F);
        addLayer(new WardenEmissiveLayer<>(this, GLOW,
                (mob, partial, age) -> .65F + .2F * mob.getHeartAnimation(partial)
                        + .15F * mob.getTendrilAnimation(partial), rig -> rig.lit));
    }

    @Override
    public ResourceLocation getTextureLocation(BlightedWarden mob) {
        return SKIN;
    }

    @Override
    protected void scale(BlightedWarden mob, PoseStack poses, float partial) {
        poses.scale(1.3F, 1.3F, 1.3F);
    }

    @Override
    public boolean shouldRender(BlightedWarden mob, Frustum view, double x, double y, double z) {
        return mob.shouldRender(x, y, z) && view.isVisible(mob.getBoundingBox()
                .inflate(mob.attackAction() == BlightedWarden.WHIP ? 7.5 : 5.5));
    }

    private record Bone(String name, String parent, float[] pivot, float[] rotation, boolean lit, float[][] boxes) {}
    private record Track(String bone, String channel, float[][] frames) {}
    private record Clip(String name, int duration, Track[] tracks) {}
    private record Blueprint(int size, Bone[] bones, Clip[] clips) {}

    private static Blueprint load() {
        try (var in = new InputStreamReader(Objects.requireNonNull(BlightedWardenRenderer.class
                .getResourceAsStream("/assets/purified_undead/models/entity/blighted_warden.json")),
                StandardCharsets.UTF_8)) {
            return new Gson().fromJson(in, Blueprint.class);
        } catch (IOException ex) {
            throw new IllegalStateException("Cannot read Blighted Warden rig", ex);
        }
    }

    private static final float RAD = (float) (Math.PI / 180);

    private static ModelPart bake(Blueprint rig) {
        MeshDefinition mesh = new MeshDefinition();
        Map<String, PartDefinition> parts = new HashMap<>();
        parts.put(null, mesh.getRoot());
        for (Bone bone : rig.bones) {
            CubeListBuilder cubes = CubeListBuilder.create();
            for (float[] box : bone.boxes) {
                cubes.texOffs((int) box[6], (int) box[7])
                        .addBox(box[0], box[1], box[2], box[3], box[4], box[5]);
            }
            var p = bone.pivot;
            var a = bone.rotation;
            parts.put(bone.name, parts.get(bone.parent).addOrReplaceChild(bone.name, cubes,
                    PartPose.offsetAndRotation(-p[0], -p[1], p[2], -a[0]*RAD, -a[1]*RAD, a[2]*RAD)));
        }
        return LayerDefinition.create(mesh, rig.size, rig.size).bakeRoot();
    }

    /** Bind once per renderer. Times are in game ticks, angles stay unwrapped through both turns. */
    private record Binding(ModelPart part, String channel, float[][] frames) {
        void sample(float tick) {
            int end = 1;
            while (end < frames.length - 1 && tick > frames[end][0]) end++;
            var a = frames[end - 1];
            var b = frames[end];
            float f = Mth.clamp((tick - a[0]) / (b[0] - a[0]), 0, 1);
            float x = Mth.lerp(f, a[1], b[1]);
            float y = Mth.lerp(f, a[2], b[2]);
            float z = Mth.lerp(f, a[3], b[3]);
            switch (channel) {
                case "rotation" -> {
                    part.xRot -= x * RAD;
                    part.yRot -= y * RAD;
                    part.zRot += z * RAD;
                }
                case "position" -> {
                    part.x -= x;
                    part.y -= y;
                    part.z += z;
                }
                case "scale" -> {
                    part.xScale = x;
                    part.yScale = y;
                    part.zScale = z;
                }
                default -> throw new IllegalArgumentException(channel);
            }
        }
    }

    static final class Rig extends WardenModel<BlightedWarden> {
        private final List<ModelPart> lit = new ArrayList<>();
        private final Map<String, Binding[]> clips = new HashMap<>();
        private final ModelPart leftLash, rightLash, shock;
        private final int period;

        Rig(Blueprint source) {
            super(bake(source));
            Map<String, ModelPart> nodes = new HashMap<>();
            nodes.put(null, root());
            for (Bone bone : source.bones) {
                ModelPart part = nodes.get(bone.parent).getChild(bone.name);
                nodes.put(bone.name, part);
                if (bone.lit) lit.add(part);
            }
            int pulse = 0;
            for (Clip clip : source.clips) {
                if (clip.name.equals("pulse")) pulse = clip.duration;
                Binding[] bindings = new Binding[clip.tracks.length];
                for (int i = 0; i < clip.tracks.length; i++) {
                    Track track = clip.tracks[i];
                    bindings[i] = new Binding(Objects.requireNonNull(nodes.get(track.bone)),
                            track.channel, track.frames);
                }
                clips.put(clip.name, bindings);
            }
            period = pulse;
            shock = nodes.get("impact_crown");
            leftLash = nodes.get("left_lash");
            rightLash = nodes.get("right_lash");
        }

        @Override
        public void setupAnim(BlightedWarden mob, float walk, float amount, float age, float yaw, float pitch) {
            // super resets every part and evaluates walking, feelers, smell, roar, melee and sonic boom.
            super.setupAnim(mob, walk, amount, age, yaw, pitch);
            float partial = age - mob.tickCount;
            int move = mob.attackAction();
            float tick = mob.actionAge(partial);
            for (Binding binding : clips.get("pulse")) binding.sample(age % period);
            if (move == BlightedWarden.LEAP || move == BlightedWarden.WHIP) {
                // The arm must follow the same contact angle even when the chase just ended.
                leftArm.resetPose();
                rightArm.resetPose();
                for (Binding binding : clips.get(move == BlightedWarden.LEAP ? "leap" : "wheel_whip"))
                    binding.sample(tick);
            }
            shock.visible = move == BlightedWarden.LEAP && tick >= 22 && tick < 30;
            leftLash.visible = move == BlightedWarden.WHIP && leftLash.yScale > .01F;
            rightLash.visible = move == BlightedWarden.WHIP && rightLash.yScale > .01F;
        }
    }
}
