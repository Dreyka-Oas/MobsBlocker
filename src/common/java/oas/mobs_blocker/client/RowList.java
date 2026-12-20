package oas.mobs_blocker.client;

import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import oas.mobs_blocker.SpawnGate;
import oas.mobs_blocker.SpawnRules;
import oas.mobs_blocker.config.Settings;

/** Every row of the screen, built once per opening. */
final class RowList {
    /** Alive for the game, but nothing that spawns: a rule about them would only surprise. */
    private static final List<String> NOT_MOBS = List.of("minecraft:player", "minecraft:armor_stand", "minecraft:mannequin");

    private final Map<Section, List<Row>> sections = new EnumMap<>(Section.class);

    RowList(Consumer<JsonObject> send) {
        sections.put(Section.GENERAL, List.of(
            new ChoiceRow(Settings.ENABLED, List.of(1, 0), true, settings -> settings.enabled() ? 1 : 0, send),
            new ChoiceRow(Settings.REMOVE_EXISTING, List.of(1, 0), true, settings -> settings.removeExistingMobs() ? 1 : 0, send),
            new ChoiceRow(Settings.PERMISSION, List.of(4, 3, 2, 1, 0), false, Settings::commandPermissionLevel, send),
            new ChoiceRow(Settings.FILE_CHECK, List.of(1, 5, 10, 30, 60, 0), false, Settings::fileCheckSeconds, send)
        ));

        List<Row> groups = new ArrayList<>();
        groups.add(new RulesRow(SpawnRules.GLOBAL_KEY, SettingsScreen.text("group.global"), SettingsScreen.text("group.global.hint"), null, send));
        for (String preset : SpawnRules.PRESETS) {
            groups.add(new RulesRow(SpawnRules.PRESET_PREFIX + preset, SettingsScreen.text("group." + preset),
                SettingsScreen.text("group." + preset + ".hint"), null, send));
        }
        sections.put(Section.GROUPS, groups);

        List<Row> mobs = new ArrayList<>();
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            String id = SpawnGate.idOf(type);
            if (DefaultAttributes.hasSupplier(type) && !NOT_MOBS.contains(id)) {
                mobs.add(new RulesRow(id, type.getDescription(), Component.literal(id), type, send));
            }
        }
        mobs.sort(Comparator.comparing(row -> row.label().getString(), String.CASE_INSENSITIVE_ORDER));
        sections.put(Section.MOBS, mobs);
    }

    List<Row> of(Section section) {
        return sections.get(section);
    }

    List<Row> matching(String query) {
        return sections.values().stream().flatMap(List::stream)
            .filter(row -> row.label().getString().toLowerCase(Locale.ROOT).contains(query) || row.key().contains(query))
            .toList();
    }
}
