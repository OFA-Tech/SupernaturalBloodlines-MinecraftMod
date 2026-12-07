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
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.core.bloodline.NpcOriginal;
import net.ofatech.supernaturalbloodlines.core.command.ModCommands;

/**
 * {@code /supernaturalbloodlines edit <targets> ...}: the operator's test tree (permission level 2), so every feature can be tried without playing to it. Each
 * group is a class of its own and goes in only when its part and mods are there; the target (a selector, any number of players) comes right after {@code edit},
 * and every command says in chat what it did. Nothing here has rules of its own: the commands reuse the mod's events, outcomes and services.
 */
public final class TestCommand {
    static final String K = "supernaturalbloodlines.test.";

    /** One command's body: the context (for its arguments and its feedback) and the player it is about. */
    public interface Run {
        int run(CommandContext<CommandSourceStack> c, ServerPlayer target) throws CommandSyntaxException;
    }

    private TestCommand() {
    }

    /** Each group goes under {@code edit <targets>}; Brigadier merges them into the one {@code edit} branch. */
    public static void register(CommandDispatcher<CommandSourceStack> d) {
        boolean wolves = ModList.get().isLoaded("werewolves");
        add(d, TestGenes.node());
        add(d, TestSpecies.species(wolves));
        add(d, TestSpecies.turning());
        if (wolves) {
            add(d, TestSpecies.transition());
            add(d, TestPack.rank());
            add(d, TestPack.spark());
        }
        add(d, TestBlood.blood());
        add(d, TestRipper.node());
        add(d, TestSire.node());
        add(d, TestPack.group());
        add(d, TestMisc.rite());
        if (EnabledParts.isEnabled("supernatural")) {
            add(d, TestMisc.sp());
            add(d, TestMisc.skill());
        }
    }

    private static void add(CommandDispatcher<CommandSourceStack> d, LiteralArgumentBuilder<CommandSourceStack> group) {
        d.register(ModCommands.edit(group));
    }

    /** {@code node} runs once for each player the {@code edit <targets>} selector names. */
    public static <B extends ArgumentBuilder<CommandSourceStack, B>> B targeted(B node, Run run) {
        return node.executes(c -> each(c, run));
    }

    /** Runs {@code run} for every target and adds up the results (0 when every one of them was refused). */
    public static int each(CommandContext<CommandSourceStack> c, Run run) throws CommandSyntaxException {
        int total = 0;
        for (ServerPlayer p : ModCommands.targets(c)) {
            total += run.run(c, p);
        }
        return total;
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
