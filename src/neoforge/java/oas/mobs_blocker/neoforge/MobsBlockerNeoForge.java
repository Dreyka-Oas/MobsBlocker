package oas.mobs_blocker.neoforge;

import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import oas.mobs_blocker.MobsBlocker;
import oas.mobs_blocker.SpawnGate;
import oas.mobs_blocker.command.SpawnBlockerCommand;
import oas.mobs_blocker.config.BlockerOptions;

@Mod(MobsBlocker.MOD_ID)
public final class MobsBlockerNeoForge {
    public MobsBlockerNeoForge() {
        BlockerOptions.register();
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> SpawnBlockerCommand.register(event.getDispatcher()));
        NeoForge.EVENT_BUS.addListener(MobsBlockerNeoForge::onSpawn);
        NeoForge.EVENT_BUS.addListener(MobsBlockerNeoForge::onEntry);
    }

    private static void onSpawn(FinalizeSpawnEvent event) {
        if (SpawnGate.refusesSpawn(event.getEntity().getType(), event.getSpawnType())) {
            // Cancelling skips the equipment and the jockeys, the second call keeps the mob out. No discard() here: the game
            // logs a warning for each removed mob it then tries to add.
            event.setCanceled(true);
            event.setSpawnCancelled(true);
        }
    }

    private static void onEntry(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (SpawnGate.refusesEntry(event.getEntity(), event.loadedFromDisk())) {
            event.getEntity().stopRiding();
            event.setCanceled(true);
        } else {
            SpawnGate.leaveRefusedMount(event.getEntity(), event.loadedFromDisk());
        }
    }
}
