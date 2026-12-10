package net.ofatech.supernaturalbloodlines.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.ofatech.supernaturalbloodlines.SourceTree;
import org.junit.jupiter.api.Test;

/**
 * A screen drawn last in the frame (the wheel, the hub) that leaves blending on carries it into the next frame's world pass, and Iris shader packs then draw
 * the world washed out. Every file that turns blending on must turn it off again, as vanilla's own GUI code does.
 */
class BlendRestoredScanTest {
    @Test
    void everyEnableBlendIsPairedWithDisableBlend() {
        List<String> unpaired = SourceTree.javaFiles("main").stream().filter(f -> {
            String src = SourceTree.read(f);
            return count(src, "enableBlend()") > count(src, "disableBlend()");
        }).toList();
        assertEquals(List.of(), unpaired);
    }

    private static int count(String s, String needle) {
        int n = 0;
        for (int i = s.indexOf(needle); i >= 0; i = s.indexOf(needle, i + 1)) {
            n++;
        }
        return n;
    }
}
