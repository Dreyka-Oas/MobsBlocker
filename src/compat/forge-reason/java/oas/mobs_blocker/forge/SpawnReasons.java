package oas.mobs_blocker.forge;

import net.minecraftforge.event.entity.living.MobSpawnEvent;

/** The name of the getter from 1.21.4. */
final class SpawnReasons {
    private SpawnReasons() {
    }

    static Enum<?> of(MobSpawnEvent.FinalizeSpawn event) {
        return event.getSpawnReason();
    }
}
