package oas.mobs_blocker.forge;

import java.util.function.Predicate;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import oas.mobs_blocker.command.SpawnBlockerCommand;
import oas.mobs_blocker.config.SettingsFile;

/** Forge from 1.21.8: one bus per event, a listener cancels by returning true. */
final class ForgeEvents {
    private ForgeEvents() {
    }

    static void register() {
        RegisterCommandsEvent.BUS.addListener(event -> SpawnBlockerCommand.register(event.getDispatcher()));
        TickEvent.ServerTickEvent.Post.BUS.addListener(event -> SettingsFile.tick());
        MobSpawnEvent.FinalizeSpawn.BUS.addListener((Predicate<MobSpawnEvent.FinalizeSpawn>) MobsBlockerForge::onSpawn);
        EntityJoinLevelEvent.BUS.addListener((Predicate<EntityJoinLevelEvent>) MobsBlockerForge::onEntry);
    }
}
