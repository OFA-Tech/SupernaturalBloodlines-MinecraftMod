package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import net.ofatech.supernaturalbloodlines.shared.factionguide.Bestiary;
import org.junit.jupiter.api.Test;

/** The Guide's per-boss tables, kept beside Bestiary.ENTRIES: a renamed boss must not lose its portrait or its Bloodline link without a failure. */
class GuideModelTablesTest {
    private static final Path BOSS_ART = net.ofatech.supernaturalbloodlines.SourceTree.root().resolve("src/main/resources/assets/supernaturalbloodlines/textures/gui/boss");

    @Test
    void everyBossHasItsPortrait() {
        for (Bestiary.Entry e : Bestiary.ENTRIES) {
            if (e.group().equals("bosses")) {
                String name = e.id().substring(e.id().indexOf(':') + 1);
                String file = GuideModel.PORTRAIT.getOrDefault(name, name) + ".png";
                assertTrue(Files.exists(BOSS_ART.resolve(file)), e.id() + " has no portrait " + file);
            }
        }
        GuideModel.PORTRAIT.keySet().forEach(n -> assertTrue(Bestiary.BOSS_IDS.contains("supernaturalbloodlines:" + n), "portrait for no boss: " + n));
    }

    @Test
    void theContrastTestsSilhouetteIsTheOneDrawn() {
        float[] c = net.ofatech.supernaturalbloodlines.shared.hub.kit.client.GuiEntities.SILHOUETTE;
        int argb = 0xFF000000 | Math.round(c[0] * 255) << 16 | Math.round(c[1] * 255) << 8 | Math.round(c[2] * 255);
        assertTrue(Math.abs((argb >> 16 & 0xFF) - (net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.BestiaryTiles.SILHOUETTE >> 16 & 0xFF)) <= 1
                && Math.abs((argb >> 8 & 0xFF) - (net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.BestiaryTiles.SILHOUETTE >> 8 & 0xFF)) <= 1
                && Math.abs((argb & 0xFF) - (net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.BestiaryTiles.SILHOUETTE & 0xFF)) <= 1,
                "BestiaryTiles.SILHOUETTE drifted from GuiEntities.SILHOUETTE: " + Integer.toHexString(argb));
    }

    @Test
    void everyLinkedEntryExists() {
        for (String id : GuideModel.LINKED) {
            assertTrue(id.startsWith("rule:") || Bestiary.byMember(id).isPresent(), "link on no entry: " + id);
        }
    }
}
