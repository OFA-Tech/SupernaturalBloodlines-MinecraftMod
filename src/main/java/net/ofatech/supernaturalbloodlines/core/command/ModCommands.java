package net.ofatech.supernaturalbloodlines.core.command;

import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Collection;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.server.level.ServerPlayer;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

/**
 * The one command root of the mod, {@code /supernaturalbloodlines}. Every command class builds its branch under {@link #root()} and registers it; Brigadier merges
 * the branches of the same name, so no part knows another's. Player commands hang straight off the root ({@code bloodline}, {@code pack}, {@code group}, {@code ward});
 * the operator's are under {@link #admin()} (the server's own switches and tools) and {@link #edit} (set the state of one or more players).
 */
public final class ModCommands {
    /** The name of the {@code edit} target argument. */
    public static final String TARGETS = "targets";

    private ModCommands() {
    }

    public static LiteralArgumentBuilder<CommandSourceStack> root() {
        return Commands.literal(SupernaturalBloodlines.MODID);
    }

    private static boolean op(CommandSourceStack s) {
        return s.hasPermission(2);
    }

    /** The {@code admin} branch (permission 2) of the root; hang the operator's tools on it. */
    public static LiteralArgumentBuilder<CommandSourceStack> admin() {
        return Commands.literal("admin").requires(ModCommands::op);
    }

    /** The root with {@code edit <targets>} (permission 2; any number of players, as a selector) and {@code group} under it. */
    public static LiteralArgumentBuilder<CommandSourceStack> edit(ArgumentBuilder<CommandSourceStack, ?> group) {
        return root().then(Commands.literal("edit").requires(ModCommands::op)
                .then(Commands.argument(TARGETS, EntityArgument.players()).then(group)));
    }

    public static Collection<ServerPlayer> targets(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        return EntityArgument.getPlayers(c, TARGETS);
    }

    /** The command a player types or a click runs, without the slash: {@code command} is the path below the root. */
    public static String typed(String command) {
        return SupernaturalBloodlines.MODID + " " + command;
    }
}
