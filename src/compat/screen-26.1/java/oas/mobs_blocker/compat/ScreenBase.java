package oas.mobs_blocker.compat;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Drawing and scrolling, 26.1.2 to 26.3. */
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
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        int[] line = separator();
        graphics.fill(line[0], line[1], line[2], line[3], SEPARATOR);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double sideways, double amount) {
        scrolled(amount > 0 ? -1 : 1);
        return true;
    }
}
