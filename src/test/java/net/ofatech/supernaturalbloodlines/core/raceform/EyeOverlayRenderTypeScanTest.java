package net.ofatech.supernaturalbloodlines.core.raceform;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * The eyes and fangs we paint in the world lie on the very faces of the head (or the wolf model) they mark. With a shader pack on, Iris draws every opaque render
 * type of a frame in an order of its own, so an opaque overlay can go down before the skin and the skin then covers it: the owner's dark sclera and fangs were gone
 * while the glowing iris (the translucent "eyes" type, drawn after every opaque one) stayed. These draws must use a translucent type, as the face marks do.
 */
class EyeOverlayRenderTypeScanTest {
    private static Path body() {
        Path at = Path.of("").toAbsolutePath();
        while (at != null && !Files.isDirectory(at.resolve("src/main/java"))) {
            at = at.getParent();
        }
        return at.resolve("src/main/java/net/ofatech/supernaturalbloodlines/parts/raceforms/client/body");
    }

    @Test
    void theWorldEyeAndFangOverlaysAreNeverDrawnOpaque() throws IOException {
        List<String> bad = new ArrayList<>();
        for (String name : List.of("VampireHead.java", "WolfEyes.java")) {
            String src = Files.readString(body().resolve(name)).replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("(?m)//.*$", "");
            assertTrue(src.contains("RenderType."), name + " draws nothing: the path moved");
            if (src.matches("(?s).*RenderType\\.entityCutout(NoCull)?\\(.*")) {
                bad.add(name);
            }
        }
        assertTrue(bad.isEmpty(), "eye or fang overlays drawn with an opaque cut-out type (lost under Iris shaders): " + bad);
    }
}
