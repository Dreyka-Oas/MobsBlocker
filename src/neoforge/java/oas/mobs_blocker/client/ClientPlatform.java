package oas.mobs_blocker.client;

import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import oas.mobs_blocker.compat.ChangePayload;

final class ClientPlatform {
    private ClientPlatform() {
    }

    /** The game's own packet: the NeoForge helper for this moved to another class in 1.21.8. */
    static void sendChange(String json) {
        Minecraft.getInstance().getConnection().send(new ServerboundCustomPayloadPacket(new ChangePayload(json)));
    }
}
