package oas.mobs_blocker.neoforge;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import oas.mobs_blocker.MobsBlocker;
import oas.mobs_blocker.SpawnGate;
import oas.mobs_blocker.client.SettingsScreen;
import oas.mobs_blocker.command.SpawnBlockerCommand;
import oas.mobs_blocker.compat.ChangePayload;
import oas.mobs_blocker.compat.SettingsPayload;
import oas.mobs_blocker.config.SettingsFile;
import oas.mobs_blocker.net.SettingsSync;

@Mod(MobsBlocker.MOD_ID)
public final class MobsBlockerNeoForge {
    public MobsBlockerNeoForge(IEventBus modBus) {
        SettingsFile.load();
        modBus.addListener(MobsBlockerNeoForge::registerPayloads);
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> SpawnBlockerCommand.register(event.getDispatcher()));
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> SettingsFile.tick());
        NeoForge.EVENT_BUS.addListener(MobsBlockerNeoForge::onSpawn);
        NeoForge.EVENT_BUS.addListener(MobsBlockerNeoForge::onEntry);
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        // Optional: players without the mod can join, and players with it can join any server. Both handlers run on the main thread.
        event.registrar("1").optional()
            .playToClient(SettingsPayload.TYPE, SettingsPayload.CODEC, (payload, context) -> SettingsScreen.receive(payload.json()))
            .playToServer(ChangePayload.TYPE, ChangePayload.CODEC, (payload, context) -> SettingsSync.change((ServerPlayer) context.player(), payload.json()));
    }

    private static void onSpawn(FinalizeSpawnEvent event) {
        if (SpawnGate.refusesSpawn(event.getEntity().getType(), event.getSpawnType())) {
            // Cancelling skips the equipment and the jockeys, the second call keeps the mob out. No discard() here: the game
            // logs a warning for each removed mob it then tries to add.
            event.setCanceled(true);
            event.setSpawnCancelled(true);
        }
    }

    private static void onEntry(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (SpawnGate.refusesEntry(event.getEntity(), event.loadedFromDisk())) {
            event.getEntity().stopRiding();
            event.setCanceled(true);
        } else {
            SpawnGate.leaveRefusedMount(event.getEntity(), event.loadedFromDisk());
        }
    }
}
