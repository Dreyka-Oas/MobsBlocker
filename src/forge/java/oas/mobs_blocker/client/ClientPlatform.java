package oas.mobs_blocker.client;

import oas.mobs_blocker.forge.ForgeNetwork;

final class ClientPlatform {
    private ClientPlatform() {
    }

    static void sendChange(String json) {
        ForgeNetwork.sendChange(json);
    }
}
