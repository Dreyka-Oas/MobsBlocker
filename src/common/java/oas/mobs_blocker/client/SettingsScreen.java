package oas.mobs_blocker.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import oas.mobs_blocker.compat.ScreenBase;
import oas.mobs_blocker.compat.Screens;
import oas.mobs_blocker.config.Settings;
import oas.mobs_blocker.net.SettingsSync;

/**
 * The settings, laid out as in the other Oas mods: a search field on top, the sections down the left, one row per setting on
 * the right. No save button: each change leaves at once and the server answers with what it kept.
 */
public final class SettingsScreen extends ScreenBase {
    private static final int TITLE_Y = 7;
    private static final int SEARCH_Y = 19;
    private static final int SEARCH_WIDTH = 200;
    private static final int TOP = 46;
    private static final int BOTTOM = 32;
    private static final int MARGIN = 8;
    private static final int COLUMN_WIDTH = 84;
    private static final int ROW_HEIGHT = 23;

    /** The one on screen, or null. */
    private static SettingsScreen shown;

    private final RowList rows = new RowList(this::send);
    private final List<AbstractWidget> rowWidgets = new ArrayList<>();
    private final List<Button> sections = new ArrayList<>();
    private Settings settings;
    private Section section = Section.GENERAL;
    private String query = "";
    private int first;

    private SettingsScreen(Settings settings) {
        super(text("title"));
        this.settings = settings;
    }

    /** A message of the server. Runs on the render thread. */
    public static void receive(String message) {
        JsonObject json = JsonParser.parseString(message).getAsJsonObject();
        Settings settings = Settings.DEFAULT.with(json);
        if (shown != null) {
            shown.settings = settings;
            shown.refresh();
        } else if (json.get(SettingsSync.OPEN).getAsBoolean()) {
            Screens.show(new SettingsScreen(settings));
        }
    }

    static Component text(String key, Object... args) {
        return Component.translatable("screen.mobs_blocker." + key, args);
    }

    @Override
    protected void init() {
        shown = this;
        rowWidgets.clear();
        sections.clear();
        StringWidget title = new StringWidget(getTitle(), font);
        title.setX((width - title.getWidth()) / 2);
        title.setY(TITLE_Y);
        addRenderableWidget(title);

        EditBox search = new EditBox(font, (width - SEARCH_WIDTH) / 2, SEARCH_Y, SEARCH_WIDTH, 20, text("search"));
        search.setHint(text("search"));
        search.setValue(query);
        search.setResponder(typed -> {
            query = typed.trim().toLowerCase(Locale.ROOT);
            first = 0;
            refresh();
        });
        addRenderableWidget(search);

        int y = TOP;
        for (Section each : Section.values()) {
            Button button = Button.builder(text("section." + each.key()), pressed -> {
                section = each;
                first = 0;
                refresh();
            }).bounds(MARGIN, y, COLUMN_WIDTH, 20).build();
            sections.add(addRenderableWidget(button));
            y += ROW_HEIGHT;
        }
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, pressed -> onClose())
            .bounds((width - SEARCH_WIDTH) / 2, height - 26, SEARCH_WIDTH, 20).build());
        refresh();
    }

    @Override
    public void removed() {
        shown = null;
        super.removed();
    }

    @Override
    protected void scrolled(int steps) {
        first += steps;
        refresh();
    }

    @Override
    protected int[] separator() {
        int x = MARGIN + COLUMN_WIDTH + MARGIN / 2;
        return new int[] {x, TOP, x + 1, height - BOTTOM};
    }

    private void send(JsonObject change) {
        ClientPlatform.sendChange(change.toString());
    }

    private void refresh() {
        for (Section each : Section.values()) {
            // The section being read is greyed, as an open tab; a search looks in all of them.
            sections.get(each.ordinal()).active = !query.isEmpty() || each != section;
        }
        rowWidgets.forEach(this::removeWidget);
        rowWidgets.clear();

        List<Row> found = query.isEmpty() ? rows.of(section) : rows.matching(query);
        int visible = Math.max(1, (height - BOTTOM - TOP) / ROW_HEIGHT);
        first = Math.max(0, Math.min(first, found.size() - visible));
        int left = MARGIN + COLUMN_WIDTH + MARGIN;
        for (int i = first; i < Math.min(found.size(), first + visible); i++) {
            place(found.get(i), left, TOP + (i - first) * ROW_HEIGHT, width - MARGIN);
        }
    }

    private void place(Row row, int left, int y, int right) {
        List<AbstractWidget> controls = row.controls(settings);
        int x = right;
        for (int i = controls.size() - 1; i >= 0; i--) {
            AbstractWidget control = controls.get(i);
            x -= control.getWidth();
            control.setX(x);
            control.setY(y);
            x -= 2;
            rowWidgets.add(addRenderableWidget(control));
        }
        String name = row.label().getString();
        int room = x - left - 2;
        String clipped = font.width(name) <= room ? name : font.plainSubstrByWidth(name, room - font.width("...")) + "...";
        StringWidget label = new StringWidget(Component.literal(clipped), font);
        label.setX(left);
        label.setY(y + 6);
        label.setTooltip(Tooltip.create(row.hint()));
        rowWidgets.add(addRenderableWidget(label));
    }
}
