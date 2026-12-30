package dev.purifiedundead.network;

import dev.purifiedundead.respiteupdate.forest.ForestRain;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.function.Supplier;

/** S2C only. A client can never switch another player's rain. */
public record ForestRainPacket(boolean enabled) {
    static void encode(ForestRainPacket packet, FriendlyByteBuf buffer) {
        buffer.writeBoolean(packet.enabled);
    }

    static ForestRainPacket decode(FriendlyByteBuf buffer) {
        return new ForestRainPacket(buffer.readBoolean());
    }

    static void handle(ForestRainPacket packet, Supplier<NetworkEvent.Context> context) {
        ForestRain.syncClient(packet.enabled);
        context.get().setPacketHandled(true);
    }

    public static void send(ServerPlayer player, boolean enabled) {
        ModNetwork.CHANNEL.send(
                PacketDistributor.PLAYER.with(() -> player), new ForestRainPacket(enabled));
    }
}
