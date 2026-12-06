package net.ofatech.supernaturalbloodlines.parts.species.testcmd;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.core.bloodline.NpcOriginal;

/**
 * {@code /sb test ...}: the operator's test tree (permission level 2), so every feature can be tried without playing to it. Each group is a class of its own
 * and goes in only when its part and mods are there; every command takes an optional trailing {@code [player]} (default: the one who runs it) and says in chat
 * what it did. Nothing here has rules of its own: the commands reuse the mod's events, outcomes and services.
 */
public final class TestCommand {
    static final String K = "supernaturalbloodlines.test.";

    /** One command's body: the context (for its arguments and its feedback) and the player it is about. */
    public interface Run {
        int run(CommandContext<CommandSourceStack> c, ServerPlayer target) throws CommandSyntaxException;
    }

    private TestCommand() {
    }

    /** The {@code test} node, with the operator requirement every registration of it must share. */
    public static LiteralArgumentBuilder<CommandSourceStack> root() {
        return Commands.literal("test").requires(s -> s.hasPermission(2));
    }

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        boolean wolves = ModList.get().isLoaded("werewolves");
        List<String> groups = new ArrayList<>();
        LiteralArgumentBuilder<CommandSourceStack> test = root();
        add(test, groups, TestGenes.node());
        add(test, groups, TestSpecies.species(wolves));
        add(test, groups, TestSpecies.turning());
        if (wolves) {
            add(test, groups, TestSpecies.transition());
            add(test, groups, TestPack.rank());
            add(test, groups, TestPack.spark());
        }
        add(test, groups, TestBlood.blood());
        add(test, groups, TestRipper.node());
        add(test, groups, TestSire.node());
        add(test, groups, TestPack.group());
        add(test, groups, TestMisc.rite());
        if (EnabledParts.isEnabled("supernatural")) {
            add(test, groups, TestMisc.sp());
            add(test, groups, TestMisc.skill());
        }
        String list = String.join(", ", groups);
        test.executes(c -> {
            c.getSource().sendSuccess(() -> Component.translatable(K + "help", list), false);
            return groups.size();
        });
        d.register(Commands.literal("sb").then(test));
    }

    private static void add(LiteralArgumentBuilder<CommandSourceStack> test, List<String> groups, LiteralArgumentBuilder<CommandSourceStack> group) {
        groups.add(group.getLiteral());
        test.then(group);
    }

    /** {@code node} runs for the one who types it, and again with a trailing {@code <player>}. */
    public static <B extends ArgumentBuilder<CommandSourceStack, B>> B targeted(B node, Run run) {
        return node.executes(c -> run.run(c, self(c)))
                .then(Commands.argument("player", EntityArgument.player()).executes(c -> run.run(c, EntityArgument.getPlayer(c, "player"))));
    }

    static ServerPlayer self(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        return c.getSource().getPlayerOrException();
    }

    static int ok(CommandContext<CommandSourceStack> c, String key, Object... args) {
        c.getSource().sendSuccess(() -> Component.translatable(K + key, args), true);
        return 1;
    }

    static int fail(CommandContext<CommandSourceStack> c, String key, Object... args) {
        c.getSource().sendFailure(Component.translatable(K + key, args));
        return 0;
    }

    /** A refusal that came back as a lang key (the rules' own, or ours). */
    static int refused(CommandContext<CommandSourceStack> c, ServerPlayer p, String what, String reasonKey) {
        c.getSource().sendFailure(Component.translatable(K + "refused", p.getDisplayName(), what, Component.translatable(reasonKey)));
        return 0;
    }

    /** NPC Originals and the players online: what a "who" argument may name. */
    static final SuggestionProvider<CommandSourceStack> WHO = (c, b) -> {
        List<String> names = new ArrayList<>();
        for (NpcOriginal n : NpcOriginal.values()) {
            names.add(n.id());
        }
        names.addAll(c.getSource().getOnlinePlayerNames());
        return SharedSuggestionProvider.suggest(names, b);
    };

    static com.mojang.brigadier.builder.RequiredArgumentBuilder<CommandSourceStack, String> who(String name) {
        return Commands.argument(name, StringArgumentType.word()).suggests(WHO);
    }

    /** The id of an NPC Original by name, else of an online player by name; null for neither. */
    static UUID resolve(CommandContext<CommandSourceStack> c, String word) {
        var npc = NpcOriginal.byId(word.toLowerCase(java.util.Locale.ROOT));
        if (npc.isPresent()) {
            return npc.get().uuid();
        }
        ServerPlayer online = c.getSource().getServer().getPlayerList().getPlayerByName(word);
        return online == null ? null : online.getUUID();
    }

    static String capitalised(String id) {
        return id.isEmpty() ? id : Character.toUpperCase(id.charAt(0)) + id.substring(1);
    }
}
