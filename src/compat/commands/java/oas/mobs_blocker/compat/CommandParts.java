package oas.mobs_blocker.compat;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.function.IntSupplier;
import java.util.function.Predicate;
import net.minecraft.commands.CommandSourceStack;

/** The pieces a command is built with, up to 26.3: plain Brigadier. */
public final class CommandParts {
    private CommandParts() {
    }

    public static Predicate<CommandSourceStack> level(IntSupplier level) {
        return source -> Names.hasLevel(source, level.getAsInt());
    }

    public static ArgumentType<String> word() {
        return StringArgumentType.word();
    }

    public static ArgumentType<String> greedyString() {
        return StringArgumentType.greedyString();
    }

    public static SuggestionProvider<CommandSourceStack> suggestions(Function<SuggestionsBuilder, CompletableFuture<Suggestions>> names) {
        return (context, builder) -> names.apply(builder);
    }
}
