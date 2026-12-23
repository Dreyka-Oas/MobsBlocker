package oas.mobs_blocker.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.CommandNode;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.ResourceArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import oas.mobs_blocker.SpawnRules;

/**
 * /summon never looks whether its mob got in: it would say "Summoned new Wither" for a blocked one. Its own code still
 * runs, only its answer is held back until this class knows whether the mob was refused.
 */
public final class SummonReply {
    /** The types refused during the /summon this thread is running, null the rest of the time. */
    private static final ThreadLocal<Set<EntityType<?>>> REFUSED = new ThreadLocal<>();

    private SummonReply() {
    }

    public static void refused(EntityType<?> type) {
        Set<EntityType<?>> refused = REFUSED.get();
        if (refused != null) {
            refused.add(type);
        }
    }

    static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        CommandNode<CommandSourceStack> summon = dispatcher.getRoot().getChild("summon");
        if (summon != null) {
            wrapChildren(summon);
        }
    }

    private static void wrapChildren(CommandNode<CommandSourceStack> parent) {
        for (CommandNode<CommandSourceStack> child : List.copyOf(parent.getChildren())) {
            Command<CommandSourceStack> original = child.getCommand();
            if (original != null) {
                // Adding a node whose name is taken only gives its command to the one already there.
                parent.addChild(child.createBuilder().executes(context -> run(original, context)).build());
            }
            wrapChildren(child);
        }
    }

    private static int run(Command<CommandSourceStack> original, CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        HeldReply reply = new HeldReply();
        Set<EntityType<?>> refused = new HashSet<>();
        int result;
        REFUSED.set(refused);
        try {
            result = original.run(context.copyFor(source.withSource(reply)));
        } finally {
            REFUSED.remove();
        }
        EntityType<?> type = ResourceArgument.getSummonableEntityType(context, "entity").value();
        if (refused.contains(type)) {
            source.sendFailure(Messages.text(source, "summon_blocked", SpawnRules.idOf(type)));
            return 0;
        }
        if (reply.text != null) {
            source.sendSuccess(() -> reply.text, true);
        }
        return result;
    }

    private static final class HeldReply implements CommandSource {
        private Component text;

        @Override
        public void sendSystemMessage(Component message) {
            text = message;
        }

        @Override
        public boolean acceptsSuccess() {
            return true;
        }

        @Override
        public boolean acceptsFailure() {
            return true;
        }

        @Override
        public boolean shouldInformAdmins() {
            return false;
        }
    }
}
