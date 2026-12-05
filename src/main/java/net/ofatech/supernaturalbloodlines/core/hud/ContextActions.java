package net.ofatech.supernaturalbloodlines.core.hud;

import java.util.ArrayList;
import java.util.List;

/**
 * The actions of other mods' keys that live on the wheel's Context group (R355), and when each shows. Each one presses the key it replaces, so it does what
 * the key did. Pure. Not built: Vampirism's minion-task key and Infinity's soul release, which need to know whether the player has minions or is possessing;
 * those two keys stay bound.
 */
public final class ContextActions {
    public enum Id {
        ARROW_TYPE("keys.vampirism.select_ammo", "arrow_type"),
        NAMING("tensura.keybinding.name", "naming"),
        DODGE("tensura.keybinding.dodge", "dodge"),
        SAGE_VOICE("key.greatsage.voice", "sage_voice"),
        SAGE_PANIC("key.greatsage.panic", "sage_panic");

        private final String keyId;
        private final String path;

        Id(String keyId, String path) {
            this.keyId = keyId;
            this.path = path;
        }

        public String keyId() {
            return keyId;
        }

        /** The id path of the wheel entry, and the tail of its lang keys. */
        public String path() {
            return path;
        }
    }

    /** What the client knows now: the setting, the mods, and whether a Vampirism crossbow is in a hand. */
    public record Ctx(boolean enabled, boolean vampirism, boolean crossbowHeld, boolean tensura, boolean greatSage) {
    }

    private ContextActions() {
    }

    public static List<Id> entries(Ctx c) {
        List<Id> out = new ArrayList<>();
        if (!c.enabled()) {
            return out;
        }
        if (c.vampirism() && c.crossbowHeld()) {
            out.add(Id.ARROW_TYPE);
        }
        if (c.tensura()) {
            out.add(Id.NAMING);
            out.add(Id.DODGE);
        }
        if (c.greatSage()) {
            out.add(Id.SAGE_VOICE);
            out.add(Id.SAGE_PANIC);
        }
        return out;
    }
}
