package oas.mobs_blocker.forge;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import oas.mobs_blocker.client.SettingsScreen;
import oas.mobs_blocker.compat.Names;
import oas.mobs_blocker.net.SettingsSync;

public final class ForgeNetwork {
    private static final String VERSION = "1";
    /** Missing on the other side is fine: the mod works for players who do not have it. */
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
        Names.channel("main"), () -> VERSION, NetworkRegistry.acceptMissingOr(VERSION), NetworkRegistry.acceptMissingOr(VERSION)
    );

    private ForgeNetwork() {
    }

    static void register() {
        CHANNEL.messageBuilder(SettingsMessage.class, 0, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(SettingsMessage::write).decoder(SettingsMessage::read)
            .consumerMainThread((message, context) -> SettingsScreen.receive(message.json())).add();
        CHANNEL.messageBuilder(ChangeMessage.class, 1, NetworkDirection.PLAY_TO_SERVER)
            .encoder(ChangeMessage::write).decoder(ChangeMessage::read)
            .consumerMainThread((message, context) -> SettingsSync.change(context.get().getSender(), message.json())).add();
    }

    public static boolean hasMod(ServerPlayer player) {
        return CHANNEL.isRemotePresent(player.connection.connection);
    }

    public static void sendSettings(ServerPlayer player, String json) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SettingsMessage(json));
    }

    public static void sendChange(String json) {
        CHANNEL.sendToServer(new ChangeMessage(json));
    }
}
