package oas.mobs_blocker.fabric;

/** Added to every mob: what was decided when the game told why it spawns, kept until the mob asks to enter the world. */
public interface SpawnedMob {
    void mobsblocker$decide(Enum<?> reason);

    boolean mobsblocker$isRefused();

    /** True for a mob made by another one to ride it or to carry it. */
    boolean mobsblocker$isJockey();
}
