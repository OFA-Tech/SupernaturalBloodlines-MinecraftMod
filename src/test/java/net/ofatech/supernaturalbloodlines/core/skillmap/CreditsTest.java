package net.ofatech.supernaturalbloodlines.core.skillmap;

import java.util.EnumMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CreditsTest {
    @Test
    void listsKindsInOrderAndKeepsZero() {
        Map<PointKind, Integer> m = new EnumMap<>(PointKind.class);
        m.put(PointKind.SUPERNATURAL, 2);
        m.put(PointKind.WEREWOLF, 5);
        m.put(PointKind.VAMPIRE, 3);
        assertEquals("Vampire 3 · Werewolf 5 · Supernatural 2", Credits.line(m, k -> switch (k) {
            case VAMPIRE -> "Vampire";
            case HUNTER -> "Hunter";
            case WEREWOLF -> "Werewolf";
            case SUPERNATURAL -> "Supernatural";
        }));
        m.put(PointKind.WEREWOLF, 0);
        assertEquals("Vampire 3 · Werewolf 0 · Supernatural 2", Credits.line(m, k -> k.name().charAt(0) + k.name().substring(1).toLowerCase()));
    }

    @Test
    void anEmptyMapGivesAnEmptyLine() {
        assertEquals("", Credits.line(new EnumMap<>(PointKind.class), PointKind::name));
    }
}
