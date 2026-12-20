package oas.mobs_blocker.client;

import oas.mobs_blocker.fabric.FabricClientNetwork;

final class ClientPlatform {
    private ClientPlatform() {
    }

    static void sendChange(String json) {
        FabricClientNetwork.sendChange(json);
    }
}
