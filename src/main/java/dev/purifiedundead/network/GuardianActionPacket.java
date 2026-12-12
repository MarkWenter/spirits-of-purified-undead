package dev.purifiedundead.network;

import dev.purifiedundead.combat.GuardianMovementService;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record GuardianActionPacket(Action action) {
    private static final Action[] ACTIONS = Action.values();

    static GuardianActionPacket readAction(net.minecraft.network.FriendlyByteBuf buffer) {
        int index = InputFrames.action(buffer, ACTIONS.length);
        return new GuardianActionPacket(index < 0 ? null : ACTIONS[index]);
    }

    public enum Action {
        DOUBLE_JUMP,
        AIR_DASH,
        GRIP_HELD,
        GRIP_RELEASED,
        WALL_JUMP,
        TOGGLE_FERIN,
        TOGGLE_GUARDIAN_MOVEMENT
    }

    static void encode(GuardianActionPacket packet, FriendlyByteBuf buffer) {
        buffer.writeEnum(packet.action);
    }

    static GuardianActionPacket decode(FriendlyByteBuf buffer) {
        return readAction(buffer);
    }

    static void handle(
            GuardianActionPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        ServerPlayer sender = context.getSender();
        if (sender != null && packet.action != null) {
            GuardianMovementService.perform(sender, packet.action);
        }
        context.setPacketHandled(true);
    }
}
