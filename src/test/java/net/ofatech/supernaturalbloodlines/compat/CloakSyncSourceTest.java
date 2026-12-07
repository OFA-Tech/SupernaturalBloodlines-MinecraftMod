package net.ofatech.supernaturalbloodlines.compat;

import static org.junit.jupiter.api.Assertions.assertTrue;

import net.ofatech.supernaturalbloodlines.SourceTree;
import net.ofatech.supernaturalbloodlines.gating.GatingScan;
import org.junit.jupiter.api.Test;

/** A radar hides a cloaked player only if the client knows the cloak: the attachment is synced to the clients that track the player (a long, no secret). */
class CloakSyncSourceTest {
    @Test
    void theCloakTimeIsSyncedToTrackingClients() {
        String source = SourceTree.read(GatingScan.ROOT + "core/attachment/ModAttachments.java");
        int at = source.indexOf("\"cloak_until\"");
        assertTrue(at > 0, "the cloak attachment moved");
        String registration = source.substring(at, source.indexOf(";", at));
        assertTrue(registration.contains(".sync(") && registration.contains("VAR_LONG"), "CLOAK_UNTIL is not synced: " + registration);
    }
}
