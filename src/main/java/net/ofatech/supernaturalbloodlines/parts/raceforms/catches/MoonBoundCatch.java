package net.ofatech.supernaturalbloodlines.parts.raceforms.catches;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.ofatech.supernaturalbloodlines.core.moon.MoonRule;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.core.raceform.FormRoute;
import net.ofatech.supernaturalbloodlines.parts.raceforms.FormService;
import net.ofatech.supernaturalbloodlines.shared.moon.EclipseFeed;

/**
 * The Moon-Bound catch: from dusk of every full moon (or a lunar eclipse night) until dawn the wolf takes a human form back, and a human form cannot be
 * taken. It reads the same window as the moon rites ({@link MoonRule}); there are no constants of its own. A forced return does not start the cooldown.
 */
public final class MoonBoundCatch {
    public static final String FORCED = "supernaturalbloodlines.raceform.moon_forced";

    private MoonBoundCatch() {
    }

    /** The night is a full moon night (or an eclipse night) in this level. */
    public static boolean locked(ServerLevel level) {
        return MoonRule.nightFor(true, level.dimensionType().hasFixedTime(), level.getMoonPhase(), level.getDayTime(), EclipseFeed.active(level.getServer()));
    }

    /** The player's family is the Moon-Bound one. */
    public static boolean applies(ServerPlayer p) {
        return FormService.familyOf(p).map(f -> f.family().route() instanceof FormRoute.Rite r && r.riteId().equals("moon_bound")).orElse(false);
    }

    /** The switch is locked for this player now. */
    public static boolean lockedFor(ServerPlayer p) {
        return applies(p) && locked(p.serverLevel());
    }

    /** Once a second and at login: a wolf in human form is taken back while the moon holds, and told. */
    public static void tick(ServerPlayer p) {
        if (FormService.state(p).current() == Form.HUMAN && lockedFor(p)) {
            FormService.forceTrue(p, "moon");
            p.sendSystemMessage(Component.translatable(FORCED));
        }
    }
}
