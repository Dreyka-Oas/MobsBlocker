package oas.mobs_blocker.config;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import oas.dreyka.oascore.api.OasConfig;
import oas.dreyka.oascore.api.OasOptions;
import oas.dreyka.oascore.api.OptionGroup;
import oas.dreyka.oascore.api.option.BoolOption;
import oas.dreyka.oascore.api.option.FlagLine;
import oas.dreyka.oascore.api.option.FlagsOption;
import oas.dreyka.oascore.api.option.IntOption;
import oas.mobs_blocker.MobsBlocker;
import oas.mobs_blocker.Platform;
import oas.mobs_blocker.SpawnKind;
import oas.mobs_blocker.SpawnRules;

/** Every setting of the mod: OasCore keeps the file, draws the screen and sends the changes. */
public final class BlockerOptions {
    public static final String GLOBAL = "global_settings";
    public static final String GROUP_PREFIX = "preset:";
    public static final List<String> GROUPS = List.of("monsters", "creatures", "ambient", "water", "misc");
    static final String CATEGORY = "general";
    /** Alive for the game, but nothing that spawns: a rule about them would only surprise. */
    private static final List<String> NOT_MOBS = List.of("minecraft:player", "minecraft:armor_stand", "minecraft:mannequin");

    private static final String GROUP_LINES = "groups";
    /** Operator level of the server owner, the highest of the game. */
    private static final int OWNER_LEVEL = 4;

    public static final OasOptions OPTIONS = OasConfig.define(MobsBlocker.MOD_ID).rulesLevel(OWNER_LEVEL);
    private static final OptionGroup GENERAL = OPTIONS.rules(CATEGORY);
    public static final BoolOption ENABLED = GENERAL.bool("enabled", true);
    public static final BoolOption REMOVE_EXISTING_MOBS = GENERAL.bool("removeExistingMobs", true);
    public static final IntOption COMMAND_PERMISSION_LEVEL = GENERAL.integer("commandPermissionLevel", OWNER_LEVEL, 0, OWNER_LEVEL);
    public static final FlagsOption<SpawnKind> RULES = GENERAL.flags("rules", SpawnKind.class, groupLines(), BlockerOptions::mobLines);

    private BlockerOptions() {
    }

    public static void register() {
        OldSettings.takeOver(Platform.configDir());
        OasConfig.register(OPTIONS);
    }

    private static List<FlagLine> groupLines() {
        List<FlagLine> lines = new ArrayList<>();
        lines.add(new FlagLine(GLOBAL, "", "mobs_blocker.group.global", GROUP_LINES));
        GROUPS.forEach(group -> lines.add(new FlagLine(GROUP_PREFIX + group, GLOBAL, "mobs_blocker.group." + group, GROUP_LINES)));
        return lines;
    }

    private static List<FlagLine> mobLines() {
        Stream<EntityType<?>> types = BuiltInRegistries.ENTITY_TYPE.stream();
        return types.filter(type -> DefaultAttributes.hasSupplier(type) && !NOT_MOBS.contains(SpawnRules.idOf(type)))
            .map(type -> new FlagLine(SpawnRules.idOf(type), SpawnRules.groupOf(type), type.getDescriptionId(), "mobs"))
            .toList();
    }
}
