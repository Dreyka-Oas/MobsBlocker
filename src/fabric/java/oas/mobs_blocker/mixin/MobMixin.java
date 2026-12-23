package oas.mobs_blocker.mixin;

import net.minecraft.world.entity.Mob;
import oas.mobs_blocker.SpawnGate;
import oas.mobs_blocker.fabric.SpawnedMob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Keeps on each mob the answer given when it spawned, read again at the doors of the world. */
@Mixin(Mob.class)
abstract class MobMixin implements SpawnedMob {
    @Unique
    private boolean mobsblocker$refused;
    @Unique
    private boolean mobsblocker$jockey;

    @Override
    public void mobsblocker$decide(Enum<?> reason) {
        mobsblocker$refused = SpawnGate.refusesSpawn(((Mob) (Object) this).getType(), reason);
        mobsblocker$jockey = reason.name().equals("JOCKEY");
    }

    @Override
    public boolean mobsblocker$isRefused() {
        return mobsblocker$refused;
    }

    @Override
    public boolean mobsblocker$isJockey() {
        return mobsblocker$jockey;
    }
}
