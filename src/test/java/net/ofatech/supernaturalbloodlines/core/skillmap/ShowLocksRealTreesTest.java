package net.ofatech.supernaturalbloodlines.core.skillmap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** R560-R562 against the real 88 node shapes of the two mods (copied from the jars by tools/skillmap-fixtures.ps1) and their action table. */
class ShowLocksRealTreesTest {
    private static List<ShapeNode> trees() {
        List<ShapeNode> out = new ArrayList<>();
        Fixtures.LEVELS.forEach(n -> out.add(Fixtures.shape(n)));
        Fixtures.LORDS.forEach(n -> out.add(Fixtures.shape(n)));
        return out;
    }

    private static Set<String> allSkills() {
        List<String> all = new ArrayList<>();
        trees().forEach(t -> Fixtures.skills(t, all));
        return new HashSet<>(all);
    }

    @Test
    void everyLockedSkillIsASkillOfARealTree() {
        Set<String> real = allSkills();
        for (String id : ShowLocks.current().skills()) {
            assertTrue(real.contains(id), id + " is on the lock list but in no tree of either mod");
        }
    }

    @Test
    void everyLockedLordTreeSkillIsLockedAndNoLordTreeSkillIsLeftOut() {
        List<String> lord = new ArrayList<>();
        Fixtures.LORDS.forEach(n -> Fixtures.skills(Fixtures.shape(n), lord));
        for (String id : lord) {
            assertTrue(ShowLocks.current().skill(id), id + " is in a lord tree and not locked");
        }
    }

    @Test
    void theOwnersCountsHold() {
        Set<String> vamp = new HashSet<>(), wolf = new HashSet<>();
        ShowLocks.current().skills().forEach(s -> (s.startsWith("werewolves:") ? wolf : vamp).add(s));
        assertEquals(25, vamp.size(), "Vampirism skill ids");
        assertEquals(5, wolf.size(), "Werewolves skill ids");
        assertEquals(14, ShowLocks.current().actions().size(), "action ids");
    }

    @Test
    void aLockedActionBelongsToALockedSkillExceptTheBatWhichFledglingGives() {
        Map<String, String> actionOf = Map.ofEntries(Map.entry("vampirism:summon_bats", "vampirism:summon_bat"), Map.entry("vampirism:teleport", "vampirism:teleport"),
                Map.entry("vampirism:vampire_invisibility", "vampirism:vampire_invisibility"), Map.entry("vampirism:freeze", "vampirism:freeze"),
                Map.entry("vampirism:dark_blood_projectile", "vampirism:dark_blood_projectile"), Map.entry("vampirism:hissing", "vampirism:hissing"),
                Map.entry("vampirism:vampire_disguise", "vampirism:disguise_vampire"), Map.entry("vampirism:half_invulnerable", "vampirism:half_invulnerable"),
                Map.entry("vampirism:sunscreen", "vampirism:sunscreen"), Map.entry("vampirism:hunter_disguise", "vampirism:disguise_hunter"),
                Map.entry("vampirism:lord_speed", "vampirism:lord_speed"), Map.entry("vampirism:lord_attack_speed", "vampirism:lord_attack_speed"),
                Map.entry("werewolves:howling", "werewolves:howling"));
        Set<String> fromSkills = new HashSet<>(actionOf.values());
        for (var e : actionOf.entrySet()) {
            assertTrue(ShowLocks.current().skill(e.getKey()), e.getKey());
            assertTrue(ShowLocks.current().action(e.getValue()), e.getValue());
        }
        Set<String> rest = new HashSet<>(ShowLocks.current().actions());
        rest.removeAll(fromSkills);
        assertEquals(Set.of("vampirism:bat"), rest, "the only locked action with no locked skill of its own");
    }

    @Test
    void noNodeThatIsNotLockedIsStrandedBehindLockedParents() {
        int skipped = 0;
        for (ShapeNode root : trees()) {
            skipped += walk(root, List.of());
        }
        assertTrue(skipped >= 5, "the test is empty: only " + skipped + " skills sit directly below a locked node (10 in the shipped trees)");
    }

    private static int walk(ShapeNode n, List<ShapeNode> above) {
        int skipped = 0;
        List<List<String>> ancestors = new ArrayList<>();
        Set<String> owned = new HashSet<>();
        for (int i = above.size() - 1; i >= 0; i--) {
            List<String> level = above.get(i).skills();
            ancestors.add(level);
            level.stream().filter(s -> !ShowLocks.current().skill(s)).findFirst().ifPresent(owned::add);
        }
        for (String s : n.skills()) {
            if (ShowLocks.current().skill(s) || above.isEmpty()) {
                continue;
            }
            String modAnswer = above.get(above.size() - 1).skills().stream().anyMatch(owned::contains) ? "OK" : "PARENT_NOT_ENABLED";
            String got = ParentSkip.adjust(modAnswer, ancestors, owned::contains, id -> ShowLocks.current().skill(id), n.skills(), s, 9, 1);
            assertEquals("OK", got, s + " (under " + above.get(above.size() - 1).skills() + ") is stranded");
            if ("PARENT_NOT_ENABLED".equals(modAnswer)) {
                skipped++;
            }
        }
        List<ShapeNode> here = new ArrayList<>(above);
        here.add(n);
        for (ShapeNode c : n.children()) {
            skipped += walk(c, here);
        }
        return skipped;
    }
}
