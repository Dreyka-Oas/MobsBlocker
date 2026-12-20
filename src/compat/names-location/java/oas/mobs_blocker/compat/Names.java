package oas.mobs_blocker.compat;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.resources.ResourceLocation;
import oas.mobs_blocker.MobsBlocker;

/** Identifiers and permissions, up to 1.21.8. */
public final class Names {
    private Names() {
    }

    public static ArgumentType<?> entityIdArgument() {
        return ResourceLocationArgument.id();
    }

    public static String entityId(CommandContext<CommandSourceStack> context, String argument) {
        return ResourceLocationArgument.getId(context, argument).toString();
    }

    public static ResourceLocation channel(String name) {
        return ResourceLocation.tryBuild(MobsBlocker.MOD_ID, name);
    }

    public static boolean hasLevel(CommandSourceStack source, int level) {
        return source.hasPermission(level);
    }
}
