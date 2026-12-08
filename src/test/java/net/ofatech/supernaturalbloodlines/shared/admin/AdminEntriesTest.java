package net.ofatech.supernaturalbloodlines.shared.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.ofatech.supernaturalbloodlines.core.Part;
import org.junit.jupiter.api.Test;

class AdminEntriesTest {
    @Test
    void sixtyFiveKeysWithUniqueIds() {
        assertEquals(261 + 18 + 24 + 6 + 5 + 3 + 11 + 13 + 7 + 14 + 3 + 2 + 1 + 2 + 1 + 1 + 1 + 2 + 7 + 3 + 1 + 1 + 1 + 9 + 2, AdminEntries.ALL.size()); // 2: celestial_rite_discount and celestial_mana_factor (R877); 9: the five witch family and four witch trait chances (R873, R874); 1: bite_drain_link; 1: original_bottle_blood_cooldown_seconds; 3: phoenix_sword, eight_lives, hunters_curse; 7: the witch spells switch and its six numbers; 2: the raceMerge part switch and race_merge; 1: touch_weaknesses; 1: show_accurate_skills; 1: boss_faction_fights; 2: npc_force_feed and klaus_makes_hybrids; 2: forced_rites and its cost multiplier; 3: the three magic gene chances; 14: the copiedAbilities part switch and its thirteen keys; 7: the mimicry part switch and its six keys; 13: the raceForms part switch and its twelve keys; 11: plan 25's
        org.junit.jupiter.api.Assertions.assertTrue(AdminEntries.ALL.size() <= net.ofatech.supernaturalbloodlines.parts.supernatural.net.AdminSnapshotPayload.MAX_ROWS, "the Admin snapshot has no room for every row: raise AdminSnapshotPayload.MAX_ROWS and the hub protocol"); 
        Set<String> seen = new HashSet<>();
        for (SettingEntry e : AdminEntries.ALL) {
            assertTrue(seen.add(e.id()), "duplicate id " + e.id());
            assertEquals(e.file() + ":" + e.dottedPath(), e.id());
            assertTrue(AdminEntries.SECTIONS.contains(e.section()), "unknown section " + e.section() + " of " + e.id());
        }
    }

    @Test
    void everyPartSwitchNeedsARestartAndNothingElseDoes() {
        Set<String> restart = AdminEntries.ALL.stream().filter(e -> e.restart() == SettingEntry.Restart.SERVER_RESTART).map(SettingEntry::id)
                .collect(Collectors.toSet());
        Set<String> switches = new HashSet<>();
        for (Part p : Part.values()) {
            switches.add(AdminEntries.CORE_FILE + ":parts." + p.configKey());
        }
        assertEquals(switches, restart);
    }

    @Test
    void theClientCopiesAreTheThreeTensuraKeys() {
        Set<String> copies = AdminEntries.ALL.stream().filter(SettingEntry::clientCopy).map(SettingEntry::dottedPath).collect(Collectors.toSet());
        assertEquals(Set.of("layers", "undead_treatment_enabled", "apex_evolutions_enabled", "tweak_cleansing_altar_disabled", "skill_map_previews", "show_accurate_skills"), copies);
        assertTrue(AdminEntries.ALL.stream().filter(SettingEntry::clientCopy).allMatch(e -> e.file().equals((e.dottedPath().startsWith("tweak_") || e.dottedPath().startsWith("skill_map_") || e.dottedPath().startsWith("show_accurate_")) ? AdminEntries.SUPERNATURAL_FILE : AdminEntries.SPECIES_TENSURA_FILE)));
    }

    @Test
    void onlyTheReservedMixinSwitchIsHidden() {
        Set<String> hidden = AdminEntries.ALL.stream().filter(SettingEntry::isHidden).map(SettingEntry::id).collect(Collectors.toSet());
        assertEquals(Set.of(AdminEntries.HUD_FILE + ":mixins.hide_in_controls_mixin"), hidden);
    }

    @Test
    void sectionsAreGroupedInPageOrder() {
        List<String> order = AdminEntries.ALL.stream().map(SettingEntry::section).distinct().toList();
        assertEquals(AdminEntries.SECTIONS, order);
    }

    @Test
    void thereAreNoGameRulesYet() {
        assertTrue(AdminEntries.RULES.isEmpty());
    }

    @Test
    void gameRuleEntryResolvesById() {
        SettingEntry rule = SettingEntry.rule("someRule", SettingKind.GAMERULE_BOOL);
        assertEquals("gamerule:someRule", rule.id());
        assertEquals(rule, AdminEntries.find(AdminEntries.ALL, List.of(rule), "gamerule:someRule").orElseThrow());
        assertTrue(AdminEntries.find("gamerule:someRule").isEmpty(), "a rule that is not registered is not found");
    }
}
