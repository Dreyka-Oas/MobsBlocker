package oas.mobs_blocker.compat;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.serialization.MapCodec;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.function.IntSupplier;
import java.util.function.Predicate;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.server.permissions.PermissionSet;

/** The pieces a command is built with, from 26.4: the game refuses to start on plain Brigadier ones. */
public final class CommandParts {
    private CommandParts() {
    }

    public static Predicate<CommandSourceStack> level(IntSupplier level) {
        return Commands.hasPermission(new LevelCheck(level));
    }

    public static ArgumentType<String> word() {
        return StringArgument.word();
    }

    public static ArgumentType<String> greedyString() {
        return StringArgument.greedyString();
    }

    public static SuggestionProvider<CommandSourceStack> suggestions(Function<SuggestionsBuilder, CompletableFuture<Suggestions>> names) {
        return SuggestionProviders.serverOnly((server, context, builder) -> names.apply(builder));
    }

    /** Asks for the level at each use, so a change in the settings counts at once. */
    private record LevelCheck(IntSupplier level) implements PermissionCheck {
        @Override
        public boolean check(PermissionSet permissions) {
            return permissions.hasPermission(new Permission.HasCommandLevel(PermissionLevel.byId(level.getAsInt())));
        }

        @Override
        public MapCodec<LevelCheck> codec() {
            return MapCodec.unit(this);
        }
    }
}
