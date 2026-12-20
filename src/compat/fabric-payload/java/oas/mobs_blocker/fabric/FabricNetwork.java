package oas.mobs_blocker.fabric;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import oas.mobs_blocker.compat.ChangePayload;
import oas.mobs_blocker.compat.SettingsPayload;
import oas.mobs_blocker.net.SettingsSync;

public final class FabricNetwork {
    private FabricNetwork() {
    }

    static void register() {
        PayloadTypes.register();
        // Fabric calls this on the server thread.
        ServerPlayNetworking.registerGlobalReceiver(ChangePayload.TYPE, (payload, context) -> SettingsSync.change(context.player(), payload.json()));
    }

    public static boolean hasMod(ServerPlayer player) {
        return ServerPlayNetworking.canSend(player, SettingsPayload.TYPE);
    }

    public static void sendSettings(ServerPlayer player, String json) {
        ServerPlayNetworking.send(player, new SettingsPayload(json));
    }
}
