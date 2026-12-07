package net.ofatech.supernaturalbloodlines.core.skillmap;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SkillMapRouteTest {
    @Test
    void ourIdsGoToOurRules() {
        assertEquals(SkillMapRoute.Route.OURS, SkillMapRoute.route("S-VAM-4", false, false, false));
    }

    @Test
    void aForeignNodeOfALiveRegionOfALoadedModIsForeign() {
        assertEquals(SkillMapRoute.Route.FOREIGN, SkillMapRoute.route("vampirism:regen#vampire", true, false, true));
        assertEquals(SkillMapRoute.Route.FOREIGN, SkillMapRoute.route("werewolves:rage#werewolf", true, true, true));
    }

    @Test
    void aMissingModIsRefusedBeforeTheRegion() {
        assertEquals(SkillMapRoute.Route.REFUSE_NO_MOD, SkillMapRoute.route("vampirism:regen#vampire", false, false, true));
        assertEquals(SkillMapRoute.Route.REFUSE_NO_MOD, SkillMapRoute.route("vampirism:regen#hunter", false, true, true));
        assertEquals(SkillMapRoute.Route.REFUSE_NO_MOD, SkillMapRoute.route("werewolves:rage#werewolf", true, false, true));
    }

    @Test
    void aRegionThePlayerIsNotInIsRefused() {
        assertEquals(SkillMapRoute.Route.REFUSE_NOT_LIVE, SkillMapRoute.route("vampirism:regen#vampire", true, true, false));
    }

    @Test
    void garbageIsUnknown() {
        for (String id : new String[] {null, "", "  ", "vampirism:regen", "x#nowhere", "S-", "nonsense", "a".repeat(200)}) {
            assertEquals(SkillMapRoute.Route.REFUSE_UNKNOWN, SkillMapRoute.route(id, true, true, true), String.valueOf(id));
        }
    }

    @Test
    void theSupernaturalRegionIsNeverAForeignRoute() {
        assertEquals(SkillMapRoute.Route.REFUSE_UNKNOWN, SkillMapRoute.route("vampirism:regen#supernatural", true, true, true));
    }
}
