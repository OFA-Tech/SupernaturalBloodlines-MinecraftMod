package net.ofatech.supernaturalbloodlines.parts.speciestensura;

import com.mojang.brigadier.CommandDispatcher;
import java.util.ArrayList;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.ofatech.supernaturalbloodlines.core.command.ModCommands;
import net.ofatech.supernaturalbloodlines.core.race.HumanLikeSet.Result;
import net.ofatech.supernaturalbloodlines.core.race.HumanLikeSet.Source;

/**
 * {@code /supernaturalbloodlines admin humanlike list|add|remove|reset} (R361): an OP changes which races are human-like in this world. The edits are saved with the world and answered
 * at once; {@code reset} clears them and leaves the config's lists alone.
 */
public final class HumanLikeCommand {
    private static final String KEY = "supernaturalbloodlines.humanlike.";

    private HumanLikeCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(ModCommands.root().then(ModCommands.admin().then(Commands.literal("humanlike")
                .then(Commands.literal("list").executes(c -> list(c.getSource())))
                .then(Commands.literal("add").then(Commands.argument("race", ResourceLocationArgument.id())
                        .executes(c -> add(c.getSource(), ResourceLocationArgument.getId(c, "race").toString()))))
                .then(Commands.literal("remove").then(Commands.argument("race", ResourceLocationArgument.id())
                        .executes(c -> remove(c.getSource(), ResourceLocationArgument.getId(c, "race").toString()))))
                .then(Commands.literal("reset").executes(c -> reset(c.getSource()))))));
    }

    static int list(CommandSourceStack s) {
        Result r = HumanLikeSource.effectiveForBloodline();
        Map<Source, TreeSet<String>> bySource = new TreeMap<>();
        r.why().forEach((id, source) -> bySource.computeIfAbsent(source, k -> new TreeSet<>()).add(id));
        s.sendSuccess(() -> Component.translatable(KEY + "list", r.ids().size()), false);
        bySource.forEach((source, ids) -> s.sendSuccess(() -> Component.translatable(KEY + "source." + source.name().toLowerCase(java.util.Locale.ROOT),
                String.join(", ", new ArrayList<>(ids))), false));
        return r.ids().size();
    }

    static int add(CommandSourceStack s, String raceId) {
        if (!HumanLikeSource.isRegistered(raceId)) {
            s.sendFailure(Component.translatable(KEY + "unknown", raceId));
            return 0;
        }
        HumanLikeSource.add(server(s), raceId);
        s.sendSuccess(() -> Component.translatable(KEY + "added", raceId), true);
        return 1;
    }

    static int remove(CommandSourceStack s, String raceId) {
        if (!HumanLikeSource.isRegistered(raceId)) {
            s.sendFailure(Component.translatable(KEY + "unknown", raceId));
            return 0;
        }
        HumanLikeSource.remove(server(s), raceId);
        s.sendSuccess(() -> Component.translatable(KEY + "removed", raceId), true);
        if ("tensura:human".equals(raceId)) {
            s.sendSuccess(() -> Component.translatable(KEY + "removed_human"), false);
        }
        return 1;
    }

    static int reset(CommandSourceStack s) {
        HumanLikeSource.reset(server(s));
        s.sendSuccess(() -> Component.translatable(KEY + "reset"), true);
        return 1;
    }

    private static MinecraftServer server(CommandSourceStack s) {
        return s.getServer();
    }
}
