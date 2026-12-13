package net.ofatech.supernaturalbloodlines.core.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.core.raceform.FormView;
import org.junit.jupiter.api.Test;

/**
 * The /skin guard on a dispatcher shaped as SkinRestorer 2.11.1 builds it ({@code clear [targets]}, {@code reset [targets]}, {@code refresh},
 * {@code set <provider> [variant] <value> [targets]}, {@code config reload}): every executable node is wrapped, the original runs when nobody is blocked.
 */
class CommandGuardTest {
    /** The source is the name of the player running the command. */
    private final List<String> ran = new ArrayList<>();
    private final List<String> refused = new ArrayList<>();
    private final Set<String> inTrueForm = new java.util.HashSet<>();

    private CommandDispatcher<String> skinRestorer() {
        CommandDispatcher<String> d = new CommandDispatcher<>();
        LiteralArgumentBuilder<String> base = LiteralArgumentBuilder.literal("skin");
        base.then(withTargets(LiteralArgumentBuilder.<String>literal("clear").executes(c -> run("clear", c.getSource())), "clear"));
        base.then(withTargets(LiteralArgumentBuilder.<String>literal("reset").executes(c -> run("reset", c.getSource())), "reset"));
        base.then(LiteralArgumentBuilder.<String>literal("refresh").executes(c -> run("refresh", c.getSource())));
        base.then(LiteralArgumentBuilder.<String>literal("set").then(LiteralArgumentBuilder.<String>literal("mojang")
                .then(withTargets(RequiredArgumentBuilder.<String, String>argument("username", StringArgumentType.string())
                        .executes(c -> run("set " + StringArgumentType.getString(c, "username"), c.getSource())), "set"))));
        base.then(LiteralArgumentBuilder.<String>literal("config").then(LiteralArgumentBuilder.<String>literal("reload").executes(c -> run("reload", c.getSource()))));
        d.register(base);
        return d;
    }

    private <T extends com.mojang.brigadier.builder.ArgumentBuilder<String, T>> T withTargets(T parent, String what) {
        return parent.then(RequiredArgumentBuilder.<String, String>argument("targets", StringArgumentType.string())
                .executes(c -> run(what + " for " + StringArgumentType.getString(c, "targets"), c.getSource())));
    }

    private int run(String what, String source) {
        ran.add(what + " by " + source);
        return 1;
    }

    /** Blocked: the source on a self node, the named targets (a comma list here) on a targets node. */
    private final Function<CommandContext<String>, List<String>> blocked = c -> {
        List<String> who = CommandGuard.hasArgument(c, "targets") ? List.of(StringArgumentType.getString(c, "targets").split(",")) : List.of(c.getSource());
        return who.stream().filter(inTrueForm::contains).toList();
    };

    private int guard(CommandDispatcher<String> d) {
        return CommandGuard.wrap(d, "skin", Set.of("config"), blocked, (c, who) -> {
            refused.add(String.join(",", who));
            return 0;
        });
    }

    @Test
    void everyNodeThatChangesASkinIsWrappedAndConfigIsLeftAlone() throws CommandSyntaxException {
        CommandDispatcher<String> d = skinRestorer();
        // clear, clear targets, reset, reset targets, refresh, set mojang <username>, its targets
        assertEquals(7, guard(d));
        d.execute("skin config reload", "alex");
        assertEquals(List.of("reload by alex"), ran);
        // the tree is the same shape: nothing added, nothing lost
        assertEquals(Set.of("clear", "reset", "refresh", "set", "config"), Set.copyOf(d.getRoot().getChild("skin").getChildren().stream().map(n -> n.getName()).toList()));
    }

    @Test
    void aPlayerInHumanFormChangesTheirSkinAndOneInTrueFormIsRefused() throws CommandSyntaxException {
        CommandDispatcher<String> d = skinRestorer();
        guard(d);
        inTrueForm.add("veldora");
        d.execute("skin set mojang \"Notch\"", "alex");
        d.execute("skin set mojang \"Notch\"", "veldora");
        d.execute("skin clear", "veldora");
        d.execute("skin refresh", "veldora");
        d.execute("skin reset", "veldora");
        assertEquals(List.of("set Notch by alex"), ran);
        assertEquals(List.of("veldora", "veldora", "veldora", "veldora"), refused);
    }

    @Test
    void anOperatorTargetingPlayersIsRefusedWhenAnyTargetIsInTrueFormAndToldWhich() throws CommandSyntaxException {
        CommandDispatcher<String> d = skinRestorer();
        guard(d);
        inTrueForm.add("veldora");
        inTrueForm.add("op");
        // the operator's own form does not matter when it names targets
        d.execute("skin set mojang \"Notch\" alex", "op");
        d.execute("skin clear \"alex,veldora\"", "op");
        d.execute("skin reset veldora", "alex");
        assertEquals(List.of("set for alex by op"), ran);
        assertEquals(List.of("veldora", "veldora"), refused);
    }

    @Test
    void aTreeWithoutTheCommandIsReportedAndLeftAsItIs() {
        CommandDispatcher<String> d = new CommandDispatcher<>();
        assertEquals(-1, guard(d));
        assertTrue(d.getRoot().getChildren().isEmpty());
    }

    @Test
    void onlyARaceBodyOrTheTrueFormBlocks() {
        assertFalse(CommandGuard.formBlocksSkin(FormView.NONE, false), "a plain player (no race family) was blocked");
        assertFalse(CommandGuard.formBlocksSkin(new FormView("dragon", Form.HUMAN, java.util.Optional.empty()), false), "the human form was blocked");
        assertTrue(CommandGuard.formBlocksSkin(new FormView("dragon", Form.TRUE, java.util.Optional.empty()), false));
        assertTrue(CommandGuard.formBlocksSkin(FormView.NONE, true), "Werewolves' beast form was not blocked");
    }
}
