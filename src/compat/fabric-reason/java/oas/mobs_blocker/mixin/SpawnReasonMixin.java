package oas.mobs_blocker.mixin;

import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.level.ServerLevelAccessor;
import oas.mobs_blocker.fabric.SpawnedMob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The only moment the game says why a mob spawns, from 1.21.4. */
@Mixin(Mob.class)
abstract class SpawnReasonMixin {
    @Inject(method = "finalizeSpawn", at = @At("HEAD"))
    private void mobsblocker$decide(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, SpawnGroupData group,
                                    CallbackInfoReturnable<SpawnGroupData> result) {
        ((SpawnedMob) this).mobsblocker$decide(reason);
    }
}
