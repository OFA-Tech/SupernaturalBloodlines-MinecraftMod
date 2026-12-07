package net.ofatech.supernaturalbloodlines.parts.evolutionrites.mastery;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.server.level.ServerPlayer;
import net.ofatech.supernaturalbloodlines.core.command.ModCommands;
import net.ofatech.supernaturalbloodlines.parts.species.testcmd.TestCommand;

/**
 * {@code /supernaturalbloodlines edit <targets> mastery show|clear|set <skill>} (operators): {@link MasteryCommand}'s own show, clear and choose, for any online player. The server
 * validates {@code set} exactly as it does for the hub: a skill the player may not take is refused with the reason.
 */
public final class MasteryTestCommand {
    private MasteryTestCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(ModCommands.edit(Commands.literal("mastery")
                .then(targeted(Commands.literal("show"), (c, p) -> MasteryCommand.show(p, c.getSource())))
                .then(targeted(Commands.literal("clear"), (c, p) -> MasteryCommand.clear(p, c.getSource())))
                .then(Commands.literal("set").then(targeted(Commands.argument("skill", StringArgumentType.greedyString())
                                .suggests((c, b) -> {
                                    // the options are the first target's: a selector with several players suggests for the first
                                    java.util.Collection<ServerPlayer> who = targetsOrNone(c);
                                    return who.isEmpty() ? b.buildFuture()
                                            : SharedSuggestionProvider.suggest(MasteryChoice.options(who.iterator().next()).stream()
                                                    .filter(o -> o.refusal().isEmpty()).map(o -> o.skill().toString()), b);
                                }),
                        (c, p) -> MasteryCommand.choose(p, c.getSource(), StringArgumentType.getString(c, "skill")))))));
    }

    private static java.util.Collection<ServerPlayer> targetsOrNone(com.mojang.brigadier.context.CommandContext<CommandSourceStack> c) {
        try {
            return ModCommands.targets(c);
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException none) {
            return java.util.List.of();
        }
    }

    private static <B extends ArgumentBuilder<CommandSourceStack, B>> B targeted(B node, TestCommand.Run run) {
        return TestCommand.targeted(node, run);
    }
}
