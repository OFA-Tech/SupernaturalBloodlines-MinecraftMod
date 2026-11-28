package net.ofatech.supernaturalbloodlines.parts.bosses;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The boss transformation animations default to on, and can be toggled off for Reduce Motion. */
class BossTransformConfigTest {
    @Test
    void transformAnimationsDefaultToOn() {
        assertTrue(BossesConfig.bossTransformAnimations());
    }

    @Test
    void anOverrideCanDisableTransformAnimations() {
        BossesConfig.override("boss_transform_animations", false);
        assertFalse(BossesConfig.bossTransformAnimations());
        BossesConfig.override("boss_transform_animations", null);
        assertTrue(BossesConfig.bossTransformAnimations());
    }
}