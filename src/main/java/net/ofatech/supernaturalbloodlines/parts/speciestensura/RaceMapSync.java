package net.ofatech.supernaturalbloodlines.parts.speciestensura;

import com.mojang.brigadier.CommandDispatcher;
import io.github.manasmods.manascore.race.api.RaceAPI;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.ofatech.supernaturalbloodlines.core.attachment.ModAttachments;
import net.ofatech.supernaturalbloodlines.core.race.MapRules;
import net.ofatech.supernaturalbloodlines.core.race.RaceKindTable;
import org.jetbrains.annotations.Nullable;

/**
 * The race mapping for a player who did not pick (R352): once at login for a player whose race maps and who lacks the kind (a player cured or turned human
 * before the update is mapped once, at their first login), and on demand for an OP ({@code /racemap sync}). Either way a mapping never lowers anything, and
 * the race is remembered so a cure afterwards is never undone at a later login.
 */
public final class RaceMapSync {
    private RaceMapSync() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p && !p.level().isClientSide) {
                String race = raceOf(p);
                if (race != null && RaceKindTable.kindOf(race).isPresent()) {
                    // a tick later: Vampirism has attached the player's faction by then
                    RaceSettled.after(p, race, sp -> loginPass(sp, race));
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.RegisterCommandsEvent e) -> registerCommand(e.getDispatcher()));
    }

    @Nullable
    private static String raceOf(ServerPlayer p) {
        return RaceAPI.getRaceFrom(p).getRace().map(r -> r.getRaceId().toString()).orElse(null);
    }

    /** The one-time pass: maps the race if it is due and the switch is on, with a line naming the switch; the race is remembered whatever the result. */
    public static void loginPass(ServerPlayer p, String race) {
        if (!RaceMapperConfig.login() || !MapRules.loginDue(race, lastMapped(p))) {
            return;
        }
        p.setData(ModAttachments.RACE_MAP_LAST.get(), race);
        if (RaceMapper.map(p, race)) {
            p.sendSystemMessage(Component.translatable("supernaturalbloodlines.race_map.login_note"));
        }
    }

    @Nullable
    private static String lastMapped(ServerPlayer p) {
        String last = p.getData(ModAttachments.RACE_MAP_LAST.get());
        return last.isEmpty() ? null : last;
    }

    /** The OP's sync: maps the player's race now, ignoring what was remembered. True when the rules asked for a change. */
    public static boolean sync(ServerPlayer p) {
        String race = raceOf(p);
        if (race == null) {
            return false;
        }
        p.setData(ModAttachments.RACE_MAP_LAST.get(), race);
        return RaceMapper.map(p, race);
    }

    private static void registerCommand(CommandDispatcher<CommandSourceStack> d) {
        d.register(net.ofatech.supernaturalbloodlines.core.command.ModCommands.root().then(net.ofatech.supernaturalbloodlines.core.command.ModCommands.admin().then(Commands.literal("racemap")
                .then(Commands.literal("sync")
                        .executes(c -> run(c.getSource(), c.getSource().getPlayerOrException()))
                        .then(Commands.argument("player", EntityArgument.player()).executes(c -> run(c.getSource(), EntityArgument.getPlayer(c, "player"))))))));
    }

    private static int run(CommandSourceStack s, ServerPlayer target) {
        boolean asked = sync(target);
        s.sendSuccess(() -> Component.translatable(asked ? "supernaturalbloodlines.race_map.synced" : "supernaturalbloodlines.race_map.sync_nothing",
                target.getDisplayName()), true);
        return asked ? 1 : 0;
    }
}
