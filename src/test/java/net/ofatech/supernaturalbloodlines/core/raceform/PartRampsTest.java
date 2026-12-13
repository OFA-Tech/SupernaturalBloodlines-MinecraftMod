package net.ofatech.supernaturalbloodlines.core.raceform;

import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PartRampsTest {
    @Test void lookupMatchesRaceFormEncoding() {
        int[] lookup = PartRamps.lookup(List.of("ffffff 808080", "123456"));
        assertEquals(256, lookup.length);
        assertEquals(0xffffff, lookup[252]);
        assertEquals(0x808080, lookup[204]);
        assertEquals(0x123456, lookup[251]);
        assertEquals(0x80123456, PartRamps.decode(0x80fbfbfb, lookup));
        assertEquals(0xff1122fb, PartRamps.decode(0xff1122fb, lookup));
    }
}
