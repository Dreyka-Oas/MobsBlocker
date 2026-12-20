package oas.mobs_blocker.client;

import java.util.Locale;

enum Section {
    GENERAL,
    GROUPS,
    MOBS;

    String key() {
        return name().toLowerCase(Locale.ROOT);
    }
}
