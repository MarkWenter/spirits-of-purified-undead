package dev.purifiedundead.lilyupdate;

import dev.purifiedundead.PurifiedUndead;
import dev.purifiedundead.lilyupdate.client.LilyClient;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

/** Only bootstrap for the companion. Existing diary and memory registrations stay with their owners. */
public final class LilyUpdateContent {
    public static final String ID = PurifiedUndead.MOD_ID;
    private static final DeferredRegister<EntityType<?>> TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ID);
    public static final Supplier<EntityType<LilyFigure>> FIGURE = TYPES.register("lily", () ->
            EntityType.Builder.<LilyFigure>of(LilyFigure::new, MobCategory.MISC)
                    .sized(.56f, 1.48f).fireImmune().updateInterval(1).clientTrackingRange(8).noSave().build(ID + ":lily"));

    private LilyUpdateContent() {}

    public static void register(IEventBus modBus) {
        TYPES.register(modBus);
        LilyFollow.install();
        LilyConnections.install();
        if (FMLEnvironment.dist.isClient()) LilyClient.register(modBus);
    }

    /** Single hand-off from the player teleport observer. Never changes player movement. */
    public static void afterTeleport(ServerPlayer owner) {
        LilyFollow.teleported(owner);
    }
}
