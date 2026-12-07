package net.ofatech.supernaturalbloodlines.parts.species.phoenix;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class PhoenixWayTest {
    private static final Vec3 O = Vec3.ZERO;

    @Test
    void theWayFollowsMinecraftsCompass() {
        assertEquals("south", PhoenixTracking.way(O, new Vec3(0, 0, 10)));
        assertEquals("north", PhoenixTracking.way(O, new Vec3(0, 0, -10)));
        assertEquals("east", PhoenixTracking.way(O, new Vec3(10, 0, 0)));
        assertEquals("west", PhoenixTracking.way(O, new Vec3(-10, 0, 0)));
        assertEquals("south_east", PhoenixTracking.way(O, new Vec3(10, 0, 10)));
        assertEquals("north_west", PhoenixTracking.way(O, new Vec3(-10, 0, -10)));
        assertEquals("north_east", PhoenixTracking.way(O, new Vec3(10, 0, -10)));
        assertEquals("south_west", PhoenixTracking.way(O, new Vec3(-10, 0, 10)));
    }
}
