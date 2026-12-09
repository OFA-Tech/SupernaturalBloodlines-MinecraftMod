package net.ofatech.supernaturalbloodlines.parts.hud.client;

import net.neoforged.neoforge.common.ModConfigSpec;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.ConfigAccess;
import net.ofatech.supernaturalbloodlines.core.hud.HudVisibility;
import net.ofatech.supernaturalbloodlines.core.wheel.WheelChoice;

/** The HUD's client settings. Each player picks their own. */
public final class HudClientConfig {
    public enum Mode { AUTO, TENSURA, SUPERNATURAL }

    public static final String FILE = SupernaturalBloodlines.MODID + "-hud-client.toml";
    public static final ModConfigSpec SPEC;
    private static final ModConfigSpec.BooleanValue HUD_ENABLED;
    private static final ModConfigSpec.EnumValue<HudVisibility> VISIBILITY;
    private static final ModConfigSpec.BooleanValue SPRINT_LEAP;
    private static final ModConfigSpec.BooleanValue HIDE_COVERED_KEYS;
    private static final ModConfigSpec.BooleanValue CONTEXTUAL_WHEEL_ACTIONS;
    private static final ModConfigSpec.BooleanValue HIDE_VAMPIRISM_BUTTON;
    private static final ModConfigSpec.BooleanValue HIDE_TENSURA_SKILL_HUD;
    private static final ModConfigSpec.BooleanValue BLOOD_IN_FOOD_SPOT;
    private static final ModConfigSpec.EnumValue<Mode> MODE;
    private static final ModConfigSpec.EnumValue<net.ofatech.supernaturalbloodlines.core.hud.TrackerAnchor> TRACKER_ANCHOR;
    private static final ModConfigSpec.EnumValue<net.ofatech.supernaturalbloodlines.core.hud.TrackerAnchor> TOAST_ANCHOR;
    private static final ModConfigSpec.IntValue WHEEL_TAP_MS;
    private static final ModConfigSpec.BooleanValue WHEEL_REMEMBER_LAST;
    private static final ModConfigSpec.BooleanValue INFINITY_COMPAT;
    private static final ModConfigSpec.EnumValue<WheelChoice> WHEEL;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        HUD_ENABLED = b.comment("Draw the ability HUD.").define("hud_enabled", true);
        VISIBILITY = b.comment("When the ability HUD shows. AUTO: while you use it, and it fades out after ten idle seconds (no slot key, no cooldown running, no active toggle, no mode switch, Alt not held).",
                "ALWAYS: never fades. HIDDEN: never drawn.").defineEnum("hud_visibility", HudVisibility.AUTO);
        SPRINT_LEAP = b.comment("A werewolf in a transformed form leaps when jumping while sprinting (Werewolves' own leap, with its cooldown and checks). Its Left Control key is covered by the HUD.")
                .define("sprint_leap", true);
        HIDE_COVERED_KEYS = b.comment("Unbind and hide the keys that the HUD covers. Turn this off to rebind those keys manually in Controls.")
                .define("hide_covered_keys", true);
        CONTEXTUAL_WHEEL_ACTIONS = b.comment("The actions of other mods' hidden keys (arrow type, naming, dodge, Great Sage's voice and panic) on the wheel, in its Context group.",
                "Off: none of them, and their keys are not hidden.").define("contextual_wheel_actions", true);
        HIDE_VAMPIRISM_BUTTON = b.comment("Hide Vampirism's skill button on the inventory screen while the hub can open its menu (in memory only, never saved).",
                "Off: the button stays.").define("hide_vampirism_inventory_button", true);
        HIDE_TENSURA_SKILL_HUD = b.comment("Hide Tensura's own skill HUD while ours is on.").define("hide_tensura_skill_hud", true);
        BLOOD_IN_FOOD_SPOT = b.comment("Draw a Vampirism vampire's blood in Tensura's food spot (only with Tensura and Vampirism).")
                .define("blood_in_food_spot", true);
        MODE = b.comment("Which source the six slots show. AUTO: Tensura when it is installed, else Supernatural.")
                .defineEnum("mode", Mode.AUTO);
        TRACKER_ANCHOR = b.comment("Where the tracked task shows: TOP_CENTER (under the boss bars), TOP_RIGHT (under the full moon warning), TOP_LEFT (under the corner",
                "where Tensura and Vampirism draw your status) or ABOVE_MODE_PILL.").defineEnum("tracker_anchor", net.ofatech.supernaturalbloodlines.core.hud.TrackerAnchor.TOP_CENTER);
        TOAST_ANCHOR = b.comment("Where the request toast shows: TOP_LEFT (the default: the top left, under the status Tensura and Vampirism draw there), TOP_CENTER, TOP_RIGHT or ABOVE_MODE_PILL.",
                "It moves under the tracked task's pill when the two would overlap.").defineEnum("toast_anchor", net.ofatech.supernaturalbloodlines.core.hud.TrackerAnchor.TOP_LEFT);
        WHEEL_TAP_MS = b.comment("The skill wheel key: pressed for less than this many milliseconds it is a tap (repeat the last power); held longer it opens the wheel.")
                .defineInRange("wheel_tap_ms", 200, 100, 500);
        WHEEL_REMEMBER_LAST = b.comment("Remember the power a tap of the wheel key repeats between sessions (a small file in the config folder). Off: it is forgotten when the game closes.")
                .define("wheel_remember_last", true);
        WHEEL = b.comment("Which wheel the skill wheel key opens (only with Infinity Stones installed). OURS_WITH_STONES: ours, with an Infinity Stones button (only while you carry a stone, a Mini Gem or the gauntlet) that opens Infinity's own wheel; Infinity's own keys keep working.",
                "OURS_ONLY: ours, with no Infinity Stones button; the stones stay plain Tensura skills.",
                "INFINITY: the key opens Infinity's own wheel; your powers are reached through the six action slots, and the keys our wheel replaced (Great Sage, Vampirism's vision, the Context actions) come back.")
                .defineEnum("wheel", WheelChoice.OURS_WITH_STONES);
        INFINITY_COMPAT = b.comment("Old switch, read once and moved to 'wheel' (false becomes OURS_ONLY); it is reset to true after. Do not edit.")
                .define("infinity_compat_enabled", true);
        SPEC = b.build();
    }

    public static WheelChoice wheelChoice() {
        return ConfigAccess.get(WHEEL);
    }

    /** Whether our wheel works with Infinity Stones (its category, and the plain Tensura stone skills hidden behind it): only for the default choice. */
    public static boolean infinityCompat() {
        return wheelChoice().stonesOnOurWheel();
    }

    /** Moves an old {@code infinity_compat_enabled = false} to {@code wheel = OURS_ONLY}, once: the old key is reset to true after. Called when the file is loaded. */
    public static void migrateLegacy() {
        try {
            boolean legacyOn = INFINITY_COMPAT.get();
            if (legacyOn) {
                return;
            }
            WHEEL.set(WheelChoice.migrated(false, WHEEL.get()));
            INFINITY_COMPAT.set(true);
            WHEEL.save();
        } catch (RuntimeException notLoaded) {
            // the config is not loaded yet (a test run): nothing to move
        }
    }

    public static int wheelTapMs() {
        return ConfigAccess.get(WHEEL_TAP_MS);
    }

    public static boolean wheelRememberLast() {
        return ConfigAccess.get(WHEEL_REMEMBER_LAST);
    }

    private HudClientConfig() {}

    public static boolean hudEnabled() {
        return ConfigAccess.get(HUD_ENABLED);
    }

    public static HudVisibility visibility() {
        return ConfigAccess.get(VISIBILITY);
    }

    public static boolean sprintLeap() {
        return ConfigAccess.get(SPRINT_LEAP);
    }

    public static boolean hideCoveredKeys() {
        return ConfigAccess.get(HIDE_COVERED_KEYS);
    }

    public static boolean contextualWheelActions() {
        return ConfigAccess.get(CONTEXTUAL_WHEEL_ACTIONS);
    }

    public static boolean hideVampirismButton() {
        return ConfigAccess.get(HIDE_VAMPIRISM_BUTTON);
    }

    public static boolean hideTensuraSkillHud() {
        return ConfigAccess.get(HIDE_TENSURA_SKILL_HUD);
    }

    public static boolean bloodInFoodSpot() {
        return ConfigAccess.get(BLOOD_IN_FOOD_SPOT);
    }

    public static net.ofatech.supernaturalbloodlines.core.hud.TrackerAnchor trackerAnchor() {
        return ConfigAccess.get(TRACKER_ANCHOR);
    }

    public static net.ofatech.supernaturalbloodlines.core.hud.TrackerAnchor toastAnchor() {
        return ConfigAccess.get(TOAST_ANCHOR);
    }

    public static Mode mode() {
        return ConfigAccess.get(MODE);
    }

    /** Remembers the mode the player chose with the mode key, for the next session. */
    public static void rememberMode(Mode mode) {
        try {
            MODE.set(mode);
            MODE.save();
        } catch (RuntimeException notLoaded) {
            // the config is not loaded yet (a test run): the choice only lasts this session
        }
    }

    }
