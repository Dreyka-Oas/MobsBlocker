package oas.mobs_blocker.compat;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.PermissionLevel;

/** Entity ids in commands and permissions, from 1.21.11. */
public final class Names {
    private Names() {
    }

    public static ArgumentType<?> entityIdArgument() {
        return IdentifierArgument.id();
    }

    public static String entityId(CommandContext<CommandSourceStack> context, String argument) {
        return IdentifierArgument.getId(context, argument).toString();
    }

    public static boolean hasLevel(CommandSourceStack source, int level) {
        return source.permissions().hasPermission(new Permission.HasCommandLevel(PermissionLevel.byId(level)));
    }
}
