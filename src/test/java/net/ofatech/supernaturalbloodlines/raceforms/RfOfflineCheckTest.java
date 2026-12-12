package net.ofatech.supernaturalbloodlines.raceforms;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;
import net.ofatech.supernaturalbloodlines.SourceTree;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

/** The committed piece art is what tools/art/blockbench/rf_offline.js makes from the specs (it is skipped where node is not installed). */
class RfOfflineCheckTest {
    @Test
    void committedPiecesMatchTheirSpecs() throws Exception {
        Process p;
        try {
            p = new ProcessBuilder("node", "tools/art/blockbench/rf_offline.js", "--check").directory(SourceTree.root().toFile()).redirectErrorStream(true).start();
        } catch (java.io.IOException noNode) {
            Assumptions.assumeTrue(false, "node is not installed");
            return;
        }
        String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertEquals(true, p.waitFor(120, TimeUnit.SECONDS), "rf_offline.js --check timed out");
        assertEquals(0, p.exitValue(), "a committed piece differs from its spec (run rf_offline.js on it):\n" + out);
    }
}
