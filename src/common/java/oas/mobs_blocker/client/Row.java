package oas.mobs_blocker.client;

import java.util.List;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import oas.mobs_blocker.config.Settings;

/** One setting on one line. */
interface Row {
    /** The key in the file, which a search may name. */
    String key();

    Component label();

    Component hint();

    /** The buttons of the right side, from left to right, showing these settings. */
    List<AbstractWidget> controls(Settings settings);
}
