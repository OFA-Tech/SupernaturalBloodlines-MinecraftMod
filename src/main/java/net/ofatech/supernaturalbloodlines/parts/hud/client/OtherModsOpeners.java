package net.ofatech.supernaturalbloodlines.parts.hud.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.ofatech.supernaturalbloodlines.shared.hub.OtherMods;

/**
 * The menus a hidden key opened, as buttons on the Other mods page (R355). Each is the press of the key it replaces ({@link KeyPress}), so it does what the key
 * did in every version of the mod. The hub closes first and the key is pressed on the next tick, because the mods' own handlers want no screen open. An entry
 * works only while its mod is loaded and its key exists; one that does not leaves its key bound.
 */
public final class OtherModsOpeners {
    private static final List<String> PENDING = new ArrayList<>();
    private static boolean registered;

    private OtherModsOpeners() {
    }

    /** A debug toggle presses its key at once, with the hub still open: it changes only this client. */
    private static OtherMods.Opener direct(String keyId) {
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

    private static OtherMods.Opener of(String mod, String keyId) {
        return new OtherMods.Opener() {
            @Override
            public boolean works() {
                return ModList.get().isLoaded(mod) && KeyPress.usable() && KeyPress.find(keyId).isPresent();
            }

            @Override
            public void open() {
                Minecraft.getInstance().setScreen(null);
                synchronized (PENDING) {
                    PENDING.add(keyId);
                }
            }
        };
    }

    public static void install() {
        OtherMods.install(new OtherMods.Entry("tensura_status", "tensura", "tensura.keybinding.main_gui", "supernaturalbloodlines.hub.other_mods.tensura_status"),
                of("tensura", "tensura.keybinding.main_gui"));
        OtherMods.install(new OtherMods.Entry("vampirism_skills", "vampirism", "keys.vampirism.select_skills", "supernaturalbloodlines.hub.other_mods.vampirism_skills"),
                of("vampirism", "keys.vampirism.select_skills"));
        OtherMods.install(new OtherMods.Entry("vampirism_tree", "vampirism", "keys.vampirism.skill_screen", "supernaturalbloodlines.hub.other_mods.vampirism_tree"),
                of("vampirism", "keys.vampirism.skill_screen"));
        OtherMods.install(new OtherMods.Entry("ascension_codex", "ascension", "key.ascension.codex", "supernaturalbloodlines.hub.other_mods.ascension_codex"),
                of("ascension", "key.ascension.codex"));
        OtherMods.install(new OtherMods.Entry("horizons_journal", "tensurahorizons", "key.tensurahorizons.journal", "supernaturalbloodlines.hub.other_mods.horizons_journal"),
                of("tensurahorizons", "key.tensurahorizons.journal"));
        OtherMods.install(new OtherMods.Entry("tensura_reload", "tensura", "tensura.keybinding.reload_configs", "supernaturalbloodlines.hub.admin.debug.tensura_reload", true),
                direct("tensura.keybinding.reload_configs"));
        OtherMods.install(new OtherMods.Entry("magic_growth_hud", "tensura_magic_growth", "key.tensura_magic_growth.toggle_magicule_debug_hud",
                "supernaturalbloodlines.hub.admin.debug.magic_growth_hud", true), direct("key.tensura_magic_growth.toggle_magicule_debug_hud"));
        if (!registered) {
            registered = true;
            NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> {
                synchronized (PENDING) {
                    if (!PENDING.isEmpty() && Minecraft.getInstance().screen == null) {
                        PENDING.forEach(KeyPress::press);
                        PENDING.clear();
                    }
                }
            });
        }
    }
}
