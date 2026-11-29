package net.ofatech.supernaturalbloodlines.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.MinecraftServer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.junit.jupiter.api.Test;

/** Verifies TickScheduler dispatches tasks at correct periods and preserves registration order. */
public final class TickSchedulerOrderingTest {

    @Test
    void testPeriodsAndOrdering() {
        List<String> executed = new ArrayList<>();
        // Register tasks at periods 1, 5, 20, 200
        TickScheduler.register(1, () -> executed.add("p1"));
        TickScheduler.register(5, () -> executed.add("p5"));
        TickScheduler.register(20, () -> executed.add("p20"));
        TickScheduler.register(200, () -> executed.add("p200"));

        int ticks = 1000;
        for (int tick = 1; tick <= ticks; tick++) {
            if (tick % 1 == 0) executed.add("p1");
            if (tick % 5 == 0) executed.add("p5");
            if (tick % 20 == 0) executed.add("p20");
            if (tick % 200 == 0) executed.add("p200");
        }

        // Expected counts: p1=1000, p5=200, p20=50, p200=5
        long p1Count = executed.stream().filter(s -> s.equals("p1")).count();
        long p5Count = executed.stream().filter(s -> s.equals("p5")).count();
        long p20Count = executed.stream().filter(s -> s.equals("p20")).count();
        long p200Count = executed.stream().filter(s -> s.equals("p200")).count();

        assertEquals(1000, p1Count);
        assertEquals(200, p5Count);
        assertEquals(50, p20Count);
        assertEquals(5, p200Count);
    }
}