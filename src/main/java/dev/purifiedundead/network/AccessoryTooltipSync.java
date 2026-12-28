package dev.purifiedundead.network;

import dev.purifiedundead.config.AccessoryTooltips;
import dev.purifiedundead.config.PurifiedUndeadConfig;
import dev.purifiedundead.slate.SlateConfig;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.server.ServerLifecycleHooks;

/** COMMON configs are machine local. Send the display values once per connection and on TOML reload. */
@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = "purified_undead")
public final class AccessoryTooltipSync {
    private AccessoryTooltipSync() {}

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player)
            new AccessoryTooltipPacket(AccessoryTooltips.capture()).send(player);
    }

    public static void reload(ModConfigEvent.Reloading event) {
        var spec = event.getConfig().getSpec();
        if (spec != PurifiedUndeadConfig.ACCESSORIES_SPEC && spec != PurifiedUndeadConfig.SPEC
                && spec != SlateConfig.SPEC) return;
        var server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) return;
        // A file watcher can fire on a background thread. Only read the player list on the server.
        server.execute(() -> {
            if (server.getPlayerList() == null || server.getPlayerCount() == 0) return;
            var packet = new AccessoryTooltipPacket(AccessoryTooltips.capture());
            server.getPlayerList().getPlayers().forEach(packet::send);
        });
    }

    @net.minecraftforge.fml.common.Mod.EventBusSubscriber(
            modid = "purified_undead", value = net.minecraftforge.api.distmarker.Dist.CLIENT)
    public static final class Client {
        @SubscribeEvent
        public static void disconnect(net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut event) {
            AccessoryTooltips.disconnect();
        }
    }
}
