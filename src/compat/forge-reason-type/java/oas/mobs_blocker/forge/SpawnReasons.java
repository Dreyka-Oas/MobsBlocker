package oas.mobs_blocker.forge;

import net.minecraftforge.event.entity.living.MobSpawnEvent;

/** The name of the getter up to 1.21.1. */
final class SpawnReasons {
    private SpawnReasons() {
    }

    static Enum<?> of(MobSpawnEvent.FinalizeSpawn event) {
        return event.getSpawnType();
    }
}
