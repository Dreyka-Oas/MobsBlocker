package oas.mobs_blocker;

import java.util.Locale;

/** How a mob arrives in the world. Each kind is one bit, so a set of rules is a single number. */
public enum SpawnKind {
    NATURAL,
    SPAWNER,
    EGG,
    COMMAND;

    public static final int ALL = (1 << values().length) - 1;

    public int bit() {
        return 1 << ordinal();
    }

    public String rule() {
        return name().toLowerCase(Locale.ROOT);
    }

    /**
     * Reads the game's own spawn reason by name: its class was renamed and its entries grew between versions, the names
     * looked for here did not change meaning. Breeding, structures, raids and the like count as natural.
     */
    public static SpawnKind of(Enum<?> reason) {
        String name = reason.name();
        if (name.contains("SPAWNER")) {
            return SPAWNER;
        }
        if (name.equals("COMMAND")) {
            return COMMAND;
        }
        if (name.equals("DISPENSER") || name.contains("EGG") || name.contains("SPAWN_ITEM")) {
            return EGG;
        }
        return NATURAL;
    }
}
