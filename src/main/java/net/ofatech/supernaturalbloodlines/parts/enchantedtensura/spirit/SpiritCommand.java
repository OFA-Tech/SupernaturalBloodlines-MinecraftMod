package net.ofatech.supernaturalbloodlines.parts.enchantedtensura.spirit;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.ofatech.supernaturalbloodlines.core.command.ModCommands;
import net.ofatech.supernaturalbloodlines.core.spirit.Spirit;
import net.ofatech.supernaturalbloodlines.shared.spirit.SpiritSaved;

/** {@code /supernaturalbloodlines admin spirit reset <player> [<spirit>]} (operators): clears one spirit's cooldown, or all six (R372). */
public final class SpiritCommand {
    private SpiritCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(ModCommands.root().then(ModCommands.admin().then(Commands.literal("spirit")
                .then(Commands.literal("reset").then(Commands.argument("player", EntityArgument.player())
                        .executes(c -> reset(c.getSource(), EntityArgument.getPlayer(c, "player"), null))
                        .then(Commands.argument("spirit", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(java.util.Arrays.stream(Spirit.values()).map(Spirit::id), b))
                                .executes(c -> reset(c.getSource(), EntityArgument.getPlayer(c, "player"), StringArgumentType.getString(c, "spirit")))))))));
    }

    public static int reset(CommandSourceStack source, ServerPlayer target, String spirit) {
        Optional<Spirit> one = spirit == null ? Optional.empty() : Spirit.byId(spirit);
        if (spirit != null && one.isEmpty()) {
            source.sendFailure(Component.translatable(SpiritCommunion.KEY + "reset.unknown", spirit));
            return 0;
        }
        Map<String, Long> next = new HashMap<>(target.getData(SpiritSaved.READY));
        if (one.isPresent()) {
            next.remove(one.get().id());
        } else {
            next.clear();
        }
        target.setData(SpiritSaved.READY, next);
        source.sendSuccess(() -> Component.translatable(SpiritCommunion.KEY + "reset.done", target.getDisplayName(),
                one.map(SpiritCommunion::name).orElse(Component.translatable(SpiritCommunion.KEY + "reset.all"))), true);
        return 1;
    }
}
