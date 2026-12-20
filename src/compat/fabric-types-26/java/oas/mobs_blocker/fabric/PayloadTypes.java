package oas.mobs_blocker.fabric;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import oas.mobs_blocker.compat.ChangePayload;
import oas.mobs_blocker.compat.SettingsPayload;

/** The names of Fabric API from 26.1.2. */
final class PayloadTypes {
    private PayloadTypes() {
    }

    static void register() {
        PayloadTypeRegistry.clientboundPlay().register(SettingsPayload.TYPE, SettingsPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(ChangePayload.TYPE, ChangePayload.CODEC);
    }
}
