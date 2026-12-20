package oas.mobs_blocker.fabric;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import oas.mobs_blocker.client.SettingsScreen;
import oas.mobs_blocker.net.SettingsSync;

public final class FabricClientNetwork {
    private FabricClientNetwork() {
    }

    static void register() {
        ClientPlayNetworking.registerGlobalReceiver(FabricNetwork.SETTINGS, (client, listener, buffer, sender) -> {
            String settings = buffer.readUtf(SettingsSync.MAX_LENGTH);
            client.execute(() -> SettingsScreen.receive(settings));
        });
    }

    public static void sendChange(String json) {
        ClientPlayNetworking.send(FabricNetwork.CHANGE, FabricNetwork.text(json));
    }
}
