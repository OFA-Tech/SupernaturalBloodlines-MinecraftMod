package net.ofatech.supernaturalbloodlines.core.skillmap;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RegionTabsTest {
    private static String name(Region r) {
        return r.name().charAt(0) + r.name().substring(1).toLowerCase();
    }

    private static Map<Region, RegionAccess.Access> access(RegionAccess.Access vampire, RegionAccess.Access hunter, RegionAccess.Access werewolf) {
        Map<Region, RegionAccess.Access> m = new EnumMap<>(Region.class);
        m.put(Region.VAMPIRE, vampire);
        m.put(Region.HUNTER, hunter);
        m.put(Region.WEREWOLF, werewolf);
        m.put(Region.SUPERNATURAL, RegionAccess.Access.LIVE);
        return m;
    }

    @Test
    void oneTabPerRegionWithItsNameAndItsCredit() {
        var access = access(RegionAccess.Access.LIVE, RegionAccess.Access.PREVIEW, RegionAccess.Access.PREVIEW);
        var tabs = RegionTabs.build(Map.of(PointKind.VAMPIRE, 0, PointKind.SUPERNATURAL, 5), access, RegionTabsTest::name);
        assertEquals(List.of(Region.VAMPIRE, Region.HUNTER, Region.WEREWOLF, Region.SUPERNATURAL), tabs.stream().map(RegionTabs.Tab::region).toList());
        assertEquals("Vampire 0", tabs.get(0).named());
        assertEquals("0", tabs.get(0).compact());
        assertEquals("Supernatural 5", tabs.get(3).named());
        assertEquals("5", tabs.get(3).compact());
    }

    @Test
    void aRegionWithoutACreditTypeForThisPlayerHasNoNumber() {
        var access = access(RegionAccess.Access.LIVE, RegionAccess.Access.PREVIEW, RegionAccess.Access.PREVIEW);
        var tabs = RegionTabs.build(Map.of(PointKind.VAMPIRE, 3, PointKind.SUPERNATURAL, 5), access, RegionTabsTest::name);
        RegionTabs.Tab hunter = tabs.get(1);
        assertNull(hunter.credit());
        assertEquals("Hunter", hunter.named());
        assertEquals("", hunter.compact());
        assertTrue(hunter.preview());
        assertTrue(!tabs.get(0).preview());
    }

    @Test
    void aHybridsVampirePoolIsTheVampireTabsCredit() {
        // a hybrid is a werewolf with the vampire side: the map's credits hold both pools, and Vampire shows its own
        var access = access(RegionAccess.Access.LIVE, RegionAccess.Access.ABSENT, RegionAccess.Access.LIVE);
        var tabs = RegionTabs.build(Map.of(PointKind.VAMPIRE, 2, PointKind.WEREWOLF, 7, PointKind.SUPERNATURAL, 1), access, RegionTabsTest::name);
        assertEquals(2, tabs.get(0).credit());
        assertEquals(7, tabs.get(1).credit());
        assertEquals(Region.WEREWOLF, tabs.get(1).region());
    }

    @Test
    void absentRegionsGetNoTab() {
        var access = access(RegionAccess.Access.ABSENT, RegionAccess.Access.ABSENT, RegionAccess.Access.ABSENT);
        var tabs = RegionTabs.build(Map.of(PointKind.SUPERNATURAL, 5), access, RegionTabsTest::name);
        assertEquals(List.of(Region.SUPERNATURAL), tabs.stream().map(RegionTabs.Tab::region).toList());
    }

    @Test
    void namesWhenTheRowFitsAndOnlyIconAndNumberWhenItDoesNot() {
        var access = access(RegionAccess.Access.LIVE, RegionAccess.Access.PREVIEW, RegionAccess.Access.PREVIEW);
        var tabs = RegionTabs.build(Map.of(PointKind.VAMPIRE, 0, PointKind.SUPERNATURAL, 5), access, RegionTabsTest::name);
        // 6 px a character, 20 px for the icon and the padding, 4 between tabs
        int named = 0;
        for (var t : tabs) {
            named += 20 + 6 * t.named().length();
        }
        named += 4 * (tabs.size() - 1);
        var fits = RegionTabs.layout(tabs, named, 4, 20, s -> 6 * s.length());
        assertEquals(CreditsLayout.Mode.NAMES, fits.mode());
        var narrow = RegionTabs.layout(tabs, named - 1, 4, 20, s -> 6 * s.length());
        assertEquals(CreditsLayout.Mode.COMPACT, narrow.mode());
        assertEquals(List.of(26, 20, 20, 26), narrow.widths());
    }
}
