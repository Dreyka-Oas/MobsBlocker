package oas.mobs_blocker;

import java.nio.file.Path;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.network.PacketDistributor;
import oas.mobs_blocker.compat.SettingsPayload;

/** What the shared code asks from the loader. */
public final class Platform {
    private Platform() {
    }

    public static Path configDir() {
        return FMLPaths.CONFIGDIR.get();
    }

    public static boolean hasMod(ServerPlayer player) {
        return player.connection.hasChannel(SettingsPayload.TYPE);
    }

    public static void sendSettings(ServerPlayer player, String json) {
        PacketDistributor.sendToPlayer(player, new SettingsPayload(json));
    }

    public static boolean isSpawnRefused(Entity entity) {
        return entity instanceof Mob mob && mob.isSpawnCancelled();
    }
}
