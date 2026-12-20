package oas.mobs_blocker.forge;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;
import oas.mobs_blocker.client.SettingsScreen;
import oas.mobs_blocker.compat.Names;
import oas.mobs_blocker.net.SettingsSync;

public final class ForgeNetwork {
    /** Missing on the other side is fine: the mod works for players who do not have it. */
    private static final SimpleChannel CHANNEL = ChannelBuilder.named(Names.channel("main"))
        .networkProtocolVersion(1).optional().simpleChannel();

    private ForgeNetwork() {
    }

    static void register() {
        CHANNEL.messageBuilder(SettingsMessage.class, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(SettingsMessage::write).decoder(SettingsMessage::read)
            .consumerMainThread((message, context) -> SettingsScreen.receive(message.json())).add();
        CHANNEL.messageBuilder(ChangeMessage.class, NetworkDirection.PLAY_TO_SERVER)
            .encoder(ChangeMessage::write).decoder(ChangeMessage::read)
            .consumerMainThread((message, context) -> SettingsSync.change(context.getSender(), message.json())).add();
        CHANNEL.build();
    }

    public static boolean hasMod(ServerPlayer player) {
        return CHANNEL.isRemotePresent(player.connection.getConnection());
    }

    public static void sendSettings(ServerPlayer player, String json) {
        CHANNEL.send(new SettingsMessage(json), PacketDistributor.PLAYER.with(player));
    }

    public static void sendChange(String json) {
        CHANNEL.send(new ChangeMessage(json), PacketDistributor.SERVER.noArg());
    }
}
