package net.ofatech.supernaturalbloodlines.gametest;

import net.minecraft.server.MinecraftServer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/**
 * A server stop and the start after it, posted on the real bus: every stop listener in the JVM runs, this mod's (BossBars, GroupIndex and the rest) and other
 * mods' too. The start event sets {@code BloodKeys.server} again (PackDuel and LegacyConfig also listen to it, but hold nothing a stop clears here); every
 * other stop-cleared state is rebuilt on next use. So any test that calls {@link #stopAndStart} must use {@link #BATCH}, so the stop cannot land in the
 * middle of an unrelated test.
 */
public final class ServerCycle {
    public static final String BATCH = "server_stop";

    private ServerCycle() {
    }

    public static void stopAndStart(MinecraftServer server) {
        NeoForge.EVENT_BUS.post(new ServerStoppedEvent(server));
        NeoForge.EVENT_BUS.post(new ServerStartingEvent(server));
    }
}
