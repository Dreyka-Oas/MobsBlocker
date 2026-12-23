package oas.mobs_blocker.fabric;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import oas.mobs_blocker.command.SpawnBlockerCommand;
import oas.mobs_blocker.config.BlockerOptions;

/** Entry point on Fabric: settings, then the command. */
public final class MobsBlockerFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        BlockerOptions.register();
        CommandRegistrationCallback.EVENT.register((dispatcher, registries, environment) -> SpawnBlockerCommand.register(dispatcher));
    }
}
