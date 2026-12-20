package oas.mobs_blocker.fabric;

import net.minecraft.world.entity.Entity;
import oas.mobs_blocker.Platform;
import oas.mobs_blocker.SpawnGate;

/** Fabric has no event able to refuse an entity: the mixins ask here at the two doors of the world. */
public final class EntryGate {
    private EntryGate() {
    }

    public static boolean refuses(Entity entity, boolean loaded) {
        if (Platform.isSpawnRefused(entity) || SpawnGate.refusesEntry(entity, loaded) || followsRefusedPartner(entity)) {
            entity.stopRiding();
            return true;
        }
        SpawnGate.leaveRefusedMount(entity, loaded);
        return false;
    }

    /**
     * A refused zombie has already made the chicken it rides, a refused spider its skeleton. Let in alone, these would pile
     * up at each new try of the game.
     */
    private static boolean followsRefusedPartner(Entity entity) {
        return entity instanceof SpawnedMob mob && mob.mobsblocker$isJockey()
            && (entity.getVehicle() != null && Platform.isSpawnRefused(entity.getVehicle())
                || entity.getPassengers().stream().anyMatch(Platform::isSpawnRefused));
    }
}
