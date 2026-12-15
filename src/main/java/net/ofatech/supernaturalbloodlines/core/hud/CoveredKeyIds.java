package net.ofatech.supernaturalbloodlines.core.hud;

import java.util.ArrayList;
import java.util.List;
import net.ofatech.supernaturalbloodlines.core.wheel.WheelChoice;

/** The keys that the HUD unbinds and hides, using IDs from each mod's language file. */
public final class CoveredKeyIds {
    public static final String WEREWOLVES_BITE = "keys.werewolves.bite";
    /** Werewolves' own leap key (Left Control by default, which is vanilla sprint); the leap is a jump while sprinting now ({@link SprintLeap}). */
    public static final String WEREWOLVES_LEAP = "keys.werewolves.leap";
    /** Our own Alpha Roar key: the Roar is an action in a HUD slot while the HUD works, so the key is hidden then (it stays for a game or server without the HUD). */
    public static final String ALPHA_ROAR_KEY = "key.supernaturalbloodlines.alpha_roar";

    /**
     * The keys that move onto the skill wheel (spec, 2026-11-22). They are covered only once a build has a wheel screen ({@code wheelReady}): the owner moved
     * Vampirism's vision key, Tensura's race-ability key and Infinity's soul control onto the wheel too. Left alone: Great Sage's voice and panic, Infinity's
     * soul release, and every key that is not a skill key.
     */
    public static final List<String> WHEEL_IDS = List.of(
            "keys.vampirism.action", "keys.vampirism.vision",
            "key.greatsage.menu", "key.greatsage.assess", "key.greatsage.scan", "key.greatsage.magic_sense", "key.greatsage.thought_acceleration",
            "key.infinity.wheel", "key.infinity.open_wheel", "key.infinity.soul_control",
            "tensura.keybinding.race_ability");

    /** Infinity's possession key; never covered by the HUD ({@link #forHud}): a possessed player releases with his own keys. */
    public static final String SOUL_CONTROL_KEY = "key.infinity.soul_control";
    public static final String INFINITY_WHEEL_KEY = "key.infinity.wheel";
    /** Infinity 1.3's default open key (H); its wheel key became an unbound tap-to-repeat key. Covered and restored with {@link #INFINITY_WHEEL_KEY}. */
    public static final String INFINITY_OPEN_KEY = "key.infinity.open_wheel";
    /** Infinity's Fear Dimension panel key (unbound by default): covered only while its entry is on our wheel ({@link KeyPlan#CONTEXT}). */
    public static final String FEAR_PANEL_KEY = "key.infinity.fear_panel";

    private CoveredKeyIds() {
    }

    public static List<String> all() {
        return all(true);
    }

    /** The list while no wheel screen exists. */
    public static List<String> all(boolean sprintLeap) {
        return all(sprintLeap, false);
    }

    /**
     * @param sprintLeap the client setting {@code sprint_leap}: Werewolves' leap key is covered only while the sprint leap replaces it. With it off the
     *                   key is left out of the list so the player can bind it again.
     */
    public static List<String> all(boolean sprintLeap, boolean wheelReady) {
        return all(sprintLeap, wheelReady, true, true);
    }

    /**
     * What the HUD covers: the skill keys, the wheel keys while our wheel screen exists, Infinity's wheel key while our key or our Infinity button reaches his wheel
     * ({@link WheelChoice#coversInfinityWheelKey}), and the keys with a working replacement ({@code replaced}, with the Fear Dimension panel's when its entry shows). Infinity's
     * possession keys are never covered: a possessed player releases with his own.
     */
    public static List<String> forHud(boolean sprintLeap, boolean wheelReady, WheelChoice choice, boolean infinityOwnsWheel, boolean infinityButtonWorks, java.util.Set<String> replaced) {
        return all(sprintLeap, wheelReady, WheelChoice.coversInfinityWheelKey(choice, infinityOwnsWheel, infinityButtonWorks), false, infinityOwnsWheel, replaced);
    }

    /**
     * @param hisWheelKey whether Infinity's own wheel key is covered (only when something of ours reaches his wheel and Pray)
     * @param soulControl whether Infinity's soul-control key is covered
     */
    public static List<String> all(boolean sprintLeap, boolean wheelReady, boolean hisWheelKey, boolean soulControl, java.util.Set<String> replaced) {
        return all(sprintLeap, wheelReady, hisWheelKey, soulControl, false, replaced);
    }

    /**
     * @param infinityOwnsWheel our wheel key opens Infinity's wheel: our wheel screen never opens, so the keys it replaced work again, and only his wheel key stays hidden
     *                          (ours opens his wheel); {@code wheelReady}, {@code hisWheelKey} and {@code soulControl} are then ignored
     */
    public static List<String> all(boolean sprintLeap, boolean wheelReady, boolean hisWheelKey, boolean soulControl, boolean infinityOwnsWheel, java.util.Set<String> replaced) {
        List<String> ids = new ArrayList<>(infinityOwnsWheel ? all(sprintLeap, false, false, false) : all(sprintLeap, wheelReady, hisWheelKey, soulControl));
        if (infinityOwnsWheel) {
            ids.add(INFINITY_WHEEL_KEY);
            ids.add(INFINITY_OPEN_KEY);
        }
        ids.addAll(KeyPlan.covered(replaced));
        return List.copyOf(ids);
    }

    public static List<String> all(boolean sprintLeap, boolean wheelReady, boolean hisWheelKey, boolean soulControl) {
        List<String> ids = new ArrayList<>();
        for (int i = 1; i <= 3; i++) {
            ids.add("tensura.keybinding.ability.slot_" + i);
        }
        for (int i = 1; i <= 3; i++) {
            ids.add("tensuraslots.keybinding.secondary_ability.slot_" + i);
        }
        ids.add("keys.vampirism.suck");
        for (int i = 1; i <= 9; i++) {
            ids.add("keys.vampirism.action" + i);
        }
        ids.add(WEREWOLVES_BITE);
        ids.add(ALPHA_ROAR_KEY);
        if (sprintLeap) {
            ids.add(WEREWOLVES_LEAP);
        }
        if (wheelReady) {
            ids.addAll(WHEEL_IDS);
            if (!hisWheelKey) {
                ids.remove(INFINITY_WHEEL_KEY);
                ids.remove(INFINITY_OPEN_KEY);
            }
            if (!soulControl) {
                ids.remove(SOUL_CONTROL_KEY);
            }
        }
        return List.copyOf(ids);
    }
}
