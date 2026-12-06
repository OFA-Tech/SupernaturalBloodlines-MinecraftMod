package net.ofatech.supernaturalbloodlines.core.supernatural;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.ofatech.supernaturalbloodlines.core.supernatural.SkillTreeViews.View;
import org.junit.jupiter.api.Test;

/** R500: which skill trees a player is offered from the Vampirism tree entry, read from the shipped tree files. */
class SkillTreeViewsTest {
    private static final SkillTable TABLE = SkillDataTest.load(mod -> true);

    private static List<String> ids(SupernaturalRace race) {
        return SkillTreeViews.vampireSide(TABLE, race).stream().map(SkillTree.Entry::skill).toList();
    }

    @Test
    void aHybridTypeInTheWerewolfFactionSeesBothTheFactionTreeAndTheVampireSide() {
        for (SupernaturalRace r : List.of(SupernaturalRace.HYBRID, SupernaturalRace.ORIGINAL_HYBRID, SupernaturalRace.TRIBRID)) {
            assertEquals(List.of(View.FACTION, View.VAMPIRE_SIDE), SkillTreeViews.of(TABLE, r, true), r.id());
        }
    }

    @Test
    void aHybridTypeWithNoFactionStillSeesTheVampireSide() {
        assertEquals(List.of(View.VAMPIRE_SIDE), SkillTreeViews.of(TABLE, SupernaturalRace.HYBRID, false));
    }

    @Test
    void everyoneElseSeesOnlyTheirFactionsOwnTree() {
        for (SupernaturalRace r : List.of(SupernaturalRace.WEREWOLF, SupernaturalRace.VAMPIRE, SupernaturalRace.ORIGINAL, SupernaturalRace.HERETIC,
                SupernaturalRace.AUGUSTINE, SupernaturalRace.HUNTER, SupernaturalRace.WITCH, SupernaturalRace.SIPHONER)) {
            assertEquals(List.of(View.FACTION), SkillTreeViews.of(TABLE, r, true), r.id());
            assertEquals(List.of(), SkillTreeViews.of(TABLE, r, false), r.id() + " with no faction");
        }
        assertEquals(List.of(), SkillTreeViews.of(TABLE, SupernaturalRace.HUMAN, false));
    }

    @Test
    void theVampireSideIsTheHybridTreesVampireSkillsAndNothingElse() {
        assertEquals(List.of("S-VAM-1", "S-VAM-2", "S-VAM-3", "S-VAM-6", "S-VAM-8", "S-VAM-9"), ids(SupernaturalRace.HYBRID));
        assertEquals(List.of("S-VAM-1", "S-VAM-3", "S-VAM-6", "S-VAM-8", "S-VAM-9"), ids(SupernaturalRace.ORIGINAL_HYBRID));
        assertEquals(List.of("S-VAM-6", "S-VAM-8", "S-VAM-9"), ids(SupernaturalRace.TRIBRID));
    }

    @Test
    void aPlainWerewolfsTreeHasNoVampireSkillsToShow() {
        assertTrue(TABLE.tree(SupernaturalRace.WEREWOLF).entries().stream().noneMatch(e -> e.skill().startsWith("S-VAM-")));
        assertEquals(List.of(), ids(SupernaturalRace.WEREWOLF));
    }

    @Test
    void withNoVampireSkillsInTheCatalogueThereIsNothingToOffer() {
        assertEquals(List.of(View.FACTION), SkillTreeViews.of(SkillTable.EMPTY, SupernaturalRace.HYBRID, true));
        assertEquals(List.of(), SkillTreeViews.of(SkillTable.EMPTY, SupernaturalRace.HYBRID, false));
    }
}
