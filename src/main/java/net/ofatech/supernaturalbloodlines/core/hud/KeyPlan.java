package net.ofatech.supernaturalbloodlines.core.hud;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * The other mods' keys we hide on top of the skill keys (R354, R355), by what replaces them. A key with a replacement is covered only while that replacement
 * can work (a key must never be left with nothing); the others are covered always. Ids as in each mod's lang file. Pure.
 */
public final class KeyPlan {
    /** Replaced by a button on the Other mods page. */
    public static final List<String> MENU = List.of("tensura.keybinding.main_gui", "keys.vampirism.select_skills", "keys.vampirism.skill_screen",
            "key.ascension.codex", "key.tensurahorizons.journal");
    /** Replaced by an entry on the wheel, in its Context group. */
    public static final List<String> CONTEXT = List.of("keys.vampirism.select_ammo", "keys.vampirism.minion_task", "tensura.keybinding.name",
            "tensura.keybinding.dodge", "key.greatsage.voice", "key.greatsage.panic", "key.infinity.soul_release", CoveredKeyIds.FEAR_PANEL_KEY);
    /**
     * Tensura's mode keys, never covered: they are the player's mode modifier (Left Alt out of the box). Our slot keys read them by name ({@code ModeKey}), and
     * Tensura's own handler reads them for Alt + scroll through the skill presets, which stops working if the key is unbound.
     */
    public static final List<String> MODE = List.of("tensura.keybinding.next_mode", "tensura.keybinding.previous_mode");
    /** Debug keys: an OP toggle on the Admin page. */
    public static final List<String> DEBUG = List.of("tensura.keybinding.reload_configs", "key.tensura_magic_growth.toggle_magicule_debug_hud");
    /** Hidden with no replacement (the owner's choice). */
    public static final List<String> NO_REPLACEMENT = List.of("key.tensura_trainer.open", "key.tensura_trainer.toggle", "key.stextras.config_command_one",
            "key.stextras.config_command_two", "key.stextras.config_command_three");
    /** Never covered: not ours to move (Accessories' and Curios' own keys are not named either). */
    public static final List<String> LEFT_ALONE = List.of("keys.vampirism.auto", "keys.vampirism.blood_potion_crafting");

    public enum Mode { NONE, NEXT, PREVIOUS }

    private KeyPlan() {
    }

    /**
     * The ids to cover on top of the skill keys. {@code replaced} is the ids of {@link #MENU}, {@link #CONTEXT} and {@link #DEBUG} whose replacement works
     * right now; an id of any other list, or of none, adds nothing.
     */
    public static List<String> covered(Set<String> replaced) {
        List<String> ids = new ArrayList<>(NO_REPLACEMENT);
        for (List<String> list : List.of(MENU, CONTEXT, DEBUG)) {
            list.stream().filter(replaced::contains).forEach(ids::add);
        }
        return List.copyOf(ids);
    }

    /** What an ability slot key does with its modifiers: Alt changes the mode, Alt and Shift change it back, anything else is a plain press. */
    public static Mode modeChange(boolean alt, boolean shift) {
        return alt ? (shift ? Mode.PREVIOUS : Mode.NEXT) : Mode.NONE;
    }

    /**
     * The same with the player's own mode keys: the previous-mode key, when bound, goes back by itself; the next-mode key goes forward and, with Shift, back.
     *
     * @param next     the next-mode key is held ({@link ModeKeyRule#next})
     * @param previous the previous-mode key is held ({@link ModeKeyRule#previous})
     */
    public static Mode modeChange(boolean next, boolean previous, boolean shift) {
        if (previous) {
            return Mode.PREVIOUS;
        }
        return modeChange(next, shift);
    }
}
