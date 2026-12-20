package oas.mobs_blocker.mixin;

import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.entity.Entity;
import oas.mobs_blocker.fabric.EntryGate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Mobs made with a new chunk are saved then loaded again, which forgets why they spawned: they are refused here. */
@Mixin(WorldGenRegion.class)
abstract class WorldGenRegionMixin {
    @Inject(method = "addFreshEntity", at = @At("HEAD"), cancellable = true)
    private void mobsblocker$refuse(Entity entity, CallbackInfoReturnable<Boolean> result) {
        if (EntryGate.refuses(entity, false)) {
            result.setReturnValue(false);
        }
    }
}
