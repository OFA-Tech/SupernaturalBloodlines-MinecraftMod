package net.ofatech.supernaturalbloodlines.parts.species.group;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.CommandNode;
import java.util.List;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.command.ModCommands;
import net.ofatech.supernaturalbloodlines.core.group.ChallengeRoute;
import net.ofatech.supernaturalbloodlines.core.group.GroupType;
import net.ofatech.supernaturalbloodlines.core.group.GroupTypeSet;
import net.ofatech.supernaturalbloodlines.parts.species.pack.PackAccess;
import net.ofatech.supernaturalbloodlines.parts.species.pack.PackCommand;
import net.ofatech.supernaturalbloodlines.parts.species.pack.PackDuel;
import net.ofatech.supernaturalbloodlines.parts.species.pack.PackIndex;
import org.jetbrains.annotations.Nullable;

/**
 * {@code /supernaturalbloodlines group}, with {@code clan}, {@code coven} and {@code brotherhood} next to it as the same tree. The shared actions are {@link PackCommand}'s, behind {@link GroupGate}; a literal that is one type's only answers
 * {@code wrong_type} on another. Registered whether or not Werewolves is installed.
 */
public final class GroupCommand {
    private GroupCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(ModCommands.root().then(tree("group")));
        CommandNode<CommandSourceStack> group = d.getRoot().getChild(SupernaturalBloodlines.MODID).getChild("group");
        d.register(ModCommands.root()
                .then(Commands.literal("clan").redirect(group))
                .then(Commands.literal("coven").redirect(group))
                .then(Commands.literal("brotherhood").redirect(group)));
    }

    /** The tree as a plain builder, so a test can build it in a dispatcher of its own. */
    public static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> tree(String root) {
        return Commands.literal(root)
                .then(Commands.literal("invite")
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(c -> run(c, PackCommand.invite(self(c), EntityArgument.getPlayer(c, "player"))))))
                .then(Commands.literal("accept")
                        .executes(c -> run(c, PackCommand.acceptLatest(self(c))))
                        .then(Commands.argument("token", StringArgumentType.word())
                                .executes(c -> run(c, PackCommand.accept(self(c), StringArgumentType.getString(c, "token"))))))
                .then(Commands.literal("leave").executes(c -> run(c, PackCommand.leave(self(c)))))
                .then(Commands.literal("kick")
                        .then(Commands.argument("player", StringArgumentType.word())
                                .suggests((c, b) -> PackCommand.suggest(c, b, false))
                                .executes(c -> run(c, PackCommand.kickNamed(self(c), StringArgumentType.getString(c, "player"))))))
                .then(Commands.literal("ally")
                        .then(Commands.literal("invite")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(c -> run(c, PackCommand.allyInvite(self(c), EntityArgument.getPlayer(c, "player"))))))
                        .then(Commands.literal("accept")
                                .then(Commands.argument("token", StringArgumentType.word())
                                        .executes(c -> run(c, PackCommand.allyAccept(self(c), StringArgumentType.getString(c, "token"))))))
                        .then(Commands.literal("remove")
                                .then(Commands.argument("player", StringArgumentType.word())
                                        .suggests((c, b) -> PackCommand.suggest(c, b, true))
                                        .executes(c -> run(c, PackCommand.allyRemoveNamed(self(c), StringArgumentType.getString(c, "player")))))))
                .then(net.ofatech.supernaturalbloodlines.parts.species.group.coven.CovenCommand.link())
                .then(net.ofatech.supernaturalbloodlines.parts.species.group.coven.CovenCommand.elder())
                .then(net.ofatech.supernaturalbloodlines.parts.species.group.coven.CovenCommand.shun())
                .then(net.ofatech.supernaturalbloodlines.parts.species.group.coven.CovenCommand.vote())
                .then(net.ofatech.supernaturalbloodlines.parts.species.group.clan.ClanCommand.promote())
                .then(net.ofatech.supernaturalbloodlines.parts.species.group.clan.ClanCommand.demote())
                .then(net.ofatech.supernaturalbloodlines.parts.species.group.clan.ClanCommand.exile())
                .then(net.ofatech.supernaturalbloodlines.parts.species.group.clan.ClanCommand.charter())
                .then(Commands.literal("info").executes(c -> info(c.getSource(), self(c))))
                .then(Commands.literal("challenge")
                        .executes(c -> run(c, challenge(self(c), p -> GroupText.error(Groups.typeOf(p), "wrong_type"), net.ofatech.supernaturalbloodlines.parts.species.group.clan.Contests::challenge, false)))
                        .then(Commands.literal("accept").executes(c -> run(c, challenge(self(c), p -> PackDuel.accept(p), net.ofatech.supernaturalbloodlines.parts.species.group.clan.Contests::accept, true))))
                        .then(Commands.literal("decline").executes(c -> run(c, challenge(self(c), p -> PackDuel.decline(p), net.ofatech.supernaturalbloodlines.parts.species.group.clan.Contests::decline, true))))
                        .then(Commands.argument("leader", StringArgumentType.word())
                                .executes(c -> run(c, challengeWord(self(c), StringArgumentType.getString(c, "leader"))))));
    }

    /** The challenge with no name: a clan's is the Game of Kings (asked of ClanScope, not of the type alone), a pack's is the duel; the others have theirs in later plans. */
    @Nullable
    private static Component challenge(ServerPlayer p, java.util.function.Function<ServerPlayer, Component> duel, java.util.function.Function<ServerPlayer, Component> clan, boolean answering) {
        GroupTypeSet set = Groups.typeSetOf(p);
        if (answering && set.has(GroupType.CLAN) && set.has(GroupType.PACK)) {
            // a duel and a contest can both be open: accept and decline answer the older one
            java.util.Optional<ChallengeRoute.Route> older = ChallengeRoute.acceptOrder(duelOpenedAt(p), contestOpenedAt(p));
            if (older.isPresent()) {
                return older.get() == ChallengeRoute.Route.PACK_DUEL ? packDuel(p, duel) : clan.apply(p);
            }
        }
        if (ChallengeRoute.unnamed(set) == ChallengeRoute.Route.GAME_OF_KINGS) {
            return clan.apply(p);
        }
        return packDuel(p, duel);
    }

    private static java.util.Optional<Long> duelOpenedAt(ServerPlayer leader) {
        long game = leader.serverLevel().getGameTime();
        return PackDuel.board().asked(leader.getUUID(), game)
                .map(d -> PackIndex.now() - (game - (d.expires() - net.ofatech.supernaturalbloodlines.core.bloodline.DuelBoard.TIMEOUT_TICKS)) * 50L);
    }

    private static java.util.Optional<Long> contestOpenedAt(ServerPlayer leader) {
        var clan = net.ofatech.supernaturalbloodlines.parts.species.group.clan.ClanScope.of(leader.serverLevel(), leader.getUUID());
        if (clan == null) {
            return java.util.Optional.empty();
        }
        return GroupIndex.get(leader.serverLevel()).contestOf(clan.group()).filter(r -> r.phase() == GroupIndex.ContestRow.Phase.PENDING)
                .map(GroupIndex.ContestRow::openedAt);
    }

    /** The challenge with a name: a coven's is the call for a new Regent, a pack's is the duel. */
    @Nullable
    private static Component challengeWord(ServerPlayer p, String word) {
        GroupTypeSet set = Groups.typeSetOf(p);
        UUID leader = PackIndex.get(p.serverLevel()).leaderOf(p.getUUID());
        UUID named = PackIndex.get(p.serverLevel()).roster(leader).stream().filter(id -> name(p, id).equalsIgnoreCase(word)).findFirst().orElse(null);
        boolean isLeader = named != null && named.equals(leader);
        boolean isElder = named != null && !isLeader && GroupIndex.get(p.serverLevel()).rankOf(named, GroupType.COVEN) == net.ofatech.supernaturalbloodlines.core.group.GroupRank.ELDER;
        if (ChallengeRoute.named(set, isLeader, isElder) == ChallengeRoute.Route.REGENT_CALL) {
            return net.ofatech.supernaturalbloodlines.parts.species.group.coven.CovenGovernance.callElection(p, word);
        }
        return packDuel(p, q -> PackDuel.challenge(q, word));
    }

    @Nullable
    private static Component packDuel(ServerPlayer p, java.util.function.Function<ServerPlayer, Component> duel) {
        GroupType type = Groups.typeOf(p);
        if (!PackScope.isPack(p.serverLevel(), PackIndex.get(p.serverLevel()).leaderOf(p.getUUID())) || !ModList.get().isLoaded("werewolves")) {
            return GroupText.error(type, "wrong_type");
        }
        return duel.apply(p);
    }

    private static int info(CommandSourceStack source, ServerPlayer p) {
        PackIndex index = PackIndex.get(p.serverLevel());
        if (!index.inPack(p.getUUID())) {
            source.sendFailure(Component.translatable("supernaturalbloodlines.group.info.none"));
            return 0;
        }
        GroupType type = Groups.typeOf(p);
        if (PackScope.isPack(p.serverLevel(), index.leaderOf(p.getUUID())) && ModList.get().isLoaded("werewolves")) {
            return PackCommand.info(source, p);
        }
        UUID leader = index.leaderOf(p.getUUID());
        Component out = Component.translatable("supernaturalbloodlines.group.info.line", GroupText.noun(type), name(p, leader), members(p, index.betasOf(leader)));
        source.sendSuccess(() -> out, false);
        return 1;
    }

    private static String name(ServerPlayer viewer, UUID id) {
        String n = PackAccess.nameOf(viewer.server, id);
        return n != null ? n : id.toString().substring(0, 8);
    }

    private static Component members(ServerPlayer viewer, List<UUID> ids) {
        return ids.isEmpty() ? Component.translatable("supernaturalbloodlines.group.info.nobody")
                : Component.literal(String.join(", ", ids.stream().map(id -> name(viewer, id)).toList()));
    }

    private static ServerPlayer self(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        return c.getSource().getPlayerOrException();
    }

    private static int run(CommandContext<CommandSourceStack> c, @Nullable Component error) {
        if (error == null) {
            return 1;
        }
        c.getSource().sendFailure(error);
        return 0;
    }
}
