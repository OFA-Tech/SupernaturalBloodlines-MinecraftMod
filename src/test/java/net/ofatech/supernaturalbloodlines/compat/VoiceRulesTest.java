package net.ofatech.supernaturalbloodlines.compat;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.ofatech.supernaturalbloodlines.compat.voicechat.VoiceRules;
import org.junit.jupiter.api.Test;

/** Compat wave 3, I10 (R721): who the voice chat must not carry. */
class VoiceRulesTest {
    @Test
    void aDownedPlayerIsSilent() {
        assertTrue(VoiceRules.silent(true, false), "snapped, dying for the turning, or downed");
    }

    @Test
    void aDesiccatedPlayerIsSilent() {
        assertTrue(VoiceRules.silent(false, true));
    }

    @Test
    void everyoneElseSpeaksInAnyForm() {
        assertFalse(VoiceRules.silent(false, false), "a creature form or a mimic form speaks (lead's pick: allowed)");
    }
}
