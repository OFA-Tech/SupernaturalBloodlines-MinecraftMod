package net.ofatech.supernaturalbloodlines.parts.hud.client;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.gui.ModListScreen;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.hud.CoveredKeyIds;
import net.ofatech.supernaturalbloodlines.parts.hud.client.tensura.TensuraScreens;
import net.ofatech.supernaturalbloodlines.parts.hud.client.wheel.infinity.FearPanel;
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

    private static OtherMods.Opener menu(String id, PackScreens.Made made, Supplier<String> blocked) {
        return new Direct(made.works(), blocked, id, made.show());
    }

    private static final Supplier<String> NEVER = () -> null;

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
        installAudited();
        if (ModList.get().isLoaded("tensura")) {
            OtherMods.install(new OtherMods.Entry("tensura_reload", "tensura", "tensura.keybinding.reload_configs", "supernaturalbloodlines.hub.admin.debug.tensura_reload", true),
                    toggle("tensura.keybinding.reload_configs"));
        }
        if (ModList.get().isLoaded("tensura_magic_growth")) {
            OtherMods.install(new OtherMods.Entry("magic_growth_hud", "tensura_magic_growth", "key.tensura_magic_growth.toggle_magicule_debug_hud",
                    "supernaturalbloodlines.hub.admin.debug.magic_growth_hud", true), toggle("key.tensura_magic_growth.toggle_magicule_debug_hud"));
        }
    }

    /** The menus and settings screens the 2026-12-14 audit brought in (docs/compat/other-mods-audit.md), each opened as its own key opens it. */
    private static void installAudited() {
        ModList mods = ModList.get();
        if (mods.isLoaded("infinity")) {
            OtherMods.install(otherModsEntry("infinity_codex", "infinity", "key.infinity.codex"), menu("infinity_codex", PackScreens.noArgs(PackScreens.INFINITY_CODEX), NEVER));
            OtherMods.install(otherModsEntry("infinity_panel", "infinity", "key.infinity.control_panel"),
                    menu("infinity_panel", PackScreens.noArgs(PackScreens.INFINITY_PANEL), NEVER));
            // greyed until his Mind stone rule allows the panel; his unbound key does nothing before then either
            OtherMods.install(otherModsEntry("infinity_fear", "infinity", CoveredKeyIds.FEAR_PANEL_KEY), menu("infinity_fear", FearPanel::present,
                    () -> FearPanel.usable() ? null : LABEL + "infinity_fear.locked", FearPanel::open));
        }
        if (mods.isLoaded("jade")) {
            OtherMods.install(otherModsEntry("jade_config", "jade", "key.jade.config"), menu("jade_config", PackScreens.config("jade"), NEVER));
        }
        if (mods.isLoaded("justenoughstructures")) {
            OtherMods.install(otherModsEntry("jes_browser", "justenoughstructures", "key.justenoughstructures.open"),
                    menu("jes_browser", PackScreens.noArgs(PackScreens.JES_SCREEN), PackScreens::jesBlocked));
        }
        if (mods.isLoaded("pingwheel")) {
            OtherMods.install(otherModsEntry("pingwheel_settings", "pingwheel", "key.pingwheel.open_settings"),
                    menu("pingwheel_settings", PackScreens.config("pingwheel"), NEVER));
        }
        if (mods.isLoaded("vc_audio_distance")) {
            OtherMods.install(otherModsEntry("voicephysics_settings", "vc_audio_distance", "key.vc-audio-distance.open_settings"),
                    menu("voicephysics_settings", PackScreens.config("vc_audio_distance"), NEVER));
        }
        if (mods.isLoaded("iris")) {
            OtherMods.install(otherModsEntry("iris_shaders", "iris", "iris.keybind.shaderPackSelection"), menu("iris_shaders", PackScreens.config("iris"), NEVER));
        }
        if (mods.isLoaded("modernfix")) {
            OtherMods.install(otherModsEntry("modernfix_config", "modernfix", "key.modernfix.config"), menu("modernfix_config", PackScreens.config("modernfix"), NEVER));
        }
        if (mods.isLoaded("configured")) {
            // Configured's key opens NeoForge's own mod list, which Configured fills with config buttons
            OtherMods.install(otherModsEntry("configured_mods", "configured", "key.configured.open_mod_list"),
                    menu("configured_mods", () -> true, NEVER, () -> Minecraft.getInstance().setScreen(new ModListScreen(null))));
        }
        if (mods.isLoaded("mod_menu")) {
            OtherMods.install(otherModsEntry("modmenu_mods", "mod_menu", "key.better_modlist.open_menu"), menu("modmenu_mods", PackScreens.withParent(PackScreens.MOD_MENU), NEVER));
        }
        if (mods.isLoaded("chunkloaders")) {
            OtherMods.install(otherModsEntry("chunkloaders_map", "chunkloaders", "chunkloaders.keys.open_screen"),
                    menu("chunkloaders_map", PackScreens.CHUNK_LOADERS, PackScreens::chunkMapBlocked));
        }
        if (mods.isLoaded("xaerominimap")) {
            OtherMods.install(otherModsEntry("xaero_minimap_settings", "xaerominimap", "gui.xaero_minimap_settings"),
                    menu("xaero_minimap_settings", PackScreens.config("xaerominimap"), NEVER));
            OtherMods.install(otherModsEntry("xaero_waypoints", "xaerominimap", "gui.xaero_waypoints_key"), menu("xaero_waypoints", PackScreens.WAYPOINTS, NEVER));
        }
        if (mods.isLoaded("xaeroworldmap")) {
            OtherMods.install(otherModsEntry("xaero_worldmap_settings", "xaeroworldmap", "gui.xaero_open_settings"),
                    menu("xaero_worldmap_settings", PackScreens.config("xaeroworldmap"), NEVER));
        }
        if (mods.isLoaded("openpartiesandclaims")) {
            boolean team = PackScreens.opacTeam();
            PackScreens.Made party = PackScreens.withTwoParents(PackScreens.OPAC_PARTY);
            OtherMods.install(otherModsEntry("opac_menu", "openpartiesandclaims", team ? "gui.xaero_pac_key_open_menu gui.xaero_pac_key_open_hub_menu" : "gui.xaero_pac_key_open_menu"),
                    menu("opac_menu", team ? PackScreens.OPAC_TEAM_HUB : PackScreens.withTwoParents(PackScreens.OPAC_MAIN), NEVER));
            // Team Claims has no party key: its hub holds the party tab
            OtherMods.install(otherModsEntry("opac_party", "openpartiesandclaims", "gui.xaero_pac_key_open_party_screen"),
                    menu("opac_party", () -> !team && party.works().getAsBoolean(), NEVER, party.show()));
        }
        if (mods.isLoaded("oreexcavation")) {
            OtherMods.install(otherModsEntry("oreexcavation_shapes", "oreexcavation", "oreexcavation.key.shape_edit"),
                    menu("oreexcavation_shapes", PackScreens.noArgs(PackScreens.ORE_SHAPES), NEVER));
        }
        if (mods.isLoaded("forgematica")) {
            // its hotkeys are MaFgLib's, not Key Binds: its main menu key and the clashing ones are turned off in MaFgLib (audit section C);
            // the printer's options are a tab of this menu's Configuration
            OtherMods.install(otherModsEntry("litematica_menu", "forgematica", ""), menu("litematica_menu", PackScreens.noArgs(PackScreens.LITEMATICA_MENU), NEVER));
            ForgematicaHotkeys.register();
        }
    }
}
