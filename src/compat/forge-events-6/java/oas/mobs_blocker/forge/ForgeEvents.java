package oas.mobs_blocker.forge;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import oas.mobs_blocker.command.SpawnBlockerCommand;
import oas.mobs_blocker.config.SettingsFile;

/** Forge up to 1.21.4: one bus for every event. */
final class ForgeEvents {
    private ForgeEvents() {
    }

    static void register() {
        MinecraftForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> SpawnBlockerCommand.register(event.getDispatcher()));
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END) {
                SettingsFile.tick();
            }
        });
        MinecraftForge.EVENT_BUS.addListener((MobSpawnEvent.FinalizeSpawn event) -> {
            if (MobsBlockerForge.onSpawn(event)) {
                event.setCanceled(true);
            }
        });
        MinecraftForge.EVENT_BUS.addListener((EntityJoinLevelEvent event) -> {
            if (MobsBlockerForge.onEntry(event)) {
                event.setCanceled(true);
            }
        });
    }
}
