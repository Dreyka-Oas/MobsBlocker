package oas.mobs_blocker.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.entity.EntityAccess;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;
import oas.mobs_blocker.fabric.EntryGate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Every entity of a server world goes through here, new or loaded. */
@Mixin(PersistentEntitySectionManager.class)
abstract class EntityManagerMixin {
    @Inject(method = "addEntity", at = @At("HEAD"), cancellable = true)
    private void mobsblocker$refuse(EntityAccess access, boolean loaded, CallbackInfoReturnable<Boolean> result) {
        if (access instanceof Entity entity && EntryGate.refuses(entity, loaded)) {
            result.setReturnValue(false);
        }
    }
}
