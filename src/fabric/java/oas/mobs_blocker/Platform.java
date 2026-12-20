package oas.mobs_blocker;

import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import oas.mobs_blocker.fabric.FabricNetwork;
import oas.mobs_blocker.fabric.SpawnedMob;

/** What the shared code asks from the loader. */
public final class Platform {
    private Platform() {
    }

    public static Path configDir() {
        return FabricLoader.getInstance().getConfigDir();
    }

    public static boolean hasMod(ServerPlayer player) {
        return FabricNetwork.hasMod(player);
    }

    public static void sendSettings(ServerPlayer player, String json) {
        FabricNetwork.sendSettings(player, json);
    }

    public static boolean isSpawnRefused(Entity entity) {
        return entity instanceof SpawnedMob mob && mob.mobsblocker$isRefused();
    }
}
