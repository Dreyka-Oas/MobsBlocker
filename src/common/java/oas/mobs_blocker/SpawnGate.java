package oas.mobs_blocker;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import oas.mobs_blocker.config.Settings;
import oas.mobs_blocker.config.SettingsFile;

/** The two questions every loader asks before letting an entity in. */
public final class SpawnGate {
    private SpawnGate() {
    }

    public static boolean refusesSpawn(EntityType<?> type, Enum<?> reason) {
        Settings settings = SettingsFile.current();
        return settings.enabled() && settings.spawnRules().blocks(type, SpawnKind.of(reason));
    }

    /** @param loaded true for an entity that was already saved in the world */
    public static boolean refusesEntry(Entity entity, boolean loaded) {
        Settings settings = SettingsFile.current();
        return settings.enabled()
            && (settings.removeExistingMobs() || !loaded)
            && !(entity instanceof Player)
            && settings.spawnRules().blocksAll(entity.getType())
            // A group or global rule is about mobs only: "misc" also holds boats, arrows and dropped items.
            && (entity instanceof Mob || settings.rules().containsKey(idOf(entity.getType())));
    }

    /** An entity let in while its mount is refused gets off: riding something that is not in the world breaks both. */
    public static void leaveRefusedMount(Entity entity, boolean loaded) {
        Entity mount = entity.getVehicle();
        if (mount != null && (Platform.isSpawnRefused(mount) || refusesEntry(mount, loaded))) {
            entity.stopRiding();
        }
    }

    public static String idOf(EntityType<?> type) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(type).toString();
    }
}
