package dev.purifiedundead.validation;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.purifiedundead.blightedarmaments.BreathgoldContent;
import dev.purifiedundead.blightedarmaments.SpiritWeapons;
import dev.purifiedundead.blightedrain.mob.BlightedMobContent;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** Exercise actual client render paths without adding entities to the world. */
final class DependencyClientChecks {
    private DependencyClientChecks() {}

    static void verify(Minecraft mc, Map<?, ?> entries) throws ReflectiveOperationException {
        checkSmithing(entries);
        var buffers = mc.renderBuffers().bufferSource();
        var dispatcher = mc.getEntityRenderDispatcher();
        var pose = new PoseStack();
        for (var type :
                List.of(
                        SpiritWeapons.RAVEN.get(),
                        SpiritWeapons.HOUND.get(),
                        SpiritWeapons.DRAGON.get(),
                        BlightedMobContent.ROYAL_KNIGHT.get())) {
            Entity entity = type.create(mc.level);
            if (entity == null) throw new AssertionError(type);
            entity.setPos(mc.player.position());
            if (entity instanceof LivingEntity mob) {
                mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(BreathgoldContent.SWORD.get()));
                mob.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
                mob.setItemSlot(
                        EquipmentSlot.CHEST, new ItemStack(BreathgoldContent.CHESTPLATE.get()));
            }
            var renderer = dispatcher.getRenderer(entity);
            if (!(renderer instanceof GeoEntityRenderer<?>)) throw new AssertionError(type);
            renderer.render(entity, 0, 0.5F, pose, buffers, 15728880);
        }
        var guardian = BuiltInRegistries.ITEM.get(id("blighted_guardian"));
        if (guardian == Items.AIR) throw new AssertionError("missing guardian");
        mc.getItemRenderer()
                .renderStatic(
                        new ItemStack(guardian),
                        ItemDisplayContext.FIRST_PERSON_RIGHT_HAND,
                        15728880,
                        OverlayTexture.NO_OVERLAY,
                        pose,
                        buffers,
                        mc.level,
                        0);
        buffers.endBatch();
        System.out.println("DEPENDENCY_RENDER_OK: raven, hound, dragon, knight, guardian");
    }

    private static void checkSmithing(Map<?, ?> entries) throws ReflectiveOperationException {
        boolean legacy = Boolean.getBoolean("purified_undead.expectLegacySmithing");
        for (String slot :
                List.of("sword", "axe", "shovel", "pickaxe", "hoe",
                        "helmet", "chestplate", "leggings", "boots")) {
            var entry = entries.get(id("immaculate_" + slot));
            List<?> pages = (List<?>) entry.getClass().getMethod("getPages").invoke(entry);
            if (pages.size() != 4
                    || !pages.get(2).getClass().getSimpleName()
                            .equals(legacy ? "PageSpotlight" : "PageText")
                    || !pages.get(3).getClass().getSimpleName().equals("PageSmithing"))
                throw new AssertionError("smithing layout " + slot + " " + pages);
        }
        System.out.println("DEPENDENCY_SMITHING_OK: 9 upgrades, legacy=" + legacy);
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("purified_undead", path);
    }
}
