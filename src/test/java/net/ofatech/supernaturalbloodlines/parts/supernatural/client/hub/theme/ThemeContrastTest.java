package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.theme;

import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.BestiaryTiles;
import net.ofatech.supernaturalbloodlines.shared.hub.ThemeContrast;
import org.junit.jupiter.api.Test;

/** The supernatural part's themes, checked on the objects themselves (Tensura's theme has its own test in its part). */
class ThemeContrastTest {
    @Test
    void grimoireTextIsReadable() {
        ThemeContrast.assertReadable("grimoire", new GrimoireTheme());
    }

    @Test
    void bloodMoonTextIsReadable() {
        ThemeContrast.assertReadable("blood moon", new BloodMoonTheme());
    }

    @Test
    void bestiaryColoursStandOut() {
        java.util.function.BiConsumer<String, Double> atLeast3 = (what, ratio) -> org.junit.jupiter.api.Assertions.assertTrue(ratio >= 3, what + " is " + ratio + ":1");
        var grimoire = new GrimoireTheme();
        var moon = new BloodMoonTheme();
        atLeast3.accept("silhouette on parchment", ratio(BestiaryTiles.SILHOUETTE, grimoire.paper()));
        atLeast3.accept("boss frame on the blood moon", ratio(BestiaryTiles.BOSS_FRAME, moon.paper()));
        atLeast3.accept("creature frame on the blood moon", ratio(BestiaryTiles.CREATURE_FRAME, moon.paper()));
        for (int chip : new int[] {BestiaryTiles.CHIP_UNKNOWN, BestiaryTiles.CHIP_SEEN, BestiaryTiles.CHIP_DEFEATED}) {
            org.junit.jupiter.api.Assertions.assertTrue(ratio(BestiaryTiles.CHIP_TEXT, chip) >= 4.5, Integer.toHexString(chip));
        }
    }

    private static double ratio(int a, int b) {
        return net.ofatech.supernaturalbloodlines.shared.hub.Contrast.ratio(a, b);
    }

    @Test
    void thePackPerkLineIsReadableOnEveryTheme() {
        for (var theme : java.util.List.<net.ofatech.supernaturalbloodlines.shared.hub.HubTheme>of(new GrimoireTheme(), new BloodMoonTheme())) {
            double ratio = net.ofatech.supernaturalbloodlines.shared.hub.Contrast.ratio(
                    net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page.BookPackPage.perkColor(theme), theme.paper());
            org.junit.jupiter.api.Assertions.assertTrue(ratio >= 4.5, theme.getClass().getSimpleName() + " perk line is " + ratio + ":1 on its paper");
        }
    }
}
