package oas.mobs_blocker.compat;

import net.minecraft.server.level.ServerPlayer;

public final class PlayerLanguage {
    private PlayerLanguage() {
    }

    public static String of(ServerPlayer player) {
        return player.clientInformation().language();
    }
}
