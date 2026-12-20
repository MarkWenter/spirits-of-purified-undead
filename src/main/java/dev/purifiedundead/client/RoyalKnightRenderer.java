package dev.purifiedundead.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.purifiedundead.blightedarmaments.BreathgoldContent;
import dev.purifiedundead.blightedrain.mob.RoyalKnightZombie;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemDisplayContext;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;
import software.bernie.geckolib.util.RenderUtils;

/** Split sleeves and greaves follow the same joints that carry the actual equipped stacks. */
public final class RoyalKnightRenderer extends GeoEntityRenderer<RoyalKnightZombie> {
    private static final ResourceLocation OUTER = id("textures/models/armor/breathgold_layer_1.png");
    private static final ResourceLocation INNER = id("textures/models/armor/breathgold_layer_2.png");
    private static final ResourceLocation GEOMETRY = id("geo/royal_knight_zombie.geo.json");
    private static final ResourceLocation CLIPS = id("animations/royal_knight_zombie.animation.json");
    private static final ResourceLocation SKIN = id("textures/entity/blighted/zombie/zombie.png");

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("purified_undead", path);
    }

    public RoyalKnightRenderer(EntityRendererProvider.Context context) {
        super(context, new GeoModel<>() {
            @Override public ResourceLocation getModelResource(RoyalKnightZombie z) { return GEOMETRY; }
            @Override public ResourceLocation getTextureResource(RoyalKnightZombie z) { return SKIN; }
            @Override public ResourceLocation getAnimationResource(RoyalKnightZombie z) { return CLIPS; }
        });
        shadowRadius = .5F;
        addRenderLayer(new HeldEquipment(this));
    }

    @Override
    public void scaleModelForRender(float width, float height, PoseStack pose, RoyalKnightZombie knight,
            software.bernie.geckolib.cache.object.BakedGeoModel model, boolean reRender, float partialTick,
            int light, int overlay) {
        float ageScale = knight.isBaby() ? .5F : 1F;
        super.scaleModelForRender(width * ageScale, height * ageScale, pose, knight, model,
                reRender, partialTick, light, overlay);
    }

    private static EquipmentSlot armorSlot(String name) {
        return switch (name) {
            case "armor_helmet" -> EquipmentSlot.HEAD;
            case "armor_chest", "armor_left_upper_arm", "armor_right_upper_arm",
                    "armor_left_forearm", "armor_right_forearm" -> EquipmentSlot.CHEST;
            case "armor_waist", "armor_left_thigh", "armor_right_thigh",
                    "armor_left_shin", "armor_right_shin", "armor_left_ankle_wrap", "armor_right_ankle_wrap" -> EquipmentSlot.LEGS;
            case "armor_left_boot_top", "armor_right_boot_top", "armor_left_boot", "armor_right_boot",
                    "armor_left_foot", "armor_right_foot" -> EquipmentSlot.FEET;
            default -> null;
        };
    }

    @Override
    public void renderRecursively(PoseStack pose, RoyalKnightZombie knight, GeoBone bone, RenderType type,
            MultiBufferSource buffers, VertexConsumer vertices, boolean reRender, float partialTick,
            int light, int overlay, float red, float green, float blue, float alpha) {
        var parentType = type;
        var slot = armorSlot(bone.getName());
        if (slot != null) {
            var stack = knight.getItemBySlot(slot);
            if (!(stack.getItem() instanceof net.minecraft.world.item.ArmorItem armor) || armor.getEquipmentSlot() != slot) return;
            ResourceLocation texture = slot == EquipmentSlot.LEGS ? INNER : OUTER;
            String material = armor.getMaterial().getName();
            if (!(armor instanceof dev.purifiedundead.blightedarmaments.BreathgoldArmor)) {
                var key = ResourceLocation.tryParse(material);
                if (key == null) return;
                texture = ResourceLocation.fromNamespaceAndPath(key.getNamespace(), "textures/models/armor/" + key.getPath()
                        + (slot == EquipmentSlot.LEGS ? "_layer_2.png" : "_layer_1.png"));
            }
            type = RenderType.armorCutoutNoCull(texture);
            vertices = ItemRenderer.getArmorFoilBuffer(buffers, type, false, stack.hasFoil());
        }
        super.renderRecursively(pose, knight, bone, type, buffers, vertices, reRender, partialTick,
                light, overlay, red, green, blue, alpha);
        if (slot != null) buffers.getBuffer(parentType);
    }

    private static final class HeldEquipment extends GeoRenderLayer<RoyalKnightZombie> {
        HeldEquipment(RoyalKnightRenderer renderer) { super(renderer); }

        @Override
        public void renderForBone(PoseStack pose, RoyalKnightZombie knight, GeoBone bone, RenderType type,
                MultiBufferSource buffers, VertexConsumer vertices, float partialTick, int light, int overlay) {
            boolean sword = bone.getName().equals("sword_grip");
            if (!sword && !bone.getName().equals("shield_grip")) return;
            var item = sword ? knight.getMainHandItem() : knight.getOffhandItem();
            if (item.isEmpty()) return;
            pose.pushPose();
            try {
                RenderUtils.translateToPivotPoint(pose, bone);
                if (sword) {
                    // Align the sprite with the grip: +Y to the tip, its broad face normal along X.
                    pose.mulPose(Axis.YP.rotationDegrees(90));
                    pose.mulPose(Axis.ZP.rotationDegrees(45));
                    float scale = item.is(BreathgoldContent.SWORD.get()) ? 1.05F : .85F;
                    pose.scale(scale, scale, scale);
                    pose.translate(.30, .30, 0);
                } else {
                    pose.mulPose(Axis.YP.rotationDegrees(180));
                    pose.scale(.78F, .78F, .78F);
                    // The vanilla built-in shield is centred on its handle, while ItemRenderer
                    // translates all models by half a block before calling the built-in renderer.
                    pose.translate(.5, .5, .60);
                }
                Minecraft.getInstance().getItemRenderer().renderStatic(knight, item, ItemDisplayContext.NONE,
                        false, pose, buffers, knight.level(), light, overlay, knight.getId());
            } finally {
                pose.popPose();
                buffers.getBuffer(type);
            }
        }
    }
}
