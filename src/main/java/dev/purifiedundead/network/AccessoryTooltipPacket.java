package dev.purifiedundead.network;

import dev.purifiedundead.config.AccessoryTooltips;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;

public record AccessoryTooltipPacket(AccessoryTooltips settings) {
    static void encode(AccessoryTooltipPacket packet, FriendlyByteBuf out) {
        packet.settings.write(out);
    }

    static AccessoryTooltipPacket decode(FriendlyByteBuf in) {
        return new AccessoryTooltipPacket(AccessoryTooltips.read(in));
    }

    static void handle(AccessoryTooltipPacket packet, Supplier<NetworkEvent.Context> context) {
        packet.settings.install();
        context.get().setPacketHandled(true);
    }

    void send(ServerPlayer player) {
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), this);
    }
}
