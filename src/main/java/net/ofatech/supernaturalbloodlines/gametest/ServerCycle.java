package net.ofatech.supernaturalbloodlines.gametest;

import net.minecraft.server.MinecraftServer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/**
 * A server stop and the start after it, posted on the real bus. The stop listeners clear the process-wide state and null a few handles that only the
 * start event sets again, so the start follows at once and a test that stops the server needs a batch of its own.
 */
public final class ServerCycle {
    private ServerCycle() {
    }

    public static void stopAndStart(MinecraftServer server) {
        NeoForge.EVENT_BUS.post(new ServerStoppedEvent(server));
        NeoForge.EVENT_BUS.post(new ServerStartingEvent(server));
    }
}
