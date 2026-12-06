package net.ofatech.supernaturalbloodlines.parts.supernatural;

import static org.junit.jupiter.api.Assertions.assertTrue;

import net.ofatech.supernaturalbloodlines.SourceTree;
import org.junit.jupiter.api.Test;

/**
 * Panel round-3 tester: Vampirism must be read only behind a ModList guard in two places that run without Vampirism.
 * Source scan, because Vampirism is not on the test runtime classpath (it cannot be loaded here).
 * Expected to FAIL on feature/repo-cleanup until fixed.
 */
final class PanelRound3VampirismGuardScanTest {
    private static final String TASK = "src/main/java/net/ofatech/supernaturalbloodlines/parts/supernatural/task/Detectors.java";
    private static final String OPENERS = "src/main/java/net/ofatech/supernaturalbloodlines/parts/hud/client/OtherModsOpeners.java";
    private static final String HUB = "src/main/java/net/ofatech/supernaturalbloodlines/parts/supernatural/client/hub/HubClient.java";

    @Test
    void detectorsOnDeathReadsVampirismOnlyBehindTheModGuard() {
        String src = SourceTree.read(TASK);
        int method = src.indexOf("private static void onDeath(LivingDeathEvent e)");
        int end = src.indexOf("\n    }\n", method);
        String body = src.substring(method, end);
        int guard = body.indexOf("isLoaded(\"vampirism\")");
        int read = body.indexOf("VampirismAPI.");
        assertTrue(method >= 0 && read >= 0 && guard >= 0 && guard < read,
                "Detectors.onDeath reads VampirismAPI without a ModList.isLoaded(\"vampirism\") guard inside the method; "
                        + "it is registered unconditionally, so every player kill throws without Vampirism");
    }

    @Test
    void theVampirismBadgesAreInstalledOnlyBehindTheModGuard() {
        String src = SourceTree.read(OPENERS);
        int guard = src.indexOf("isLoaded(\"vampirism\")");
        int skills = src.indexOf("\"vampirism_skills\"");
        int tree = src.indexOf("\"vampirism_tree\"");
        assertTrue(guard >= 0 && guard < skills && guard < tree,
                "OtherModsOpeners installs a Vampirism badge before its isLoaded(\"vampirism\") guard; the badge reaches Vampirism's classes every frame");
        assertTrue(!SourceTree.read(HUB).contains("VampirismAPI"), "HubClient reads Vampirism again: its skill tree opens from the Other mods page only");
    }
}
