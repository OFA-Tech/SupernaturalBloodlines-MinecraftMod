package net.ofatech.supernaturalbloodlines.core.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.OptionalInt;
import net.ofatech.supernaturalbloodlines.core.hud.TabSlot.Box;
import org.junit.jupiter.api.Test;

/** Compat wave 3, I26 (R729): the hub's tab in Tensura's menu goes where nothing else is, whatever an addon mixed into the same column. */
class TabSlotTest {
    private static final int X = 300;
    private static final int W = 21;
    private static final int H = 24;
    private static final int STEP = 26;

    @Test
    void withNothingElseItGoesOneStepBelowTheLowestTab() {
        assertEquals(OptionalInt.of(100 + STEP), TabSlot.nextY(X, W, H, STEP, 100, List.of(), 240));
    }

    @Test
    void aWidgetOfAnotherModInTheColumnPushesItBelowThatWidget() {
        Box addon = new Box(X, 100 + STEP, 20, 20);
        OptionalInt y = TabSlot.nextY(X, W, H, STEP, 100, List.of(addon), 240);
        assertEquals(addon.y() + addon.h() + 2, y.getAsInt());
    }

    @Test
    void severalStackedWidgetsAreAllCleared() {
        List<Box> addons = List.of(new Box(X - 4, 126, 20, 20), new Box(X, 148, 20, 20));
        int y = TabSlot.nextY(X, W, H, STEP, 100, addons, 400).getAsInt();
        assertTrue(addons.stream().noneMatch(b -> b.overlaps(X, y, W, H)), "the tab at " + y + " still overlaps a widget");
    }

    @Test
    void aWidgetBesideTheColumnIsIgnored() {
        assertEquals(OptionalInt.of(100 + STEP), TabSlot.nextY(X, W, H, STEP, 100, List.of(new Box(X + W + 5, 126, 40, 20), new Box(X - 60, 126, 40, 20)), 240));
    }

    @Test
    void withNoRoomLeftThereIsNoTab() {
        assertTrue(TabSlot.nextY(X, W, H, STEP, 100, List.of(new Box(X, 126, 20, 60)), 200).isEmpty());
    }
}
