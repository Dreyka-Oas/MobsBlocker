package oas.mobs_blocker.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.EntityType;
import oas.mobs_blocker.SpawnKind;
import oas.mobs_blocker.SpawnRules;
import oas.mobs_blocker.config.Settings;

/**
 * The rules of one mob, one group or everything: a button per way to spawn, red when blocked, green when let in, and paler
 * while the row has no rule of its own and only shows what it gets from its group.
 *
 * @param type the mob, or null for a group
 */
record RulesRow(String key, Component label, Component hint, EntityType<?> type, Consumer<JsonObject> send) implements Row {
    private static final int KIND_WIDTH = 44;

    static Button resetButton(Button.OnPress onPress) {
        return Button.builder(Component.literal("\u21BA"), onPress).bounds(0, 0, 20, 20)
            .tooltip(Tooltip.create(SettingsScreen.text("reset"))).build();
    }

    @Override
    public List<AbstractWidget> controls(Settings settings) {
        boolean own = settings.rules().containsKey(key);
        int mask = own ? SpawnRules.mask(settings.rules().get(key)) : inherited(settings);
        List<AbstractWidget> controls = new ArrayList<>();
        for (SpawnKind kind : SpawnKind.values()) {
            boolean blocked = (mask & kind.bit()) != 0;
            MutableComponent name = SettingsScreen.text("kind." + kind.rule()).copy().withStyle(color(blocked, own));
            Component hint = SettingsScreen.text("kind." + kind.rule() + ".hint", SettingsScreen.text(blocked ? "blocked" : "allowed"));
            controls.add(Button.builder(name, pressed -> set(rules(mask ^ kind.bit()))).bounds(0, 0, KIND_WIDTH, 20)
                .tooltip(Tooltip.create(hint)).build());
        }
        Button reset = resetButton(pressed -> set(JsonNull.INSTANCE));
        reset.active = own;
        controls.add(reset);
        return controls;
    }

    private static ChatFormatting color(boolean blocked, boolean own) {
        if (own) {
            return blocked ? ChatFormatting.RED : ChatFormatting.GREEN;
        }
        return blocked ? ChatFormatting.DARK_RED : ChatFormatting.GRAY;
    }

    private int inherited(Settings settings) {
        int mask = 0;
        for (SpawnKind kind : SpawnKind.values()) {
            if (type != null && settings.spawnRules().blocks(type, kind)) {
                mask |= kind.bit();
            }
        }
        return mask;
    }

    /** For a group, letting everything in is the same as no rule; for a mob it is an exception to its group. */
    private JsonElement rules(int mask) {
        if (mask == 0 && type == null) {
            return JsonNull.INSTANCE;
        }
        JsonArray names = new JsonArray();
        SpawnRules.names(mask).forEach(names::add);
        return names;
    }

    private void set(JsonElement rules) {
        JsonObject entry = new JsonObject();
        entry.add(key, rules);
        JsonObject change = new JsonObject();
        change.add(Settings.RULES, entry);
        send.accept(change);
    }
}
