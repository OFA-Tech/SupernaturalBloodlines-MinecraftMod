package net.ofatech.supernaturalbloodlines.parts.evolutionrites.mastery;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.server.level.ServerPlayer;
import net.ofatech.supernaturalbloodlines.parts.species.testcmd.TestCommand;

/**
 * {@code /sb test mastery show|clear|set <skill> [player]} (operators): {@link MasteryCommand}'s own show, clear and choose, for any online player. The server
 * validates {@code set} exactly as it does for the hub: a skill the player may not take is refused with the reason.
 */
public final class MasteryTestCommand {
    private MasteryTestCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("sb").then(TestCommand.root().then(Commands.literal("mastery")
                .then(targeted(Commands.literal("show"), (c, p) -> MasteryCommand.show(p, c.getSource())))
                .then(targeted(Commands.literal("clear"), (c, p) -> MasteryCommand.clear(p, c.getSource())))
                .then(Commands.literal("set").then(targeted(Commands.argument("skill", StringArgumentType.word())
                                .suggests((c, b) -> c.getSource().getPlayer() == null ? b.buildFuture()
                                        : SharedSuggestionProvider.suggest(MasteryChoice.options(c.getSource().getPlayerOrException()).stream()
                                                .filter(o -> o.refusal().isEmpty()).map(o -> o.skill().toString()), b)),
                        (c, p) -> MasteryCommand.choose(p, c.getSource(), StringArgumentType.getString(c, "skill"))))))));
    }

    private static <B extends ArgumentBuilder<CommandSourceStack, B>> B targeted(B node, TestCommand.Run run) {
        return TestCommand.targeted(node, run);
    }
}
