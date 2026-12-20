package net.ofatech.supernaturalbloodlines.shared.hud;

import java.util.function.Function;
import net.minecraft.server.level.ServerPlayer;
import net.ofatech.supernaturalbloodlines.core.hud.MoonClock;

/**
 * The server side of the HUD's moon warning: what tonight's full moon does to a player, and the game ticks until it forces the shift. The state comes from
 * the forced-shift gate ({@code ForcedShift}, Werewolves only), which sets the source when it registers; without it nobody has a moon warning.
 */
public final class MoonWarning {
    private static volatile Function<ServerPlayer, MoonClock.State> source = p -> MoonClock.State.NONE;

    private MoonWarning() {
    }

    public static void setSource(Function<ServerPlayer, MoonClock.State> s) {
        source = s;
    }

    public static MoonClock.State state(ServerPlayer p) {
        return source.apply(p);
    }

    /** Game ticks until the forced shift, at the day clock's speed now (Better Days or a season may change it later: the server resends each second). */
    public static long ticks(ServerPlayer p) {
        var level = p.serverLevel();
        long day = MoonClock.ticksUntilForcedShift(level.dimensionType().hasFixedTime(), level.getMoonPhase(), level.getDayTime());
        return MoonClock.realTicks(day, level.getDayTimePerTick());
    }
}
