package net.ofatech.supernaturalbloodlines.parts.supernatural.client.studio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.ofatech.supernaturalbloodlines.SourceTree;
import org.junit.jupiter.api.Test;

/**
 * The menu blur is client-only and cannot run here, so the cause is guarded in the source. Minecraft 1.21's {@code Screen.render} calls {@code renderBackground}
 * itself, first thing, and that blurs everything drawn so far. A screen that also calls it from its own {@code render} (after it drew its panels, or after its
 * preview) blurs its own UI. Our screens never call it: they override it (to a flat dim or nothing) and let the base class call it once.
 */
class ScreenBlurSourceTest {
    private static final Path ROOT = SourceTree.root().resolve("src/main/java");

    private static List<String> callsToRenderBackground() throws IOException {
        List<String> out = new ArrayList<>();
        try (Stream<Path> files = Files.walk(ROOT)) {
            for (Path p : files.filter(f -> f.toString().endsWith(".java")).toList()) {
                List<String> lines = Files.readAllLines(p);
                for (int i = 0; i < lines.size(); i++) {
                    String line = lines.get(i).strip();
                    boolean mentions = line.contains("renderBackground(") || line.contains("renderBlurredBackground(");
                    boolean declares = line.startsWith("public void renderBackground(") || line.startsWith("protected void renderBackground(");
                    boolean overridesUp = line.startsWith("super.renderBackground(") && i > 0;
                    if (mentions && !declares && !overridesUp && !line.startsWith("//") && !line.startsWith("*") && !line.startsWith("/**")) {
                        out.add(ROOT.relativize(p) + ":" + (i + 1) + " " + line);
                    }
                }
            }
        }
        return out;
    }

    @Test
    void noScreenOfOursCallsTheBackgroundFromItsOwnRender() throws IOException {
        assertEquals(List.of(), callsToRenderBackground(), "Screen.render already draws (and blurs) the background once; a second call blurs the panels drawn before it");
    }

    @Test
    void theStudioDimsFlatAndLeavesTheBaseClassCallBlank() throws IOException {
        String src = Files.readString(ROOT.resolve("net/ofatech/supernaturalbloodlines/parts/supernatural/client/studio/AppearanceStudioScreen.java")).replace("\r\n", "\n");
        assertTrue(src.contains("public void renderBackground(GuiGraphics g, int mx, int my, float partial) {\n    }"), "the Studio's renderBackground must draw nothing (the base class calls it)");
        assertTrue(src.contains("renderTransparentBackground(g);"), "the Studio draws one flat dim of its own, with no blur");
    }
}
