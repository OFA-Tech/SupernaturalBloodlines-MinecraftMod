package net.ofatech.supernaturalbloodlines.core.skillmap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import org.junit.jupiter.api.Test;

/** R560: the owner's lock list (2026-12-07), pinned id by id, and the decision it drives. */
class ShowLocksTest {
    private static final Set<String> SKILLS = Set.of(
            "vampirism:summon_bats", "vampirism:teleport", "vampirism:vampire_invisibility", "vampirism:freeze", "vampirism:dark_blood_projectile", "vampirism:hissing",
            "vampirism:vampire_disguise", "vampirism:half_invulnerable", "vampirism:sword_finisher", "vampirism:sunscreen", "vampirism:less_sundamage",
            "vampirism:vampire_lord", "vampirism:vampire_minion_stats_increase", "vampirism:lord_speed", "vampirism:lord_attack_speed", "vampirism:vampire_minion_collect",
            "vampirism:minion_recovery",
            "vampirism:hunter_disguise", "vampirism:crucifix_wielder", "vampirism:enhanced_blessing", "vampirism:ultimate_crucifix",
            "vampirism:hunter_lord", "vampirism:hunter_minion_stats_increase", "vampirism:minion_tech_crossbows", "vampirism:hunter_minion_collect",
            "werewolves:howling", "werewolves:wolf_pack", "werewolves:werewolf_lord", "werewolves:werewolf_minion_stats_increase", "werewolves:werewolf_minion_collect");
    private static final Set<String> ACTIONS = Set.of(
            "vampirism:bat", "vampirism:summon_bat", "vampirism:teleport", "vampirism:vampire_invisibility", "vampirism:freeze", "vampirism:dark_blood_projectile",
            "vampirism:hissing", "vampirism:disguise_vampire", "vampirism:half_invulnerable", "vampirism:sunscreen", "vampirism:disguise_hunter", "vampirism:lord_speed",
            "vampirism:lord_attack_speed", "werewolves:howling");
    /** The owner kept these buyable: garlic, stun bite, fear, fledgling (it also gives infect), and the show-fitting ones. */
    private static final Set<String> KEPT = Set.of(
            "vampirism:fledgling", "vampirism:garlic_diffuser", "vampirism:purified_garlic", "vampirism:garlic_diffuser_improved", "vampirism:blood_vision_garlic",
            "werewolves:stun_bite", "werewolves:fear", "vampirism:vampire_regeneration", "vampirism:vampire_rage", "vampirism:vampire_jump", "vampirism:hunter_awareness",
            "vampirism:blood_vision", "werewolves:rage", "werewolves:beast_form", "werewolves:human_form", "werewolves:leap");

    @Test
    void theShippedListIsTheOwnersListExactly() {
        ShowLocks locks = ShowLocks.current();
        assertEquals(SKILLS, locks.skills());
        assertEquals(ACTIONS, locks.actions());
    }

    @Test
    void whatTheOwnerKeptIsNeverLocked() {
        ShowLocks locks = ShowLocks.current();
        for (String id : KEPT) {
            assertFalse(locks.skill(id), id);
        }
        assertFalse(locks.action("vampirism:infect"), "infect stays usable");
        assertFalse(locks.skill("vampirism:fledgling"), "the skill that gives bat and infect stays buyable; only the bat action is locked");
        assertTrue(locks.action("vampirism:bat"));
    }

    @Test
    void theSwitchDecidesAndAnUnknownIdIsNeverLocked() {
        assertTrue(ShowLocks.skillLocked(true, "vampirism:teleport"));
        assertFalse(ShowLocks.skillLocked(false, "vampirism:teleport"));
        assertTrue(ShowLocks.actionLocked(true, "vampirism:bat"));
        assertFalse(ShowLocks.actionLocked(false, "vampirism:bat"));
        assertFalse(ShowLocks.skillLocked(true, "nonsense"));
        assertFalse(ShowLocks.skillLocked(true, null));
        assertFalse(ShowLocks.actionLocked(true, null));
    }

    @Test
    void theParserReadsTheTwoListsAndRefusesAnythingElse() {
        ShowLocks l = ShowLocks.parse("{\"skills\":[\"a:b\"],\"actions\":[\"c:d\"]}");
        assertEquals(Set.of("a:b"), l.skills());
        assertEquals(Set.of("c:d"), l.actions());
        assertEquals(Set.of(), ShowLocks.parse("{}").skills());
        assertThrows(RuntimeException.class, () -> ShowLocks.parse("[1]"));
        assertThrows(RuntimeException.class, () -> ShowLocks.parse("{\"skills\":[1]}"));
    }

    @Test
    void aLockedNodeDrawsTheLockBadgeAndNothingElseChanges() {
        NodeLook base = NodeLook.of(NodeState.LOCKED, false);
        assertFalse(base.lock());
        NodeLook badge = base.withLock();
        assertTrue(badge.lock());
        assertEquals(base.iconAlpha(), badge.iconAlpha());
        assertFalse(badge.plus());
        assertEquals("show_locked", LockReason.SHOW_LOCKED.name().toLowerCase());
    }
}
