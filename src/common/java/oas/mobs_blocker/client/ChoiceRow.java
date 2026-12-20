package oas.mobs_blocker.client;

import com.google.gson.JsonObject;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.ToIntFunction;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import oas.mobs_blocker.config.Settings;

/** A value picked by clicking through a few choices. A yes or no counts as 1 or 0. The first choice is the default. */
record ChoiceRow(String key, List<Integer> choices, boolean yesNo, ToIntFunction<Settings> value, Consumer<JsonObject> send) implements Row {
    @Override
    public Component label() {
        return SettingsScreen.text("option." + key);
    }

    @Override
    public Component hint() {
        return SettingsScreen.text("option." + key + ".hint");
    }

    @Override
    public List<AbstractWidget> controls(Settings settings) {
        int now = value.applyAsInt(settings);
        // A value typed in the file that is none of the choices: indexOf gives -1, the next click picks the first one.
        int next = choices.get((choices.indexOf(now) + 1) % choices.size());
        Component shown = yesNo ? CommonComponents.optionStatus(now == 1) : Component.literal(String.valueOf(now));
        Button change = Button.builder(shown, pressed -> set(next)).bounds(0, 0, 68, 20).tooltip(Tooltip.create(hint())).build();
        Button reset = RulesRow.resetButton(pressed -> set(choices.get(0)));
        reset.active = now != choices.get(0);
        return List.of(change, reset);
    }

    private void set(int chosen) {
        JsonObject change = new JsonObject();
        if (yesNo) {
            change.addProperty(key, chosen == 1);
        } else {
            change.addProperty(key, chosen);
        }
        send.accept(change);
    }
}
