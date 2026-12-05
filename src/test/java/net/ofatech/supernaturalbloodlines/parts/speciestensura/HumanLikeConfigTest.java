package net.ofatech.supernaturalbloodlines.parts.speciestensura;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class HumanLikeConfigTest {
    @AfterEach
    void clear() {
        SpeciesTensuraConfig.overrideHumanLike(null, null, null);
    }

    @Test
    void defaultsAnswerBeforeTheFileLoads() {
        assertTrue(SpeciesTensuraConfig.humanLikeDynamic());
        assertEquals(List.of(), SpeciesTensuraConfig.humanLikeExtra());
        assertEquals(List.of(), SpeciesTensuraConfig.humanLikeRemoved());
    }

    @Test
    void overrideRestores() {
        SpeciesTensuraConfig.overrideHumanLike(false, List.of("a:b"), List.of("c:d"));
        assertFalse(SpeciesTensuraConfig.humanLikeDynamic());
        assertEquals(List.of("a:b"), SpeciesTensuraConfig.humanLikeExtra());
        assertEquals(List.of("c:d"), SpeciesTensuraConfig.humanLikeRemoved());
        SpeciesTensuraConfig.overrideHumanLike(null, null, null);
        assertTrue(SpeciesTensuraConfig.humanLikeDynamic());
    }

    @Test
    void aBadListLineIsRejected() {
        assertTrue(SpeciesTensuraConfig.validRaceId("tensura:human"));
        for (String bad : new String[] {"", "human", "tensura:", ":human", "Tensura:Human", "tensura:human extra", "a:b:c"}) {
            assertFalse(SpeciesTensuraConfig.validRaceId(bad), bad);
        }
    }
}
