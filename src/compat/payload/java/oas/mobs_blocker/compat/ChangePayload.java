package oas.mobs_blocker.compat;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import oas.mobs_blocker.net.SettingsSync;

/** Client to server: the value changed on the screen. */
public record ChangePayload(String json) implements CustomPacketPayload {
    public static final Type<ChangePayload> TYPE = new Type<>(Names.channel("change"));
    public static final StreamCodec<ByteBuf, ChangePayload> CODEC =
        ByteBufCodecs.stringUtf8(SettingsSync.MAX_LENGTH).map(ChangePayload::new, ChangePayload::json);

    @Override
    public Type<ChangePayload> type() {
        return TYPE;
    }
}
