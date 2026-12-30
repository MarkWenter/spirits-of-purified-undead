package dev.purifiedundead.network;

import dev.purifiedundead.PurifiedUndead;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public final class ModNetwork {
    private static final String PROTOCOL = "22";
    public static final SimpleChannel CHANNEL =
            NetworkRegistry.ChannelBuilder.named(
                            ResourceLocation.fromNamespaceAndPath(PurifiedUndead.MOD_ID, "main"))
                    .networkProtocolVersion(() -> PROTOCOL)
                    .clientAcceptedVersions(PROTOCOL::equals)
                    .serverAcceptedVersions(PROTOCOL::equals)
                    .simpleChannel();

    private ModNetwork() {}

    public static void register() {
        CHANNEL.messageBuilder(ForestRainPacket.class, 8, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ForestRainPacket::encode)
                .decoder(ForestRainPacket::decode)
                .consumerMainThread(ForestRainPacket::handle)
                .add();
        CHANNEL.messageBuilder(AccessoryTooltipPacket.class, 7, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(AccessoryTooltipPacket::encode)
                .decoder(AccessoryTooltipPacket::decode)
                .consumerMainThread(AccessoryTooltipPacket::handle)
                .add();
        CHANNEL.messageBuilder(AbilitySettingsPacket.class, 6, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(AbilitySettingsPacket::encode)
                .decoder(AbilitySettingsPacket::decode)
                .consumerMainThread(AbilitySettingsPacket::handle)
                .add();
        CHANNEL.messageBuilder(BlightedRainPacket.class, 5, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(BlightedRainPacket::encode)
                .decoder(BlightedRainPacket::decode)
                .consumerMainThread(BlightedRainPacket::handle)
                .add();
        CHANNEL.messageBuilder(GuardianWavePacket.class, 4, NetworkDirection.PLAY_TO_SERVER)
                .encoder(GuardianWavePacket::encode)
                .decoder(GuardianWavePacket::decode)
                .consumerMainThread(GuardianWavePacket::handle)
                .add();
        CHANNEL.messageBuilder(FoundryRecipesPacket.class, 3, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(FoundryRecipesPacket::encode)
                .decoder(FoundryRecipesPacket::decode)
                .consumerMainThread(FoundryRecipesPacket::handle)
                .add();
        CHANNEL.messageBuilder(
                        GuardianMotionSettingsPacket.class, 2, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(GuardianMotionSettingsPacket::encode)
                .decoder(GuardianMotionSettingsPacket::decode)
                .consumerMainThread(GuardianMotionSettingsPacket::handle)
                .add();
        CHANNEL.messageBuilder(FerinContinuePacket.class, 1, NetworkDirection.PLAY_TO_SERVER)
                .encoder(FerinContinuePacket::encode)
                .decoder(FerinContinuePacket::decode)
                .consumerMainThread(FerinContinuePacket::handle)
                .add();
        CHANNEL.messageBuilder(GuardianActionPacket.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(GuardianActionPacket::encode)
                .decoder(GuardianActionPacket::decode)
                .consumerMainThread(GuardianActionPacket::handle)
                .add();
    }
}
