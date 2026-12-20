package oas.mobs_blocker.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** Opening a screen, up to 26.1.2. */
public final class Screens {
    private Screens() {
    }

    public static void show(Screen screen) {
        Minecraft.getInstance().setScreen(screen);
    }
}
