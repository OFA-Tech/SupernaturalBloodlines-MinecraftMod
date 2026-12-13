package net.ofatech.supernaturalbloodlines.core.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.context.ParsedCommandNode;
import com.mojang.brigadier.tree.CommandNode;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Function;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.core.raceform.FormView;

/**
 * Puts a check in front of every executable node under another mod's command, through Brigadier's own API: a node built from the old one's builder
 * ({@link CommandNode#createBuilder}) with a new command, added to the same parent, is merged into the old node and only its command replaced, so the tree, its
 * requirements, suggestions and children stay as the other mod made them. Pure (Brigadier only).
 */
public final class CommandGuard {
    private CommandGuard() {
    }

    /**
     * Wraps every node with a command under {@code root} (except the subtrees named in {@code skip}): {@code blocked} names who may not have it run now; when it is
     * empty the original runs, else {@code refuse} answers instead. Returns how many nodes were wrapped, or -1 when the dispatcher has no {@code root}.
     */
    public static <S> int wrap(CommandDispatcher<S> dispatcher, String root, Set<String> skip, Function<CommandContext<S>, List<String>> blocked,
                               BiFunction<CommandContext<S>, List<String>, Integer> refuse) {
        CommandNode<S> node = dispatcher.getRoot().getChild(root);
        return node == null ? -1 : walk(node, skip, blocked, refuse);
    }

    private static <S> int walk(CommandNode<S> node, Set<String> skip, Function<CommandContext<S>, List<String>> blocked,
                                BiFunction<CommandContext<S>, List<String>, Integer> refuse) {
        int wrapped = 0;
        for (CommandNode<S> child : new ArrayList<>(node.getChildren())) {
            if (skip.contains(child.getName())) {
                continue;
            }
            Command<S> original = child.getCommand();
            if (original != null) {
                Command<S> guarded = ctx -> {
                    List<String> who = blocked.apply(ctx);
                    return who.isEmpty() ? original.run(ctx) : refuse.apply(ctx, who);
                };
                ArgumentBuilder<S, ?> copy = child.createBuilder();
                copy.executes(guarded);
                node.addChild(copy.build());
                wrapped++;
            }
            wrapped += walk(child, skip, blocked, refuse);
        }
        return wrapped;
    }

    /** Whether the command was typed with that argument. */
    public static <S> boolean hasArgument(CommandContext<S> ctx, String name) {
        for (ParsedCommandNode<S> parsed : ctx.getNodes()) {
            if (parsed.getNode().getName().equals(name)) {
                return true;
            }
        }
        return false;
    }

    /** A skin change is refused while the player is drawn as their race: a race body or true form (a family's TRUE form), or Werewolves' beast form. */
    public static boolean formBlocksSkin(FormView view, boolean wolfTransformed) {
        return wolfTransformed || !view.family().isEmpty() && view.form() == Form.TRUE;
    }
}
