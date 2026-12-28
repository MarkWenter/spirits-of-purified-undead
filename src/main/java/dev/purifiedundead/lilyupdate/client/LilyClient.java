package dev.purifiedundead.lilyupdate.client;

import dev.purifiedundead.lilyupdate.LilyUpdateContent;
import dev.purifiedundead.lilyupdate.LilyFigure;
import dev.purifiedundead.lilyupdate.LilyForm;
import java.util.EnumMap;
import java.util.Map;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import net.minecraftforge.client.event.EntityRenderersEvent;

import net.minecraftforge.eventbus.api.IEventBus;

/** Loaded only on the physical client. */
public final class LilyClient {
    private LilyClient() {}

    public static void register(IEventBus bus) {
        LilyFigure.installPresentation(LilyMotion::new);
        bus.addListener(LilyClient::renderers);
        var events = net.minecraftforge.common.MinecraftForge.EVENT_BUS;
        events.addListener(LilyClient::track);
        events.addListener(LilyClient::finish);
    }

    // No level scan or persistent chunk ticket. Vanilla normally advances the figure itself.
    private static final java.util.Set<LilyFigure> tracked =
            java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());

    private static void track(net.minecraftforge.event.entity.EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof LilyFigure f && f.level().isClientSide()) tracked.add(f);
    }

    private static void finish(net.minecraftforge.event.TickEvent.ClientTickEvent event) {
        if (event.phase != net.minecraftforge.event.TickEvent.Phase.END) return;
        var mc = net.minecraft.client.Minecraft.getInstance();
        if (mc.isPaused() || mc.player == null || tracked.isEmpty()) return;
        for (var it = tracked.iterator(); it.hasNext();) {
            LilyFigure f = it.next();
            if (f.isRemoved() || f.level() != mc.level) it.remove();
            else if (f.ownerId() == mc.player.getId()) f.finishClientTick();
        }
    }

    private static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        PendantLight.install();
        event.registerEntityRenderer(LilyUpdateContent.FIGURE.get(), context -> {
            // Rebuild once on resource reload, never parse the effect during a draw.
            int[][][] score = Featherlight.load();
            var variants = new EnumMap<LilyForm, GeoEntityRenderer<LilyFigure>>(LilyForm.class);
            for (LilyForm form : LilyForm.values()) {
                if (form != LilyForm.NORMAL)
                    variants.put(form, new LilyEffects(context, new Model(form), Map.of(), score).withScale(.61f));
            }
            return new LilyEffects(context, new Model(LilyForm.NORMAL), variants, score).withScale(.61f);
        });
    }

    private static class Model extends GeoModel<LilyFigure> {
        private final LilyPlayer player = new LilyPlayer();
        private final ResourceLocation model, texture, animation;

        Model(LilyForm form) {
            String asset = switch (form) {
                case NORMAL -> "lily";
                case BLIGHT -> "lily_blighted";
                case CORRUPT -> "lily_corrupted";
            };
            model = id("geo/lily/" + asset + ".geo.json");
            texture = id("textures/entity/lily/" + asset + ".png");
            animation = id("animations/lily/" + asset + ".animation.json");
        }
        private static ResourceLocation id(String path) {
            return ResourceLocation.fromNamespaceAndPath(LilyUpdateContent.ID, path);
        }
        @Override public ResourceLocation getModelResource(LilyFigure entity) { return model; }
        @Override public ResourceLocation getTextureResource(LilyFigure entity) { return texture; }
        @Override public ResourceLocation getAnimationResource(LilyFigure entity) { return animation; }
        @Override public void setCustomAnimations(LilyFigure entity, long id,
                software.bernie.geckolib.core.animation.AnimationState<LilyFigure> state) {
            super.setCustomAnimations(entity, id, state);
            player.apply(this, entity, state.getPartialTick());
            var motion = LilyMotion.of(entity);
            var inertia = getBone("HairInertia").orElseThrow();
            float partial = state.getPartialTick();
            float swing = net.minecraft.util.Mth.lerp(partial, motion.oldSwing, motion.swing);
            float lift = net.minecraft.util.Mth.lerp(partial, motion.oldLift, motion.lift);
            inertia.setRotY((float)Math.toRadians(swing));
            inertia.setRotX((float)Math.toRadians(-lift));
        }
    }
}
