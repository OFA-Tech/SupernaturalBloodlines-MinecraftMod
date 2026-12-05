package net.ofatech.supernaturalbloodlines.parts.species.group;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.ofatech.supernaturalbloodlines.core.group.MultiTypeSwitches;
import net.ofatech.supernaturalbloodlines.shared.admin.AdminEntries;
import net.ofatech.supernaturalbloodlines.shared.admin.AdminSettings;
import net.ofatech.supernaturalbloodlines.shared.admin.SettingEntry;
import net.ofatech.supernaturalbloodlines.shared.admin.SettingValue;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class MultiTypeConfigTest {
    static final List<String> KEYS = List.of("multi_type_groups", "join_rules_enabled", "release_unfit_members", "release_grace_seconds", "coven_npcs_enabled",
            "circle_npcs_per_member");

    @AfterEach
    void restore() {
        KEYS.forEach(k -> GroupsConfig.override(k, null));
        GroupsConfig.override("groups_enabled", null);
    }

    @Test
    void thereAreSixKeysAndTheSupersededOneIsGone() {
        assertEquals(6, KEYS.stream().distinct().count());
        for (String k : KEYS) {
            assertTrue(AdminEntries.find(GroupsConfig.FILE + ":" + k).isPresent(), "no Admin row for " + k);
        }
        assertTrue(AdminEntries.find(GroupsConfig.FILE + ":type_lost_grace_seconds").isEmpty());
    }

    @Test
    void defaultsAnswerBeforeTheFileLoads() {
        assertTrue(GroupsConfig.multiTypeGroups());
        assertTrue(GroupsConfig.joinRulesEnabled());
        assertTrue(GroupsConfig.releaseUnfitMembers());
        assertEquals(30, GroupsConfig.releaseGraceSeconds());
        assertTrue(GroupsConfig.covenNpcsEnabled());
        assertEquals(1, GroupsConfig.circleNpcsPerMember());
    }

    @Test
    void overrideRestores() {
        GroupsConfig.override("multi_type_groups", false);
        assertFalse(GroupsConfig.multiTypeGroups());
        restore();
        assertTrue(GroupsConfig.multiTypeGroups());
    }

    @Test
    void graceIsClampedToItsBounds() {
        GroupsConfig.override("release_grace_seconds", -1);
        assertEquals(0, GroupsConfig.releaseGraceSeconds());
        GroupsConfig.override("release_grace_seconds", 3601);
        assertEquals(3600, GroupsConfig.releaseGraceSeconds());
    }

    @Test
    void circleNpcsAreClampedToTheirBounds() {
        GroupsConfig.override("circle_npcs_per_member", -1);
        assertEquals(0, GroupsConfig.circleNpcsPerMember());
        GroupsConfig.override("circle_npcs_per_member", 5);
        assertEquals(4, GroupsConfig.circleNpcsPerMember());
    }

    @Test
    void multiOffIsOnlyTheMain() {
        assertTrue(MultiTypeSwitches.multiOn(true, true));
        assertFalse(MultiTypeSwitches.multiOn(true, false));
        assertFalse(MultiTypeSwitches.multiOn(false, true));
        assertFalse(MultiTypeSwitches.multiOn(false, false));
    }

    @Test
    void releaseNeedsJoinRulesAndItsOwnKey() {
        int on = 0;
        for (boolean groups : new boolean[] {false, true}) {
            for (boolean join : new boolean[] {false, true}) {
                for (boolean rel : new boolean[] {false, true}) {
                    if (MultiTypeSwitches.releaseOn(groups, join, rel)) {
                        on++;
                        assertTrue(groups && join && rel);
                    }
                }
            }
        }
        assertEquals(1, on);
    }

    @Test
    void joinRulesNeedGroupsOn() {
        assertTrue(MultiTypeSwitches.joinRulesOn(true, true));
        assertFalse(MultiTypeSwitches.joinRulesOn(false, true));
        assertFalse(MultiTypeSwitches.joinRulesOn(true, false));
    }

    @Test
    void covenNpcsNeedCovensOn() {
        assertTrue(MultiTypeSwitches.covenNpcsOn(true, true, true));
        assertFalse(MultiTypeSwitches.covenNpcsOn(true, false, true));
        assertFalse(MultiTypeSwitches.covenNpcsOn(false, true, true));
        assertFalse(MultiTypeSwitches.covenNpcsOn(true, true, false));
    }

    @Test
    void circleNpcsNeedLinkAndCovenNpcsAndANonZeroCap() {
        int on = 0;
        for (int mask = 0; mask < 16; mask++) {
            boolean groups = (mask & 1) != 0;
            boolean covens = (mask & 2) != 0;
            boolean link = (mask & 4) != 0;
            boolean npcs = (mask & 8) != 0;
            if (MultiTypeSwitches.circleNpcsOn(groups, covens, link, npcs, 1)) {
                on++;
                assertEquals(15, mask);
            }
        }
        assertEquals(1, on);
        assertFalse(MultiTypeSwitches.circleNpcsOn(true, true, true, true, 0));
    }

    @Test
    void theSwitchesAreIndependent() {
        GroupsConfig.override("release_unfit_members", false);
        assertTrue(GroupsConfig.joinRulesEnabled());
        assertTrue(GroupsConfig.multiTypeGroups());
    }

    @Test
    void theKeysAreOperatorOnly() {
        AdminSettings.Writer never = new AdminSettings.Writer() {
            @Override
            public void set(net.neoforged.neoforge.common.ModConfigSpec.ConfigValue<?> value, Object boxed) {
                throw new AssertionError("written");
            }

            @Override
            public void save(net.neoforged.neoforge.common.ModConfigSpec spec) {
                throw new AssertionError("saved");
            }

            @Override
            public void setRule(SettingEntry rule, Object boxed) {
                throw new AssertionError("rule");
            }
        };
        for (String key : KEYS) {
            String id = GroupsConfig.FILE + ":" + key;
            for (int level : new int[] {0, 1}) {
                assertEquals(AdminSettings.Status.NOT_OP, AdminSettings.apply(level, id, new SettingValue.Int(5), never).status(), key + " at " + level);
            }
        }
    }
}
