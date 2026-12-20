package oas.mobs_blocker.forge;

import net.minecraft.network.FriendlyByteBuf;
import oas.mobs_blocker.net.SettingsSync;

/** Server to client: all the settings. */
public record SettingsMessage(String json) {
    static SettingsMessage read(FriendlyByteBuf buffer) {
        return new SettingsMessage(buffer.readUtf(SettingsSync.MAX_LENGTH));
    }

    void write(FriendlyByteBuf buffer) {
        buffer.writeUtf(json, SettingsSync.MAX_LENGTH);
    }
}
