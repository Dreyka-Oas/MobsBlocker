package oas.mobs_blocker.fabric;

import net.fabricmc.api.ClientModInitializer;

public final class MobsBlockerFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        FabricClientNetwork.register();
    }
}
