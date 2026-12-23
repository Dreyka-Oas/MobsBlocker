package oas.mobs_blocker;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import oas.mobs_blocker.command.SummonReply;
import oas.mobs_blocker.config.BlockerOptions;

/** The two questions every loader asks before letting an entity in. */
public final class SpawnGate {
    private SpawnGate() {
    }

    public static boolean refusesSpawn(EntityType<?> type, Enum<?> reason) {
        boolean refused = BlockerOptions.ENABLED.get() && SpawnRules.current().blocks(type, SpawnKind.of(reason));
        if (refused) {
            SummonReply.refused(type);
        }
        return refused;
    }

    /** @param loaded true for an entity that was already saved in the world */
    public static boolean refusesEntry(Entity entity, boolean loaded) {
        EntityType<?> type = entity.getType();
        boolean refused = BlockerOptions.ENABLED.get()
            && (BlockerOptions.REMOVE_EXISTING_MOBS.get() || !loaded)
            && !(entity instanceof Player)
            && SpawnRules.current().blocksAll(type)
            // A group or global rule is about mobs only: "misc" also holds boats, arrows and dropped items.
            && (entity instanceof Mob || SpawnRules.current().names(type));
        if (refused) {
            SummonReply.refused(type);
        }
        return refused;
    }

    /** An entity let in while its mount is refused gets off: riding something that is not in the world breaks both. */
    public static void leaveRefusedMount(Entity entity, boolean loaded) {
        Entity mount = entity.getVehicle();
        if (mount != null && (Platform.isSpawnRefused(mount) || refusesEntry(mount, loaded))) {
            entity.stopRiding();
        }
    }
}
