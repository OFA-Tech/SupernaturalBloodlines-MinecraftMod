package net.ofatech.supernaturalbloodlines.parts.supernatural;

import static org.junit.jupiter.api.Assertions.assertTrue;

import net.ofatech.supernaturalbloodlines.SourceTree;
import org.junit.jupiter.api.Test;

/**
 * Panel round-2 tester: the three Vampirism guards from commit 54a3d58b must stay in place.
 * Source scan, because Vampirism is not on the test runtime classpath (it cannot be loaded here).
 */
final class PanelRound2VampirismGuardTest {
    private static final String BASE = "src/main/java/net/ofatech/supernaturalbloodlines/parts/supernatural/";

    @Test
    void migrationReadsVampirismOnlyBehindTheModGuard() {
        String src = SourceTree.read(BASE + "Migration.java");
        int guard = src.indexOf("ModList.get().isLoaded(\"vampirism\")");
        int read = src.indexOf("VampirismAPI.factionPlayerHandler");
        assertTrue(guard >= 0 && read > guard,
                "Migration reads Vampirism before the ModList.isLoaded(\"vampirism\") guard");
    }

    @Test
    void hubLevelsReadsVampirismOnlyBehindTheModGuard() {
        String src = SourceTree.read(BASE + "client/hub/HubView.java");
        int method = src.indexOf("static Map<String, Integer> levels(Player p)");
        int guard = src.indexOf("isLoaded(\"vampirism\")", method);
        int read = src.indexOf("VampirismAPI.factionPlayerHandler", method);
        assertTrue(method >= 0 && guard > method && read > guard,
                "HubView.levels() reads Vampirism before the ModList.isLoaded(\"vampirism\") guard");
    }
}
