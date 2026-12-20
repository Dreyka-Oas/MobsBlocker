package oas.mobs_blocker.fabric;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import oas.mobs_blocker.command.SpawnBlockerCommand;
import oas.mobs_blocker.config.SettingsFile;

public final class MobsBlockerFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        SettingsFile.load();
        FabricNetwork.register();
        CommandRegistrationCallback.EVENT.register((dispatcher, registries, environment) -> SpawnBlockerCommand.register(dispatcher));
        ServerTickEvents.END_SERVER_TICK.register(server -> SettingsFile.tick());
    }
}
