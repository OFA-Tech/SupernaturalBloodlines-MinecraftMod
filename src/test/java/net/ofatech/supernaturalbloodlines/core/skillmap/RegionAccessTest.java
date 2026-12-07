package net.ofatech.supernaturalbloodlines.core.skillmap;

import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RegionAccessTest {
    private static final String V = "vampirism:vampire";
    private static final String H = "vampirism:hunter";
    private static final String W = "werewolves:werewolf";

    @Test
    void humanHasOnlyTheSupernaturalRegionLive() {
        assertEquals(Set.of(Region.SUPERNATURAL), RegionAccess.live(null, false));
    }

    @Test
    void eachFactionHasItsOwnRegionLive() {
        assertEquals(Set.of(Region.VAMPIRE, Region.SUPERNATURAL), RegionAccess.live(V, false));
        assertEquals(Set.of(Region.HUNTER, Region.SUPERNATURAL), RegionAccess.live(H, false));
        assertEquals(Set.of(Region.WEREWOLF, Region.SUPERNATURAL), RegionAccess.live(W, false));
    }

    @Test
    void aHybridTypeHasBothSidesLive() {
        assertEquals(Set.of(Region.VAMPIRE, Region.WEREWOLF, Region.SUPERNATURAL), RegionAccess.live(W, true));
    }

    @Test
    void previewsShowNonLiveRegionsOfLoadedModsOnly() {
        Map<Region, RegionAccess.Access> a = RegionAccess.of(Set.of(Region.WEREWOLF, Region.SUPERNATURAL), true, true, true);
        assertEquals(RegionAccess.Access.LIVE, a.get(Region.WEREWOLF));
        assertEquals(RegionAccess.Access.PREVIEW, a.get(Region.VAMPIRE));
        assertEquals(RegionAccess.Access.PREVIEW, a.get(Region.HUNTER));
        assertEquals(RegionAccess.Access.LIVE, a.get(Region.SUPERNATURAL));
    }

    @Test
    void absentModsRemoveTheirRegionsEvenWithPreviews() {
        Map<Region, RegionAccess.Access> a = RegionAccess.of(Set.of(Region.SUPERNATURAL), false, false, true);
        assertEquals(RegionAccess.Access.ABSENT, a.get(Region.VAMPIRE));
        assertEquals(RegionAccess.Access.ABSENT, a.get(Region.HUNTER));
        assertEquals(RegionAccess.Access.ABSENT, a.get(Region.WEREWOLF));
        assertEquals(RegionAccess.Access.LIVE, a.get(Region.SUPERNATURAL));
        Map<Region, RegionAccess.Access> onlyVampirism = RegionAccess.of(Set.of(Region.SUPERNATURAL), true, false, true);
        assertEquals(RegionAccess.Access.ABSENT, onlyVampirism.get(Region.WEREWOLF));
        assertEquals(RegionAccess.Access.PREVIEW, onlyVampirism.get(Region.VAMPIRE));
    }

    @Test
    void previewsOffLeavesOnlyLiveRegions() {
        Map<Region, RegionAccess.Access> a = RegionAccess.of(Set.of(Region.VAMPIRE, Region.SUPERNATURAL), true, true, false);
        assertEquals(RegionAccess.Access.LIVE, a.get(Region.VAMPIRE));
        assertEquals(RegionAccess.Access.ABSENT, a.get(Region.HUNTER));
        assertEquals(RegionAccess.Access.ABSENT, a.get(Region.WEREWOLF));
    }

    @Test
    void aLiveRegionOfAnAbsentModIsAbsent() {
        Map<Region, RegionAccess.Access> a = RegionAccess.of(Set.of(Region.VAMPIRE, Region.SUPERNATURAL), false, false, true);
        assertEquals(RegionAccess.Access.ABSENT, a.get(Region.VAMPIRE));
    }
}

