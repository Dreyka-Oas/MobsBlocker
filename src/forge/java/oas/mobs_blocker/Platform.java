package oas.mobs_blocker;

import java.nio.file.Path;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.fml.loading.FMLPaths;

/** What the shared code asks from the loader. */
public final class Platform {
    private Platform() {
    }

    public static Path configDir() {
        return FMLPaths.CONFIGDIR.get();
    }

    public static boolean isSpawnRefused(Entity entity) {
        return entity instanceof Mob mob && mob.isSpawnCancelled();
    }
}
