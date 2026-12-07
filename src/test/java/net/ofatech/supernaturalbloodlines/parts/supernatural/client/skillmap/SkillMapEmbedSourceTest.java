package net.ofatech.supernaturalbloodlines.parts.supernatural.client.skillmap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import net.ofatech.supernaturalbloodlines.SourceTree;
import org.junit.jupiter.api.Test;

/**
 * The hub's Skills page embeds the map (R532): the tab row is drawn in every theme (the Blood Moon and Tensura once drew none, so Slots and Mastery could not be reached),
 * one renderer serves the full screen and the page, and the white blob (a placeholder medallion texture drawn at the middle of the map) is gone. The theme layouts need a
 * client, so these read the sources.
 */
class SkillMapEmbedSourceTest {
    private static final String HUB = "src/main/java/net/ofatech/supernaturalbloodlines/parts/supernatural/client/hub/";
    private static final String MAP = "src/main/java/net/ofatech/supernaturalbloodlines/parts/supernatural/client/skillmap/";

    private static String between(String src, String from, String to) {
        int a = src.indexOf(from);
        assertTrue(a >= 0, "missing " + from);
        int b = src.indexOf(to, a);
        return src.substring(a, b < 0 ? src.length() : b);
    }

    @Test
    void everyThemesSkillsPageDrawsTheTabRowOnTheMapAndOnTheOtherTabs() {
        String page = SourceTree.read(HUB + "page/BookSkillsPage.java");
        String render = between(page, "public void render(", "public boolean keyPressed");
        String moonBranch = between(render, "if (moon) {", "Rect r = f.region(BookKit.MAIN)");
        String bookBranch = render.substring(render.indexOf("Rect r = f.region(BookKit.MAIN)"));
        assertTrue(moonBranch.contains("legacy.tabs("), "the Blood Moon and Tensura pages draw the tab row over the map");
        assertTrue(bookBranch.contains("legacy.tabs("), "the Grimoire's left page draws the tab row");
        assertTrue(render.contains("legacy.render(f)"), "the other tabs draw through the shared page, which draws the row too");
        String shared = SourceTree.read(HUB + "page/SkillsPage.java").replace("\r\n", "\n");
        assertTrue(shared.contains("int y = f.begin(HubLayout.MAIN);\n        y = tabs(f, r, y);"), "the shared page draws its row before the tab's own content");
        assertTrue(shared.contains("BookKit.pillRow("), "the pill themes draw the row as pills");
    }

    @Test
    void theThreeThemesUseTheEmbeddedPage() {
        assertTrue(SourceTree.read(HUB + "theme/GrimoireTheme.java").contains("new BookSkillsPage()"));
        assertTrue(SourceTree.read(HUB + "theme/BloodMoonTheme.java").contains("new BookSkillsPage(true)"));
        assertTrue(SourceTree.read("src/main/java/net/ofatech/supernaturalbloodlines/parts/supernaturaltensura/client/TensuraHubTheme.java").contains("new BookSkillsPage(true)"));
    }

    @Test
    void theFullScreenAndThePageShareOneRenderer() throws IOException {
        String screen = SourceTree.read(MAP + "SkillMapScreen.java");
        String embedded = SourceTree.read(MAP + "EmbeddedMap.java");
        assertTrue(screen.contains("new MapView("), "the full screen draws with MapView");
        assertTrue(embedded.contains("new MapView("), "the page draws with MapView");
        long drawers = 0;
        try (Stream<Path> s = Files.walk(SourceTree.root().resolve(MAP))) {
            for (Path p : s.filter(x -> x.toString().endsWith(".java")).toList()) {
                String src = Files.readString(p);
                if (src.contains("private void node(GuiGraphics") || src.contains("void drawNode(")) {
                    drawers++;
                }
            }
        }
        assertEquals(1, drawers, "exactly one file draws the nodes");
        assertFalse(java.nio.file.Files.exists(SourceTree.root().resolve(MAP + "MapCanvas.java")), "the old canvas is gone");
    }

    @Test
    void thePlaceholderPicturesThatDrewTheWhiteBlobAreGone() throws IOException {
        assertFalse(Files.exists(SourceTree.root().resolve("src/main/resources/assets/supernaturalbloodlines/textures/gui/skillmap")), "the white placeholder textures are removed");
        try (Stream<Path> s = Files.walk(SourceTree.root().resolve(MAP))) {
            for (Path p : s.filter(x -> x.toString().endsWith(".java")).toList()) {
                String src = Files.readString(p).toLowerCase();
                assertFalse(src.contains("medallion") || src.contains("textures/gui/skillmap"), p + " still draws a placeholder texture");
            }
        }
    }

    @Test
    void theRedirectOpensTheHubOnItsSkillsPage() {
        assertTrue(SourceTree.read(MAP + "SkillMapRedirect.java").contains("HubClient.skillsScreen()"));
        String client = SourceTree.read(HUB + "HubClient.java");
        assertTrue(between(client, "static void openOurSkills()", "public static Screen skillsScreen").contains("skillsScreen()"));
        assertTrue(client.contains("new HubScreen(HubPage.SKILLS)"));
    }
}
