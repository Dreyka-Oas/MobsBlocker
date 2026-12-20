package oas.mobs_blocker.forge;

import net.minecraft.network.FriendlyByteBuf;
import oas.mobs_blocker.net.SettingsSync;

/** Client to server: the value changed on the screen. */
public record ChangeMessage(String json) {
    static ChangeMessage read(FriendlyByteBuf buffer) {
        return new ChangeMessage(buffer.readUtf(SettingsSync.MAX_LENGTH));
    }

    void write(FriendlyByteBuf buffer) {
        buffer.writeUtf(json, SettingsSync.MAX_LENGTH);
    }
}
