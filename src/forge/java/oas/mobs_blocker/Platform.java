package oas.mobs_blocker;

import java.nio.file.Path;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.fml.loading.FMLPaths;
import oas.mobs_blocker.forge.ForgeNetwork;

/** What the shared code asks from the loader. */
public final class Platform {
    private Platform() {
    }

    public static Path configDir() {
        return FMLPaths.CONFIGDIR.get();
    }

    public static boolean hasMod(ServerPlayer player) {
        return ForgeNetwork.hasMod(player);
    }

    public static void sendSettings(ServerPlayer player, String json) {
        ForgeNetwork.sendSettings(player, json);
    }

    public static boolean isSpawnRefused(Entity entity) {
        return entity instanceof Mob mob && mob.isSpawnCancelled();
    }
}
