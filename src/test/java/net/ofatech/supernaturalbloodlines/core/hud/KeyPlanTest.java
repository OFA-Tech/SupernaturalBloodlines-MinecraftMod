package net.ofatech.supernaturalbloodlines.core.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class KeyPlanTest {
    private static final Set<String> EVERYTHING = new HashSet<>();

    static {
        EVERYTHING.addAll(KeyPlan.MENU);
        EVERYTHING.addAll(KeyPlan.CONTEXT);
        EVERYTHING.addAll(KeyPlan.DEBUG);
    }

    private static List<String> allLists() {
        List<String> all = new ArrayList<>();
        all.addAll(KeyPlan.MENU);
        all.addAll(KeyPlan.CONTEXT);
        all.addAll(KeyPlan.MODE);
        all.addAll(KeyPlan.DEBUG);
        all.addAll(KeyPlan.NO_REPLACEMENT);
        all.addAll(KeyPlan.LEFT_ALONE);
        return all;
    }

    @Test
    void everyKeyOfTheOwnersTableIsInExactlyOneList() {
        List<String> all = allLists();
        assertEquals(all.size(), new HashSet<>(all).size(), "an id is listed twice: " + all);
        for (String id : List.of("tensura.keybinding.main_gui", "keys.vampirism.select_skills", "keys.vampirism.skill_screen", "key.ascension.codex",
                "key.tensurahorizons.journal", "keys.vampirism.select_ammo", "keys.vampirism.minion_task", "tensura.keybinding.name", "tensura.keybinding.dodge",
                "key.greatsage.voice", "key.greatsage.panic", "key.infinity.soul_release", "tensura.keybinding.next_mode", "tensura.keybinding.previous_mode",
                "tensura.keybinding.reload_configs", "key.tensura_magic_growth.toggle_magicule_debug_hud", "key.tensura_trainer.open", "key.tensura_trainer.toggle",
                "key.stextras.config_command_one", "key.stextras.config_command_two", "key.stextras.config_command_three")) {
            assertTrue(all.contains(id), id);
        }
    }

    /** The 2026-12-14 audit (docs/compat/other-mods-audit.md): each key of a menu brought onto the Other mods page is a menu key, hidden only while its badge works. */
    @Test
    void theAuditedMenuKeysAreMenuKeys() {
        for (String id : List.of("key.infinity.codex", "key.infinity.control_panel", "key.jade.config", "key.justenoughstructures.open", "key.pingwheel.open_settings",
                "key.vc-audio-distance.open_settings", "iris.keybind.shaderPackSelection", "key.modernfix.config", "key.configured.open_mod_list",
                "key.better_modlist.open_menu", "chunkloaders.keys.open_screen", "gui.xaero_minimap_settings", "gui.xaero_waypoints_key", "gui.xaero_open_settings",
                "gui.xaero_pac_key_open_menu", "gui.xaero_pac_key_open_party_screen", "gui.xaero_pac_key_open_hub_menu", "oreexcavation.key.shape_edit",
                "key.voice_chat", "key.voice_chat_group", "key.voice_chat_settings")) {
            assertTrue(KeyPlan.MENU.contains(id), id);
            assertFalse(KeyPlan.covered(Set.of()).contains(id), id + " is hidden with no badge");
            assertTrue(KeyPlan.covered(Set.of(id)).contains(id), id);
        }
    }

    @Test
    void theMapAndTheQuickTogglesStayVisible() {
        for (String id : List.of("gui.xaero_open_map", "iris.keybind.toggleShaders", "iris.keybind.reload", "key.jade.show_overlay", "key.pingwheel.ping_location",
                "key.liberanimalium.fauna_panel", "key.sophisticatedbackpacks.open_backpack", "accessories.key.open_accessories_screen", "key.curios.open.desc")) {
            assertFalse(KeyPlan.covered(EVERYTHING).contains(id), id);
        }
    }

    @Test
    void theNoReplacementKeysAreAlwaysCoveredAndTheModeKeysNever() {
        List<String> none = KeyPlan.covered(Set.of());
        assertTrue(none.containsAll(KeyPlan.NO_REPLACEMENT));
        for (String id : KeyPlan.MODE) {
            assertFalse(none.contains(id), id + " is the player's mode key: Tensura reads it for Alt + scroll, so it stays bound");
            assertFalse(KeyPlan.covered(EVERYTHING).contains(id), id);
            assertFalse(CoveredKeyIds.all(true, true, true, true, EVERYTHING).contains(id), id);
        }
    }

    @Test
    void aKeyWithAReplacementIsCoveredOnlyWhileItsReplacementWorks() {
        List<String> none = KeyPlan.covered(Set.of());
        for (String id : EVERYTHING) {
            assertFalse(none.contains(id), id + " is covered with no replacement");
        }
        for (String id : EVERYTHING) {
            List<String> one = KeyPlan.covered(Set.of(id));
            assertTrue(one.contains(id), id);
            assertEquals(none.size() + 1, one.size(), "only " + id + " is added");
        }
    }

    @Test
    void aReplacementOfAKeyNotInTheTableCoversNothing() {
        assertEquals(KeyPlan.covered(Set.of()), KeyPlan.covered(Set.of("keys.vampirism.auto", "made.up")));
    }

    @Test
    void theLeftAloneKeysAreNeverCovered() {
        List<String> all = KeyPlan.covered(EVERYTHING);
        for (String id : KeyPlan.LEFT_ALONE) {
            assertFalse(all.contains(id), id);
        }
        assertTrue(KeyPlan.LEFT_ALONE.contains("keys.vampirism.auto"));
        assertTrue(KeyPlan.LEFT_ALONE.contains("keys.vampirism.blood_potion_crafting"));
    }

    @Test
    void theNamingKeyIsTheRealOneNotTheTypo() {
        assertTrue(KeyPlan.CONTEXT.contains("tensura.keybinding.name"));
        assertFalse(allLists().contains("tensura.keybinding.naming"));
    }

    @Test
    void theCoveredKeyListGrowsByThePlanAndKeepsItsOrder() {
        List<String> base = CoveredKeyIds.all(true, true, true, true);
        List<String> full = CoveredKeyIds.all(true, true, true, true, EVERYTHING);
        assertEquals(base, full.subList(0, base.size()));
        assertEquals(base.size() + KeyPlan.covered(EVERYTHING).size(), full.size());
        assertEquals(full.size(), new HashSet<>(full).size(), "no id twice");
    }

    @Test
    void ourInputReadsTheModeKeyThroughThePlayersBindingNotAHardCodedAlt() {
        String input = net.ofatech.supernaturalbloodlines.SourceTree.read(
                "src/main/java/net/ofatech/supernaturalbloodlines/parts/hud/client/tensura/TensuraInput.java");
        assertFalse(input.contains("hasAltDown"), "the mode modifier is Tensura's next_mode binding, which the player may have moved");
        assertTrue(input.contains("ModeKey.nextHeld()") && input.contains("ModeKey.previousHeld()"));
        assertFalse(input.contains("TensuraKeybinds"), "Tensura's key objects are read by name through ModeKey, not linked");
    }

    @Test
    void noHandlerOfOursTouchesTheMouseWheelSoTensurasAltScrollAndTheHotbarKeepWorking() {
        for (String f : net.ofatech.supernaturalbloodlines.SourceTree.javaFiles("main")) {
            if (!f.contains("/parts/hud/") || f.endsWith("/WheelScreen.java")) {
                continue; // the wheel screen has its own scroll while it is open
            }
            String text = net.ofatech.supernaturalbloodlines.SourceTree.read(f);
            if (f.endsWith("/OutputKey.java")) {
                // the skill output key (2026-12-20) takes the wheel only while it is held: Tensura's Alt + scroll and the hotbar are untouched otherwise
                int held = text.indexOf("physicallyDown(mc, HudKeys.SKILL_OUTPUT)");
                assertTrue(held >= 0 && held < text.indexOf("setCanceled(true)"), f + " cancels the wheel without its key held");
                continue;
            }
            // the world's scroll (the hotbar, Tensura's presets) is nobody's but the game's and Tensura's
            assertFalse(text.contains("MouseScrollingEvent") || text.contains("mouseScrolled(Minecraft"), f + " intercepts the world's mouse wheel");
        }
    }

    @Test
    void coveringDoesNotSaveOptionsOrReadALegacyBackup() {
        String cover = net.ofatech.supernaturalbloodlines.SourceTree.read("src/main/java/net/ofatech/supernaturalbloodlines/parts/hud/client/KeyCover.java");
        assertFalse(cover.contains("options.save("), "covering must let Minecraft save options on its normal schedule");
        assertFalse(cover.contains("RecordFile") || cover.contains("CoverRun") || cover.contains("hud-keys.json"),
                "covering must not read or restore old bindings");
    }

    @Test
    void coveringAsksNoWorldAndNoServer() {
        String cover = net.ofatech.supernaturalbloodlines.SourceTree.read("src/main/java/net/ofatech/supernaturalbloodlines/parts/hud/client/KeyCover.java");
        assertFalse(cover.contains("mc.level") || cover.contains("canSend("), "the key cover depends on a world or on the server again");
    }

    @Test
    void everyCoveredIdLooksLikeAKeyId() {
        // the ids are checked against the pack's key list in NoRawKeyIdsTest; some mods name keys outside key.* (Xaero's gui.xaero_*, Iris' iris.keybind.*)
        for (String id : KeyPlan.covered(EVERYTHING)) {
            assertTrue(id.matches("[a-z][a-z0-9_-]*(\\.[A-Za-z0-9_-]+)+"), id);
        }
    }

    @Test
    void theAltPlanTable() {
        assertEquals(KeyPlan.Mode.NEXT, KeyPlan.modeChange(true, false));
        assertEquals(KeyPlan.Mode.PREVIOUS, KeyPlan.modeChange(true, true));
        assertEquals(KeyPlan.Mode.NONE, KeyPlan.modeChange(false, true));
        assertEquals(KeyPlan.Mode.NONE, KeyPlan.modeChange(false, false));
    }

    @Test
    void theBindingAwarePlanTable() {
        // next held: next, and back with Shift
        assertEquals(KeyPlan.Mode.NEXT, KeyPlan.modeChange(true, false, false));
        assertEquals(KeyPlan.Mode.PREVIOUS, KeyPlan.modeChange(true, false, true));
        // a bound previous key goes back by itself, and wins over next
        assertEquals(KeyPlan.Mode.PREVIOUS, KeyPlan.modeChange(false, true, false));
        assertEquals(KeyPlan.Mode.PREVIOUS, KeyPlan.modeChange(true, true, false));
        // Shift alone is nothing
        assertEquals(KeyPlan.Mode.NONE, KeyPlan.modeChange(false, false, true));
        assertEquals(KeyPlan.Mode.NONE, KeyPlan.modeChange(false, false, false));
    }
}
