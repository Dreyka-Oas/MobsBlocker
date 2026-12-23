package oas.mobs_blocker;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Id and log shared by every loader. */
public final class MobsBlocker {
    public static final String MOD_ID = "mobs_blocker";
    public static final Logger LOGGER = LogManager.getLogger(MOD_ID);

    private MobsBlocker() {
    }
}
