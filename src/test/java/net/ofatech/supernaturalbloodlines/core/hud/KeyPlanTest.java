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

    @Test
    void theModeNoReplacementKeysAreAlwaysCovered() {
        List<String> none = KeyPlan.covered(Set.of());
        assertTrue(none.containsAll(KeyPlan.MODE));
        assertTrue(none.containsAll(KeyPlan.NO_REPLACEMENT));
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
    void theHiddenModeKeysAreNotReadByOurInput() {
        String input = net.ofatech.supernaturalbloodlines.SourceTree.read(
                "src/main/java/net/ofatech/supernaturalbloodlines/parts/hud/client/tensura/TensuraInput.java");
        assertFalse(input.contains("NEXT_ABILITY_MODE") || input.contains("PREVIOUS_ABILITY_MODE"), "a covered key is read as if it were still bound");
    }

    @Test
    void theCoverRunAsksNoWorldAndNoServer() {
        String cover = net.ofatech.supernaturalbloodlines.SourceTree.read("src/main/java/net/ofatech/supernaturalbloodlines/parts/hud/client/KeyCover.java");
        assertFalse(cover.contains("mc.level") || cover.contains("canSend("), "the key cover depends on a world or on the server again");
    }

    @Test
    void everyCoveredIdIsInTheKeyLangList() {
        for (String id : KeyPlan.covered(EVERYTHING)) {
            assertTrue(id.matches("(keys?\\.|[a-z0-9_]+\\.keybinding\\.)[a-z0-9_.]+"), id);
        }
    }

    @Test
    void theAltPlanTable() {
        assertEquals(KeyPlan.Mode.NEXT, KeyPlan.modeChange(true, false));
        assertEquals(KeyPlan.Mode.PREVIOUS, KeyPlan.modeChange(true, true));
        assertEquals(KeyPlan.Mode.NONE, KeyPlan.modeChange(false, true));
        assertEquals(KeyPlan.Mode.NONE, KeyPlan.modeChange(false, false));
    }
}
