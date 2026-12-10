package net.ofatech.supernaturalbloodlines.parts.hud.client;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.neoforged.fml.ModList;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.parts.hud.client.tensura.TensuraScreens;
import net.ofatech.supernaturalbloodlines.parts.hud.client.vampirism.VampirismScreens;
import net.ofatech.supernaturalbloodlines.shared.hub.OtherMods;

/**
 * The menus of other mods, as badges on the Other mods page (R355). Each opens the mod's screen itself, or sends the mod's own open packet when the screen
 * needs the server; no menu is opened by pressing a key (a mod that reads its key from a raw key event, or checks Controls, never sees such a press). An
 * entry works only while its mod is loaded and what it needs is there; the key it replaces is hidden only while it works. The two debug toggles are not
 * menus: each is one press of the mod's key, made at once ({@link KeyPress}).
 */
public final class OtherModsOpeners {
    private static final String LABEL = "supernaturalbloodlines.hub.other_mods.";

    private OtherModsOpeners() {
    }

    private record Direct(BooleanSupplier isThere, Supplier<String> why, String id, Runnable action) implements OtherMods.Opener {
        @Override
        public String blocked() {
            return why.get();
        }

        @Override
        public boolean works() {
            return isThere.getAsBoolean();
        }

        @Override
        public void open() {
            try {
                action.run();
            } catch (RuntimeException | LinkageError e) {
                // the other mod changed under us: say so in the log and leave the hub open
                SupernaturalBloodlines.LOGGER.warn("Other mods entry {} failed", id, e);
            }
        }
    }

    private static OtherMods.Opener menu(String id, BooleanSupplier works, Supplier<String> blocked, Runnable open) {
        return new Direct(works, blocked, id, open);
    }

    /** A debug toggle presses its key at once, with the hub still open: it changes only this client. */
    private static OtherMods.Opener toggle(String keyId) {
        return new OtherMods.Opener() {
            @Override
            public boolean works() {
                return KeyPress.usable() && KeyPress.find(keyId).isPresent();
            }

            @Override
            public void open() {
                KeyPress.press(keyId);
            }
        };
    }

    private static OtherMods.Entry otherModsEntry(String id, String mod, String keyId) {
        return new OtherMods.Entry(id, mod, keyId, LABEL + id);
    }

    public static void install() {
        if (ModList.get().isLoaded("tensura")) {
            OtherMods.install(otherModsEntry("tensura_status", "tensura", "tensura.keybinding.main_gui"),
                    menu("tensura_status", () -> true, () -> null, TensuraScreens::openStatus));
        }
        if (ModList.get().isLoaded("vampirism")) {
            OtherMods.install(otherModsEntry("vampirism_skills", "vampirism", "keys.vampirism.select_skills"),
                    menu("vampirism_skills", VampirismScreens::menuReachable, () -> null, VampirismScreens::openMenu));
            // no skill tree badge: the hub's Skills page is the skill map (owner 2026-12-09), and Vampirism's own key opens the same map
        }
        if (ModList.get().isLoaded("ascension")) {
            OtherMods.install(otherModsEntry("ascension_codex", "ascension", "key.ascension.codex"),
                    menu("ascension_codex", AddonScreens::codexReachable, () -> AddonScreens.codexAwake() ? null : LABEL + "codex_asleep", AddonScreens::openCodex));
        }
        if (ModList.get().isLoaded("tensurahorizons")) {
            OtherMods.install(otherModsEntry("horizons_journal", "tensurahorizons", "key.tensurahorizons.journal"),
                    menu("horizons_journal", AddonScreens::journalReachable, () -> null, AddonScreens::openJournal));
        }
        if (ModList.get().isLoaded("voicechat")) {
            OtherMods.install(otherModsEntry("voicechat_menu", "voicechat", "key.voice_chat"),
                    menu("voicechat_menu", VoiceChatScreens::reachable, () -> null, VoiceChatScreens::openMenu));
            OtherMods.install(otherModsEntry("voicechat_groups", "voicechat", "key.voice_chat_group"),
                    menu("voicechat_groups", VoiceChatScreens::reachable, VoiceChatScreens::groupBlocked, VoiceChatScreens::openGroups));
            OtherMods.install(otherModsEntry("voicechat_settings", "voicechat", "key.voice_chat_settings"),
                    menu("voicechat_settings", VoiceChatScreens::reachable, () -> null, VoiceChatScreens::openSettings));
        }
        if (ModList.get().isLoaded("tensura")) {
            OtherMods.install(new OtherMods.Entry("tensura_reload", "tensura", "tensura.keybinding.reload_configs", "supernaturalbloodlines.hub.admin.debug.tensura_reload", true),
                    toggle("tensura.keybinding.reload_configs"));
        }
        if (ModList.get().isLoaded("tensura_magic_growth")) {
            OtherMods.install(new OtherMods.Entry("magic_growth_hud", "tensura_magic_growth", "key.tensura_magic_growth.toggle_magicule_debug_hud",
                    "supernaturalbloodlines.hub.admin.debug.magic_growth_hud", true), toggle("key.tensura_magic_growth.toggle_magicule_debug_hud"));
        }
    }
}
