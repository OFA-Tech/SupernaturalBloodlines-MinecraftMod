package net.ofatech.supernaturalbloodlines.core.group.circle;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.UUID;
import net.ofatech.supernaturalbloodlines.core.group.circle.CircleNpcs.Owned;
import org.junit.jupiter.api.Test;

class CircleNpcsTest {
    private static final UUID A = new UUID(1, 1);
    private static final UUID B = new UUID(1, 2);

    private static Owned o(UUID owner, long npc, double d) {
        return new Owned(owner, new UUID(2, npc), d);
    }

    @Test
    void aSoloCastCountsNoSubordinate() {
        assertEquals(0, CircleNpcs.count(1, 4, List.of(o(A, 1, 1))));
    }

    @Test
    void twoPlayersAndTheirSubordinatesCountUpToTheCapEach() {
        List<Owned> list = List.of(o(A, 1, 1), o(A, 2, 2), o(A, 3, 3), o(B, 4, 1));
        assertEquals(2, CircleNpcs.count(2, 1, list));
        assertEquals(3, CircleNpcs.count(2, 2, list));
        assertEquals(4, CircleNpcs.count(2, 4, list));
    }

    @Test
    void capZeroIsOff() {
        assertEquals(0, CircleNpcs.count(3, 0, List.of(o(A, 1, 1))));
    }

    @Test
    void theNearestIsCountedFirstAndTiesGoByUuid() {
        assertEquals(List.of(new UUID(2, 5)), CircleNpcs.pick(2, 1, List.of(o(A, 9, 4), o(A, 5, 1))));
        assertEquals(List.of(new UUID(2, 3)), CircleNpcs.pick(2, 1, List.of(o(A, 7, 2), o(A, 3, 2))));
    }

    @Test
    void effectiveSizeIsPayersPlusSubordinatesAndThePotencyAndTierReadIt() {
        assertEquals(4, 2 + CircleNpcs.count(2, 1, List.of(o(A, 1, 1), o(B, 2, 1), o(A, 3, 2))));
        assertEquals(1.0, Potency.of(1, 2.0, 0.5) <= 1.0 ? 1.0 : 0.0);
        assertEquals(true, Potency.of(4, 2.0, 0.5) > Potency.of(2, 2.0, 0.5));
        assertEquals(true, Tiers.of(7, 3, 7, 13) > Tiers.of(4, 3, 7, 13));
    }
}