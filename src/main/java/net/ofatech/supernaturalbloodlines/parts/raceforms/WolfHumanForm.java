package net.ofatech.supernaturalbloodlines.parts.raceforms;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.ofatech.supernaturalbloodlines.core.raceform.WolfHumanGate;
import net.ofatech.supernaturalbloodlines.parts.raceforms.routes.PossessionRoute;
import net.ofatech.supernaturalbloodlines.parts.raceforms.routes.SkillRoutes;

/**
 * Werewolves' human wolf form needs our Human Form for a race that is not human-like ({@link WolfHumanGate}). Vampirism's cancellable
 * {@code ActionActivatedEvent} (every faction action goes through it, Werewolves' form actions included) is cancelled for the human form action of such a player,
 * with a short message; the beast and survivalist forms are never asked. The action is found by its class name so Werewolves is not linked, and a Vampirism or
 * Werewolves that is not as expected simply leaves the form alone.
 */
public final class WolfHumanForm {
    private static final String HUMAN_ACTION = "HumanWerewolfFormAction";

    private WolfHumanForm() {
    }

    public static void register() {
        if (ModList.get().isLoaded("werewolves") && ModList.get().isLoaded("vampirism")) {
            Impl.register();
        }
    }

    /** Whether this player may take Werewolves' human form now (true when the part is off or the race has no family row). */
    public static boolean allowed(ServerPlayer p) {
        if (!RaceFormsConfig.enabled()) {
            return true;
        }
        return WolfHumanGate.allowed(PassAsHumanEvents.raceIsHumanLike(p), FormService.familyOf(p).map(r -> r.family()).orElse(null), FormService.state(p).humanUnlocked(),
                SkillRoutes.owned(p), PossessionRoute.inGolemBody(p));
    }

    /** Own class so Vampirism is only linked when it is installed. */
    private static final class Impl {
        static void register() {
            NeoForge.EVENT_BUS.addListener((de.teamlapen.vampirism.api.event.ActionEvent.ActionActivatedEvent e) -> {
                if (e.getFactionPlayer().getRepresentingPlayer() instanceof ServerPlayer p && e.getAction().getClass().getSimpleName().equals(HUMAN_ACTION) && !allowed(p)) {
                    e.setCanceled(true);
                    p.displayClientMessage(Component.translatable("supernaturalbloodlines.raceform.wolf_human_locked"), true);
                }
            });
        }
    }
}
