package oas.mobs_blocker.compat;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import oas.mobs_blocker.net.SettingsSync;

/** Server to client: all the settings. */
public record SettingsPayload(String json) implements CustomPacketPayload {
    public static final Type<SettingsPayload> TYPE = new Type<>(Names.channel("settings"));
    public static final StreamCodec<ByteBuf, SettingsPayload> CODEC =
        ByteBufCodecs.stringUtf8(SettingsSync.MAX_LENGTH).map(SettingsPayload::new, SettingsPayload::json);

    @Override
    public Type<SettingsPayload> type() {
        return TYPE;
    }
}
