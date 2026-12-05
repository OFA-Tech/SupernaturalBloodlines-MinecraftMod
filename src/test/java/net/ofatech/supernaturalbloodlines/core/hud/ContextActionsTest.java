package net.ofatech.supernaturalbloodlines.core.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.ofatech.supernaturalbloodlines.core.hud.ContextActions.Ctx;
import net.ofatech.supernaturalbloodlines.core.hud.ContextActions.Id;
import org.junit.jupiter.api.Test;

class ContextActionsTest {
    private static final Ctx NOTHING = new Ctx(true, false, false, false, false);

    @Test
    void noCrossbowNoArrowEntry() {
        assertFalse(ContextActions.entries(new Ctx(true, true, false, false, false)).contains(Id.ARROW_TYPE));
    }

    @Test
    void aCrossbowInEitherHandOffersIt() {
        assertTrue(ContextActions.entries(new Ctx(true, true, true, false, false)).contains(Id.ARROW_TYPE));
    }

    @Test
    void anUninstalledModOffersNothing() {
        assertEquals(List.of(), ContextActions.entries(new Ctx(true, false, true, false, false)));
    }

    @Test
    void tensuraOffersNamingAndOneDodgeEntry() {
        List<Id> ids = ContextActions.entries(new Ctx(true, false, false, true, false));
        assertEquals(List.of(Id.NAMING, Id.DODGE), ids);
    }

    @Test
    void greatSageOffersVoiceAndPanic() {
        assertEquals(List.of(Id.SAGE_VOICE, Id.SAGE_PANIC), ContextActions.entries(new Ctx(true, false, false, false, true)));
    }

    @Test
    void theSettingOffRemovesAllOfThem() {
        assertEquals(List.of(), ContextActions.entries(new Ctx(false, true, true, true, true)));
    }

    @Test
    void eachEntryOnce() {
        List<Id> all = ContextActions.entries(new Ctx(true, true, true, true, true));
        assertEquals(all.size(), new HashSet<>(all).size());
    }

    @Test
    void everyEntryNamesTheKeyItReplacesAndThatKeyIsInTheKeyPlan() {
        Set<String> plan = new HashSet<>(KeyPlan.CONTEXT);
        for (Id id : Id.values()) {
            assertTrue(plan.contains(id.keyId()), id + " replaces " + id.keyId() + ", which the key plan does not list");
        }
    }

    @Test
    void noContextEntryIsSlottable() {
        assertEquals(net.ofatech.supernaturalbloodlines.core.wheel.WheelRules.SlotTarget.NONE,
                net.ofatech.supernaturalbloodlines.core.wheel.WheelRules.slotTarget(net.ofatech.supernaturalbloodlines.core.wheel.PowerSource.CONTEXT, true));
    }

    @Test
    void theEntriesNeedNoContextToBeAKnownList() {
        assertEquals(List.of(), ContextActions.entries(NOTHING));
    }
}
