package oas.mobs_blocker.mixin;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.level.ServerLevelAccessor;
import oas.mobs_blocker.fabric.SpawnedMob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The only moment the game says why a mob spawns, 1.20.1. */
@Mixin(Mob.class)
abstract class SpawnReasonMixin {
    @Inject(method = "finalizeSpawn", at = @At("HEAD"))
    private void mobsblocker$decide(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, SpawnGroupData group,
                                    CompoundTag tag, CallbackInfoReturnable<SpawnGroupData> result) {
        ((SpawnedMob) this).mobsblocker$decide(reason);
    }
}
