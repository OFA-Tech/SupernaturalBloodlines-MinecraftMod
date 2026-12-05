package net.ofatech.supernaturalbloodlines.core.spirit;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;

/**
 * When a spirit may be called and how long its cooldown runs (R371, R372). Every refusal is a key suffix that says the exact condition not met.
 * A condition a server has switched off ({@code required} lacks the spirit) is not asked. Pure.
 */
public final class CommunionRules {
    public static final long DAY_TICKS = 24000L;
    /** Noon and midnight are this many ticks wide on each side. */
    public static final int WINDOW = 500;
    public static final int NOON = 6000;
    public static final int MIDNIGHT = 18000;
    /** The moon phase of a new moon (vanilla: 0 is full, 4 is new). */
    public static final int NEW_MOON = 4;
    public static final int HIGH = 100;
    public static final int UNDERGROUND = 40;

    /** What the world is like where the caster stands; {@code waterNear} is a water source within 16 blocks. */
    public record Facts(long dayTime, boolean raining, boolean thundering, int y, boolean waterNear, boolean overworld, int moonPhase) {
    }

    private CommunionRules() {
    }

    public static Optional<String> refusal(Spirit spirit, Facts f, Set<Spirit> required) {
        if (!required.contains(spirit)) {
            return Optional.empty();
        }
        long t = Math.floorMod(f.dayTime(), DAY_TICKS);
        boolean clear = !f.raining() && !f.thundering();
        return switch (spirit) {
            case FIRE -> t >= 12000 ? Optional.of("fire.day") : !clear ? Optional.of("fire.sky") : Optional.empty();
            case WATER -> f.raining() || f.waterNear() ? Optional.empty() : Optional.of("water");
            case WIND -> f.y() > HIGH || f.thundering() ? Optional.empty() : Optional.of("wind");
            case EARTH -> f.y() < UNDERGROUND ? Optional.empty() : Optional.of("earth");
            case LIGHT -> !f.overworld() ? Optional.of("light.dimension") : Math.abs(t - NOON) > WINDOW ? Optional.of("light.noon")
                    : !clear ? Optional.of("light.sky") : Optional.empty();
            case DARK -> !f.overworld() ? Optional.of("dark.dimension") : Math.abs(t - MIDNIGHT) > WINDOW ? Optional.of("dark.midnight")
                    : f.moonPhase() != NEW_MOON ? Optional.of("dark.moon") : Optional.empty();
        };
    }

    /**
     * Who may call a spirit: a witch type (witch, heretic, tribrid, siphoner) while the species part knows what a player is; with that part off nobody has a
     * species, and the rite asks nothing of the caster (it needs only Enchanted and Tensura).
     */
    public static boolean casterAllowed(Species species, boolean speciesPartOn) {
        return !speciesPartOn || species == Species.WITCH || species == Species.HERETIC || species == Species.TRIBRID || species == Species.SIPHONER;
    }

    /** Ticks left of a spirit's cooldown at {@code now}; 0 when it is ready. */
    public static int cooldownLeft(Map<String, Long> ready, Spirit spirit, long now) {
        return (int) Math.max(0L, Math.min(Integer.MAX_VALUE, ready.getOrDefault(spirit.id(), 0L) - now));
    }

    /** The clocks with this spirit's started: {@code days} game days from {@code now}. The others are kept. */
    public static Map<String, Long> startCooldown(Map<String, Long> ready, Spirit spirit, long now, int days) {
        Map<String, Long> next = new HashMap<>(ready);
        next.put(spirit.id(), now + days * DAY_TICKS);
        return next;
    }
}
