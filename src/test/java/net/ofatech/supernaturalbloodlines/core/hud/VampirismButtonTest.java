package net.ofatech.supernaturalbloodlines.core.hud;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.ofatech.supernaturalbloodlines.SourceTree;
import org.junit.jupiter.api.Test;

class VampirismButtonTest {
    @Test
    void hiddenWhileTheHubCanOpen() {
        assertTrue(VampirismButtonRule.hide(true, true, true));
    }

    @Test
    void backWhenTheHubCannotOpen() {
        assertFalse(VampirismButtonRule.hide(false, true, true));
    }

    @Test
    void backWhenTheSettingIsOff() {
        assertFalse(VampirismButtonRule.hide(true, false, true));
    }

    @Test
    void aFailedReflectionLeavesTheButton() {
        assertFalse(VampirismButtonRule.hide(true, true, false));
    }

    @Test
    void theValueIsRestoredAndNeverSavedByUs() {
        String source = SourceTree.read("src/main/java/net/ofatech/supernaturalbloodlines/parts/hud/client/VampirismButton.java");
        assertTrue(source.contains("addShutdownHook"), "the original value must come back when the game closes");
        assertFalse(source.contains(".save(") || source.contains("FileConfig"), "the config file is never written by us");
    }
}
