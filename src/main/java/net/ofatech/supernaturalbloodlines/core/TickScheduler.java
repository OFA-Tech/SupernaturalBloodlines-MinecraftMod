package net.ofatech.supernaturalbloodlines.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.server.MinecraftServer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Consolidated tick dispatch: one {@code ServerTickEvent.Post} listener that fans out to registered tasks
 * based on their period. Tasks are grouped by period and executed in registration order within each bucket.
 */
public final class TickScheduler {
    private static final Map<Integer, List<Runnable>> TASKS_BY_PERIOD = new TreeMap<>();
    private static long lastTickCount = -1;

    private TickScheduler() {}

    /** Registers a task to run every {@code period} ticks. Tasks with the same period execute in registration order. */
    public static void register(int period, Runnable task) {
        TASKS_BY_PERIOD.computeIfAbsent(period, k -> new ArrayList<>()).add(task);
    }

    /** Starts the single server-tick listener. Call once during mod initialization. */
    public static void start() {
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            MinecraftServer server = e.getServer();
            long tickCount = server.getTickCount();
            if (tickCount == lastTickCount) {
                return; // safety: skip duplicate calls within the same tick
            }
            lastTickCount = tickCount;
            for (Map.Entry<Integer, List<Runnable>> entry : TASKS_BY_PERIOD.entrySet()) {
                int period = entry.getKey();
                if (tickCount % period == 0) {
                    for (Runnable task : entry.getValue()) {
                        task.run();
                    }
                }
            }
        });
    }
}