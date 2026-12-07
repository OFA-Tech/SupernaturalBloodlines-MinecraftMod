package net.ofatech.supernaturalbloodlines.restart;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.stream.Stream;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.fml.ModList;
import net.ofatech.supernaturalbloodlines.core.command.ModCommands;
import net.ofatech.supernaturalbloodlines.core.restart.Scope;
import net.ofatech.supernaturalbloodlines.core.restart.Sealed;
import net.ofatech.supernaturalbloodlines.core.restart.SealedAccess;
import net.ofatech.supernaturalbloodlines.core.restart.UnsealRules;

/**
 * {@code /supernaturalbloodlines edit <targets> restart [tensura|vampirism|supernatural|all] [everyone]}, {@code restart status} and {@code restart unseal [id|all]} (permission
 * level 2). A scope whose mod is not loaded is not offered. {@code everyone} also queues every player who has played here and is offline, for their next login.
 */
final class RestartCommand {
    private RestartCommand() {
    }

    static void register(CommandDispatcher<CommandSourceStack> d) {
        ModList mods = ModList.get();
        LiteralArgumentBuilder<CommandSourceStack> n = Commands.literal("restart").executes(c -> run(c, Scope.ALL, false));
        for (Scope s : Scope.values()) {
            boolean there = switch (s) {
                case TENSURA -> mods.isLoaded("tensura");
                case VAMPIRISM -> mods.isLoaded("vampirism");
                default -> true;
            };
            if (there) {
                n.then(Commands.literal(s.id()).executes(c -> run(c, s, false)).then(Commands.literal("everyone").executes(c -> run(c, s, true))));
            }
        }
        n.then(Commands.literal("status").executes(RestartCommand::status));
        n.then(Commands.literal("unseal").executes(c -> unseal(c, "all"))
                .then(Commands.argument("id", StringArgumentType.greedyString())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(sealedIds(c.getSource()), b))
                        .executes(c -> unseal(c, StringArgumentType.getString(c, "id")))));
        d.register(ModCommands.edit(n));
    }

    private static Stream<String> sealedIds(CommandSourceStack source) {
        return Stream.concat(Stream.of("all"), source.getServer().getPlayerList().getPlayers().stream().flatMap(p -> SealedAccess.get(p).powers().stream().map(Sealed::id)).distinct());
    }

    private static int run(CommandContext<CommandSourceStack> c, Scope scope, boolean everyone) throws CommandSyntaxException {
        int done = 0;
        for (ServerPlayer p : ModCommands.targets(c)) {
            Report r = Restart.run(p, scope);
            c.getSource().sendSuccess(() -> r.line(p, scope), true);
            done++;
        }
        if (everyone) {
            int queued = queueOffline(c.getSource().getServer(), scope);
            c.getSource().sendSuccess(() -> Component.translatable("supernaturalbloodlines.restart.queued", queued, scope.id()), true);
        }
        return done;
    }

    /** Every player with a data file who is not online. */
    static int queueOffline(MinecraftServer server, Scope scope) {
        Path dir = server.getWorldPath(LevelResource.PLAYER_DATA_DIR);
        int queued = 0;
        RestartQueue q = RestartQueue.get(server);
        try (Stream<Path> files = Files.list(dir)) {
            for (Path f : files.toList()) {
                String name = f.getFileName().toString();
                if (!name.endsWith(".dat")) {
                    continue;
                }
                try {
                    UUID id = UUID.fromString(name.substring(0, name.length() - 4));
                    if (server.getPlayerList().getPlayer(id) == null) {
                        q.add(id, scope);
                        queued++;
                    }
                } catch (IllegalArgumentException notAPlayerFile) {
                    // skipped
                }
            }
        } catch (IOException e) {
            Restart.log("the player data folder could not be read: " + e.getMessage());
        }
        return queued;
    }

    private static int status(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        int shown = 0;
        for (ServerPlayer p : ModCommands.targets(c)) {
            var st = SealedAccess.get(p);
            c.getSource().sendSuccess(() -> Component.translatable("supernaturalbloodlines.restart.status.head", p.getDisplayName(), st.powers().size()), false);
            for (Sealed s : st.powers()) {
                UnsealRules.Need need = UnsealRules.need(s);
                c.getSource().sendSuccess(() -> Component.translatable("supernaturalbloodlines.restart.status.line", s.id(), s.system(),
                        Component.translatable(need.key(), need.args().toArray())), false);
            }
            shown += st.powers().size();
        }
        return shown;
    }

    private static int unseal(CommandContext<CommandSourceStack> c, String idOrAll) throws CommandSyntaxException {
        int total = 0;
        for (ServerPlayer p : ModCommands.targets(c)) {
            int back = Restart.unseal(p, idOrAll);
            if (back == 0) {
                c.getSource().sendFailure(Component.translatable("supernaturalbloodlines.restart.unseal.none", p.getDisplayName(), idOrAll));
            } else {
                c.getSource().sendSuccess(() -> Component.translatable("supernaturalbloodlines.restart.unseal.done", p.getDisplayName(), back), true);
            }
            total += back;
        }
        return total;
    }
}
