package net.ofatech.supernaturalbloodlines.core.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class ModePipsTest {
    private static final HudLayout.Box SLOT = new HudLayout.Box(100, 50, HudLayout.SLOT, HudLayout.SLOT);

    @Test
    void oneSquarePerModeAndOnlyTheCurrentOneIsLit() {
        List<ModePips.Pip> pips = ModePips.layout(SLOT, ModeList.of(List.of("a", "b", "c", "d", "e"), 3));
        assertEquals(5, pips.size());
        for (int i = 0; i < pips.size(); i++) {
            assertEquals(i == 3, pips.get(i).current(), "pip " + i);
        }
    }

    @Test
    void thePipsStayInsideTheIconWidthAndDoNotOverlap() {
        for (int n = 2; n <= 12; n++) {
            List<String> names = new java.util.ArrayList<>();
            for (int i = 0; i < n; i++) {
                names.add("m" + i);
            }
            List<ModePips.Pip> pips = ModePips.layout(SLOT, ModeList.of(names, 0));
            assertEquals(n, pips.size());
            int last = Integer.MIN_VALUE;
            for (ModePips.Pip p : pips) {
                assertTrue(p.x() >= SLOT.x() + 3 && p.x() + p.w() <= SLOT.x() + 19, n + " modes: pip at " + p.x() + " wide " + p.w());
                assertTrue(p.x() >= last, "overlap with " + n + " modes");
                assertTrue(p.w() >= 1 && p.h() >= 1);
                last = p.x() + p.w();
            }
        }
    }

    @Test
    void theRowIsCentredOnTheSlot() {
        List<ModePips.Pip> pips = ModePips.layout(SLOT, ModeList.of(List.of("a", "b", "c"), 0));
        int left = pips.get(0).x() - SLOT.x();
        int right = SLOT.x() + SLOT.w() - (pips.get(2).x() + pips.get(2).w());
        assertTrue(Math.abs(left - right) <= 1, left + " vs " + right);
    }

    @Test
    void aSlotWithoutModesHasNoPips() {
        assertTrue(ModePips.layout(SLOT, null).isEmpty());
    }

    @Test
    void moreModesThanRoomShowTheFirstOnesAndKeepTheCurrentVisible() {
        List<String> names = new java.util.ArrayList<>();
        for (int i = 0; i < 40; i++) {
            names.add("m" + i);
        }
        List<ModePips.Pip> pips = ModePips.layout(SLOT, ModeList.of(names, 37));
        assertTrue(pips.size() <= 16);
        assertEquals(1, pips.stream().filter(ModePips.Pip::current).count(), "the current mode must still be lit");
    }
}
