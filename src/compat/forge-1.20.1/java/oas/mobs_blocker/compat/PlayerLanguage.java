package oas.mobs_blocker.compat;

import net.minecraft.server.level.ServerPlayer;

public final class PlayerLanguage {
    private PlayerLanguage() {
    }

    /** Kept by Forge, the game itself throws it away. */
    public static String of(ServerPlayer player) {
        return player.getLanguage();
    }
}
