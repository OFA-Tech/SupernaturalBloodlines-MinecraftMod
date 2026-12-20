package net.ofatech.supernaturalbloodlines.shared.hub;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class OtherModsTest {
    private static OtherMods.Opener opener(boolean works, AtomicInteger opened) {
        return new OtherMods.Opener() {
            public boolean works() {
                return works;
            }

            public void open() {
                opened.incrementAndGet();
            }
        };
    }

    @AfterEach
    void clear() {
        OtherMods.clear();
    }

    @Test
    void onlyAWorkingEntryHasAButton() {
        OtherMods.install(new OtherMods.Entry("a", "mod_a", "key.a", "label.a"), opener(true, new AtomicInteger()));
        OtherMods.install(new OtherMods.Entry("b", "mod_b", "key.b", "label.b"), opener(false, new AtomicInteger()));
        assertEquals(List.of("a"), OtherMods.installed().stream().map(OtherMods.Entry::id).toList());
        assertEquals(Set.of("key.a"), OtherMods.replacedKeys());
    }

    @Test
    void noModsInstalledMeansNoPage() {
        assertTrue(OtherMods.installed().isEmpty());
        assertTrue(OtherMods.replacedKeys().isEmpty());
    }

    @Test
    void aBlockedButtonCarriesItsReason() {
        OtherMods.Entry a = new OtherMods.Entry("a", "mod_a", "key.a", "label.a");
        OtherMods.Entry b = new OtherMods.Entry("b", "mod_b", "key.b", "label.b");
        List<OtherMods.Button> buttons = OtherMods.plan(List.of(a, b), Map.of("b", "why.b"));
        assertTrue(buttons.get(0).enabled());
        assertFalse(buttons.get(1).enabled());
        assertEquals("why.b", buttons.get(1).why());
    }

    private static OtherMods.Opener blocked(String why, AtomicInteger opened) {
        return new OtherMods.Opener() {
            public boolean works() {
                return true;
            }

            public String blocked() {
                return why;
            }

            public void open() {
                opened.incrementAndGet();
            }
        };
    }

    @Test
    void anEntryTheModCannotOpenYetIsShownWithItsReasonAndNeverOpens() {
        AtomicInteger opened = new AtomicInteger();
        OtherMods.install(new OtherMods.Entry("a", "mod_a", "", "label.a"), opener(true, opened));
        OtherMods.install(new OtherMods.Entry("b", "mod_b", "", "label.b"), blocked("why.b", opened));
        List<OtherMods.Button> buttons = OtherMods.buttons();
        assertEquals(List.of("a", "b"), buttons.stream().map(b -> b.entry().id()).toList());
        assertTrue(buttons.get(0).enabled());
        assertFalse(buttons.get(1).enabled());
        assertEquals("why.b", buttons.get(1).why());
        assertFalse(OtherMods.open("b"));
        assertEquals(0, opened.get());
    }

    @Test
    void anEntryWithNoKeyHidesNoKey() {
        OtherMods.install(new OtherMods.Entry("a", "mod_a", "", "label.a"), opener(true, new AtomicInteger()));
        assertTrue(OtherMods.replacedKeys().isEmpty());
        assertEquals(1, OtherMods.installed().size());
    }

    @Test
    void anEntryThatReplacesTwoKeysHidesBothOnlyWhileItWorks() {
        OtherMods.install(new OtherMods.Entry("a", "mod_a", "k1 k2", "label.a"), opener(true, new AtomicInteger()));
        OtherMods.install(new OtherMods.Entry("b", "mod_b", "k3 k4", "label.b"), opener(false, new AtomicInteger()));
        assertEquals(Set.of("k1", "k2"), OtherMods.replacedKeys());
        assertEquals(List.of("k1", "k2"), new OtherMods.Entry("a", "mod_a", "k1 k2", "l").keys());
        assertEquals(List.of(), new OtherMods.Entry("a", "mod_a", "", "l").keys());
    }

    @Test
    void theEntriesAreGroupedByTheirModInInstallOrder() {
        OtherMods.install(new OtherMods.Entry("a1", "mod_a", "k1", "l"), opener(true, new AtomicInteger()));
        OtherMods.install(new OtherMods.Entry("b1", "mod_b", "k2", "l"), opener(true, new AtomicInteger()));
        OtherMods.install(new OtherMods.Entry("a2", "mod_a", "k3", "l"), opener(true, new AtomicInteger()));
        var groups = OtherMods.groups(OtherMods.buttons());
        assertEquals(List.of("mod_a", "mod_b"), List.copyOf(groups.keySet()));
        assertEquals(List.of("a1", "a2"), groups.get("mod_a").stream().map(b -> b.entry().id()).toList());
    }

    @Test
    void everyMenuHasItsOwnArtAndAnUnknownOneHasNone() {
        List<String> menus = List.of("enchanted_book", "tensura_status", "vampirism_skills", "ascension_codex", "horizons_journal", "voicechat_menu", "voicechat_groups",
                "voicechat_settings", "infinity_codex", "infinity_panel", "infinity_fear", "jade_config", "jes_browser", "pingwheel_settings", "voicephysics_settings", "iris_shaders",
                "modernfix_config", "configured_mods", "modmenu_mods", "chunkloaders_map", "xaero_minimap_settings", "xaero_waypoints", "xaero_worldmap_settings",
                "opac_menu", "opac_party", "oreexcavation_shapes", "litematica_menu");
        Set<String> paths = new java.util.HashSet<>();
        for (String id : menus) {
            assertEquals("textures/gui/other_mods/" + id + ".png", OtherMods.iconPath(id));
            paths.add(OtherMods.iconPath(id));
        }
        assertEquals(menus.size(), paths.size(), "two menus share a texture");
        assertEquals(Set.copyOf(menus), OtherMods.artIds());
        assertEquals(null, OtherMods.iconPath("xyz"), "an unknown entry has no art of ours");
    }

    @Test
    void openingRunsTheOpenerOnlyWhenItWorks() {
        AtomicInteger opened = new AtomicInteger();
        OtherMods.install(new OtherMods.Entry("a", "mod_a", "key.a", "label.a"), opener(true, opened));
        OtherMods.install(new OtherMods.Entry("b", "mod_b", "key.b", "label.b"), opener(false, opened));
        assertTrue(OtherMods.open("a"));
        assertFalse(OtherMods.open("b"));
        assertFalse(OtherMods.open("nothing"));
        assertEquals(1, opened.get());
    }
}
