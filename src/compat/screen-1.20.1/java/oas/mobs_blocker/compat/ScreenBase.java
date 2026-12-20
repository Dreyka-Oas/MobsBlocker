package oas.mobs_blocker.compat;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Drawing and scrolling, 1.20.1. */
public abstract class ScreenBase extends Screen {
    private static final int SEPARATOR = 0x33FFFFFF;

    protected ScreenBase(Component title) {
        super(title);
    }

    /** @param steps rows to go down, negative to go up */
    protected abstract void scrolled(int steps);

    /** Left, top, right and bottom of the line between the sections and the rows. */
    protected abstract int[] separator();

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        int[] line = separator();
        graphics.fill(line[0], line[1], line[2], line[3], SEPARATOR);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double amount) {
        scrolled(amount > 0 ? -1 : 1);
        return true;
    }
}
