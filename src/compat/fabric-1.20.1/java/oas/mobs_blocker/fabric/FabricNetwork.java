package oas.mobs_blocker.fabric;

import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import oas.mobs_blocker.compat.Names;
import oas.mobs_blocker.net.SettingsSync;

public final class FabricNetwork {
    static final ResourceLocation SETTINGS = Names.channel("settings");
    static final ResourceLocation CHANGE = Names.channel("change");

    private FabricNetwork() {
    }

    static void register() {
        ServerPlayNetworking.registerGlobalReceiver(CHANGE, (server, player, listener, buffer, sender) -> {
            // Read on the network thread, where the buffer lives; applied on the server thread.
            String change = buffer.readUtf(SettingsSync.MAX_LENGTH);
            server.execute(() -> SettingsSync.change(player, change));
        });
    }

    public static boolean hasMod(ServerPlayer player) {
        return ServerPlayNetworking.canSend(player, SETTINGS);
    }

    public static void sendSettings(ServerPlayer player, String json) {
        ServerPlayNetworking.send(player, SETTINGS, text(json));
    }

    static FriendlyByteBuf text(String json) {
        return PacketByteBufs.create().writeUtf(json, SettingsSync.MAX_LENGTH);
    }
}
