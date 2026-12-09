package net.ofatech.supernaturalbloodlines.parts.hud.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.settings.KeyModifier;
import org.junit.jupiter.api.Test;

class KeyCoverTest {
    @Test
    void onlySelectedBindingsAreClearedEvenWhenTheyShareAKey() {
        var key = InputConstants.Type.KEYSYM.getOrCreate(71);
        var covered = new KeyMapping("test.cover.selected", key.getValue(), "test.category");
        var unrelated = new KeyMapping("test.cover.unrelated", key.getValue(), "test.category");
        covered.setKeyModifierAndCode(KeyModifier.ALT, key);
        unrelated.setKeyModifierAndCode(KeyModifier.CONTROL, key);
        var mappings = new KeyMapping[] {covered, unrelated};

        KeyCover.unbind(mappings, List.of(covered.getName(), "test.cover.absent"));
        KeyCover.unbind(mappings, List.of());

        assertTrue(covered.isUnbound());
        assertEquals(KeyModifier.NONE, covered.getKeyModifier());
        assertEquals(key, unrelated.getKey());
        assertEquals(KeyModifier.CONTROL, unrelated.getKeyModifier());
    }
}
