package oas.mobs_blocker.compat;

import net.minecraft.server.level.ServerPlayer;
import oas.mobs_blocker.fabric.LanguageHolder;

public final class PlayerLanguage {
    private PlayerLanguage() {
    }

    public static String of(ServerPlayer player) {
        return ((LanguageHolder) player).mobsblocker$language();
    }
}
