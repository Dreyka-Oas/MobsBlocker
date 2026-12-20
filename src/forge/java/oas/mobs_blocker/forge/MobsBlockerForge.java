package oas.mobs_blocker.forge;

import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.fml.common.Mod;
import oas.mobs_blocker.MobsBlocker;
import oas.mobs_blocker.SpawnGate;
import oas.mobs_blocker.config.SettingsFile;

@Mod(MobsBlocker.MOD_ID)
public final class MobsBlockerForge {
    public MobsBlockerForge() {
        SettingsFile.load();
        ForgeNetwork.register();
        ForgeEvents.register();
    }

    /** True when the event must be cancelled, which skips the equipment and the jockeys. */
    static boolean onSpawn(MobSpawnEvent.FinalizeSpawn event) {
        if (!SpawnGate.refusesSpawn(event.getEntity().getType(), SpawnReasons.of(event))) {
            return false;
        }
        event.setSpawnCancelled(true);
        return true;
    }

    /** True when the event must be cancelled, which keeps the entity out. */
    static boolean onEntry(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            return false;
        }
        Entity entity = event.getEntity();
        if (SpawnGate.refusesEntry(entity, event.loadedFromDisk())) {
            entity.stopRiding();
            return true;
        }
        SpawnGate.leaveRefusedMount(entity, event.loadedFromDisk());
        return false;
    }
}
