package net.ofatech.supernaturalbloodlines.core.skillmap;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OursLayoutTest {
    @Test
    void columnsByRungBlocksStackedAndCentred() {
        Map<String, Point> p = OursLayout.place(List.of(new OursLayout.Entry("a", 1, 0), new OursLayout.Entry("b", 2, 0), new OursLayout.Entry("c", 2, 0),
                new OursLayout.Entry("d", 1, 1)));
        assertEquals(1.0, p.get("b").x() - p.get("a").x(), 1e-9);
        assertEquals(1.0, p.get("c").y() - p.get("b").y(), 1e-9);
        assertTrue(p.get("d").y() > p.get("c").y() + 0.999);
        double sx = p.values().stream().mapToDouble(Point::x).sum() / p.size();
        assertTrue(Math.abs(sx) <= 1.0);
    }

    @Test
    void emptyIsEmpty() {
        assertTrue(OursLayout.place(List.of()).isEmpty());
    }
}
