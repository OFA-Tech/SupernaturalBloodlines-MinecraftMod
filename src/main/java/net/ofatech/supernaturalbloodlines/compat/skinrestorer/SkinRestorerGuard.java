package net.ofatech.supernaturalbloodlines.compat.skinrestorer;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.appearance.SkinShown;
import net.ofatech.supernaturalbloodlines.core.command.CommandGuard;
import net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved;
import net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceService;
import net.ofatech.supernaturalbloodlines.parts.raceforms.aside.WerewolfAside;
import net.ofatech.supernaturalbloodlines.shared.raceform.RaceFormSaved;

/**
 * SkinRestorer's {@code /skin} is refused for a player drawn as anything but their own skin ({@link SkinShown}: a race body or true form, a body picked in the gallery
 * such as the draconic Dragonewt, Werewolves' beast form): their skin is not what shows, and a
 * new one would only surprise them on the way back. Every executable node under {@code /skin} but {@code config} is wrapped after SkinRestorer has built it
 * ({@link CommandGuard}); a node with {@code targets} checks those players (and refuses, naming the ones in a race body), any other the player running it. No
 * SkinRestorer class is touched, so a SkinRestorer that builds {@code /skin} otherwise is wrapped the same way, and one without it is left alone with a warning.
 */
public final class SkinRestorerGuard {
    private static boolean warned;

    private SkinRestorerGuard() {
    }

    public static void register() {
        if (ModList.get().isLoaded("skinrestorer")) {
            NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, SkinRestorerGuard::onCommands);
        }
    }

    private static void onCommands(RegisterCommandsEvent e) {
        int wrapped = CommandGuard.wrap(e.getDispatcher(), "skin", Set.of("config"), SkinRestorerGuard::blocked, SkinRestorerGuard::refuse);
        if (wrapped <= 0) {
            SupernaturalBloodlines.LOGGER.warn("SkinRestorer compat: no /skin command to guard ({}); /skin is not refused in a race body", wrapped < 0 ? "not registered" : "no executable node");
        } else {
            SupernaturalBloodlines.LOGGER.info("SkinRestorer compat: /skin is refused in a race body ({} nodes)", wrapped);
        }
    }

    /** The names of the players this /skin would change who are drawn as their race now. */
    static List<String> blocked(CommandContext<CommandSourceStack> ctx) {
        List<String> out = new ArrayList<>();
        if (CommandGuard.hasArgument(ctx, "targets")) {
            try {
                for (GameProfile profile : GameProfileArgument.getGameProfiles(ctx, "targets")) {
                    ServerPlayer p = ctx.getSource().getServer().getPlayerList().getPlayer(profile.getId());
                    if (p != null && inRaceBody(p)) {
                        out.add(p.getGameProfile().getName());
                    }
                }
            } catch (CommandSyntaxException ignored) {
                // a target that does not resolve here is SkinRestorer's to report (an offline name, a typo): it runs and answers
            } catch (IllegalArgumentException e) {
                // targets is no longer a game profile argument (another SkinRestorer): refuse, as the guard cannot tell who would change
                if (!warned) {
                    warned = true;
                    SupernaturalBloodlines.LOGGER.warn("SkinRestorer compat: /skin targets could not be read ({}); /skin with targets is refused", e.toString());
                }
                ctx.getNodes().stream().filter(n -> n.getNode().getName().equals("targets")).findFirst().ifPresent(n -> out.add(n.getRange().get(ctx.getInput())));
            }
            return out;
        }
        ServerPlayer self = ctx.getSource().getPlayer();
        if (self != null && inRaceBody(self)) {
            out.add(self.getGameProfile().getName());
        }
        return out;
    }

    /** Drawn now as anything but their own skin: a true form or race body, a one-form body picked in the gallery (the draconic Dragonewt), Werewolves' beast form. */
    public static boolean inRaceBody(ServerPlayer p) {
        return SkinShown.replaced(AppearanceService.raceOf.apply(p).orElse(""), p.getData(RaceFormSaved.VIEW), p.getData(AppearanceSaved.LOOKS), WerewolfAside.transformed(p));
    }

    private static int refuse(CommandContext<CommandSourceStack> ctx, List<String> who) {
        boolean self = !CommandGuard.hasArgument(ctx, "targets");
        ctx.getSource().sendFailure(self ? Component.translatable("supernaturalbloodlines.skinrestorer.refused_self")
                : Component.translatable("supernaturalbloodlines.skinrestorer.refused_targets", String.join(", ", who)));
        return 0;
    }
}
