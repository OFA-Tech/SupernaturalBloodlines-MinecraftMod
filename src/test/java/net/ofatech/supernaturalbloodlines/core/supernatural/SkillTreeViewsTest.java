package net.ofatech.supernaturalbloodlines.core.supernatural;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.ofatech.supernaturalbloodlines.core.supernatural.SkillTreeViews.View;
import org.junit.jupiter.api.Test;

/** R500, changed by R520: which skill trees a player is offered from the Vampirism tree entry (both open Vampirism's own screen). */
class SkillTreeViewsTest {
    @Test
    void aHybridTypeInTheWerewolfFactionSeesBothTrees() {
        for (SupernaturalRace r : List.of(SupernaturalRace.HYBRID, SupernaturalRace.ORIGINAL_HYBRID, SupernaturalRace.TRIBRID)) {
            assertEquals(List.of(View.FACTION, View.VAMPIRE_SIDE), SkillTreeViews.of(r, true), r.id());
        }
    }

    @Test
    void aHybridTypeWithNoFactionStillSeesTheVampireTree() {
        assertEquals(List.of(View.VAMPIRE_SIDE), SkillTreeViews.of(SupernaturalRace.HYBRID, false));
    }

    @Test
    void everyoneElseSeesOnlyTheirFactionsOwnTree() {
        for (SupernaturalRace r : List.of(SupernaturalRace.WEREWOLF, SupernaturalRace.VAMPIRE, SupernaturalRace.ORIGINAL, SupernaturalRace.HERETIC,
                SupernaturalRace.AUGUSTINE, SupernaturalRace.HUNTER, SupernaturalRace.WITCH, SupernaturalRace.SIPHONER)) {
            assertEquals(List.of(View.FACTION), SkillTreeViews.of(r, true), r.id());
            assertEquals(List.of(), SkillTreeViews.of(r, false), r.id() + " with no faction");
        }
        assertEquals(List.of(), SkillTreeViews.of(SupernaturalRace.HUMAN, false));
    }

}
