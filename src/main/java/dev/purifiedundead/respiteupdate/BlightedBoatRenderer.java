package dev.purifiedundead.respiteupdate;

import com.mojang.datafixers.util.Pair;

import dev.purifiedundead.PurifiedUndead;

import net.minecraft.client.model.BoatModel;
import net.minecraft.client.model.ChestBoatModel;
import net.minecraft.client.model.ListModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.BoatRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.IEventBus;

final class BlightedBoatRenderer extends BoatRenderer {
    private final Pair<ResourceLocation, ListModel<Boat>> hull;

    static void register(IEventBus bus) {
        bus.addListener(BlightedBoatRenderer::registerRenderers);
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(
                BlightedBoats.BOAT.get(), ctx -> new BlightedBoatRenderer(ctx, false));
        event.registerEntityRenderer(
                BlightedBoats.CHEST.get(), ctx -> new BlightedBoatRenderer(ctx, true));
    }

    private BlightedBoatRenderer(EntityRendererProvider.Context context, boolean chest) {
        super(context, chest);
        String folder = chest ? "chest_boat" : "boat";
        ResourceLocation texture =
                ResourceLocation.fromNamespaceAndPath(
                        PurifiedUndead.MOD_ID, "textures/entity/" + folder + "/blighted.png");
        ListModel<Boat> model =
                chest
                        ? new ChestBoatModel(
                                context.bakeLayer(
                                        ModelLayers.createChestBoatModelName(Boat.Type.OAK)))
                        : new BoatModel(
                                context.bakeLayer(ModelLayers.createBoatModelName(Boat.Type.OAK)));
        hull = Pair.of(texture, model);
    }

    @Override
    public Pair<ResourceLocation, ListModel<Boat>> getModelWithLocation(Boat boat) {
        return hull;
    }
}
