package net.ofatech.supernaturalbloodlines.gametest;

import net.minecraft.gametest.framework.GameTestHelper;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;

/** For a GameTest that needs the blocks, items, effects, rites or rules of a part: with one of them off there is nothing to test, and the test passes without running. */
public final class PartGate {
    private PartGate() {
    }

    /** True (after passing the test) when any of the parts, by config key, is off: the caller returns at once. */
    public static boolean skipUnlessOn(GameTestHelper helper, String... parts) {
        for (String part : parts) {
            if (!EnabledParts.isEnabled(part)) {
                helper.succeed();
                return true;
            }
        }
        return false;
    }
}
