package net.ofatech.supernaturalbloodlines.core.copied;

import java.util.List;
import java.util.Optional;

/** The kinds of active ability and the passive traits a table entry may name, and the numbers a kind starts from when an entry gives none. */
public final class Catalogue {
    public static final List<String> KINDS = List.of("fire_bolt", "spit", "web_shot", "venom_sting", "acid_touch", "coercion", "flap", "leap", "blink", "flame_aura");
    public static final List<String> TRAITS = List.of("fire_immune", "water_breathing", "no_fall", "swimmer", "step_up", "leaper", "swift", "sunburn", "water_sensitive");

    private Catalogue() {
    }

    /** Waits for the player to name a creature (or finds the one in sight). */
    public static boolean isAimed(String kind) {
        return kind.equals("web_shot") || kind.equals("venom_sting") || kind.equals("acid_touch");
    }

    /** Pressed once to start and once to stop; pays each second while on. */
    public static boolean isToggle(String kind) {
        return kind.equals("flame_aura");
    }

    /** The cost, cooldown (ticks) and power a kind has when an entry names only the kind. */
    public static Optional<AbilityDef> defaults(String kind) {
        return Optional.ofNullable(switch (kind) {
            case "fire_bolt" -> new AbilityDef(kind, 400, 60, 1.0);
            case "spit" -> new AbilityDef(kind, 200, 40, 1.0);
            case "web_shot" -> new AbilityDef(kind, 250, 100, 6.0);
            case "venom_sting" -> new AbilityDef(kind, 200, 60, 6.0);
            case "acid_touch" -> new AbilityDef(kind, 300, 80, 4.0);
            case "coercion" -> new AbilityDef(kind, 800, 200, 6.0);
            case "flap" -> new AbilityDef(kind, 150, 40, 0.7);
            case "leap" -> new AbilityDef(kind, 100, 60, 1.0);
            case "blink" -> new AbilityDef(kind, 600, 100, 16.0);
            case "flame_aura" -> new AbilityDef(kind, 100, 200, 2.0);
            default -> null;
        });
    }
}
