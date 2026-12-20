package oas.mobs_blocker.fabric;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import oas.mobs_blocker.client.SettingsScreen;
import oas.mobs_blocker.compat.ChangePayload;
import oas.mobs_blocker.compat.SettingsPayload;

public final class FabricClientNetwork {
    private FabricClientNetwork() {
    }

    static void register() {
        // Fabric calls this on the render thread.
        ClientPlayNetworking.registerGlobalReceiver(SettingsPayload.TYPE, (payload, context) -> SettingsScreen.receive(payload.json()));
    }

    public static void sendChange(String json) {
        ClientPlayNetworking.send(new ChangePayload(json));
    }
}
