package oas.mobs_blocker;

import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.entity.Entity;
import oas.mobs_blocker.fabric.SpawnedMob;

/** What the shared code asks from the loader. */
public final class Platform {
    private Platform() {
    }

    public static Path configDir() {
        return FabricLoader.getInstance().getConfigDir();
    }

    public static boolean isSpawnRefused(Entity entity) {
        return entity instanceof SpawnedMob mob && mob.mobsblocker$isRefused();
    }
}
