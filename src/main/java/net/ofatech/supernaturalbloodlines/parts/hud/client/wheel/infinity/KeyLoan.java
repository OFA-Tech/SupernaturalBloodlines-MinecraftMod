package net.ofatech.supernaturalbloodlines.parts.hud.client.wheel.infinity;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.jetbrains.annotations.Nullable;

/**
 * Lends one key mapping another key for a while and gives its own back. Infinity's wheel reads its own wheel key to know when the key that opened it is released;
 * opened from ours, the key it reads is ours for as long as it is open. {@code setKey} leaves the game's key map alone, so the lent key still reaches only its owner.
 */
final class KeyLoan {
    @Nullable
    private KeyMapping mapping;
    @Nullable
    private InputConstants.Key original;

    void lend(KeyMapping m, InputConstants.Key key) {
        giveBack();
        mapping = m;
        original = m.getKey();
        m.setKey(key);
    }

    void giveBack() {
        if (mapping != null && original != null) {
            mapping.setKey(original);
        }
        mapping = null;
        original = null;
    }

    boolean lent() {
        return mapping != null;
    }
}
