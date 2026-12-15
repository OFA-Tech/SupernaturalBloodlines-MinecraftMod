package net.ofatech.supernaturalbloodlines.core.network;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * The version of the required payloads is what keeps a client of another build out: NeoForge refuses it at login with the version mismatch screen. The game's
 * entity data ids are positional, so a client that is given an id it does not have reads past its table and is kicked with an error nobody can read. Whoever
 * changes an entity's synced data or the wire format of a required attachment bumps {@link ModNetwork#PROTOCOL} and this pin.
 */
class ModNetworkProtocolTest {
    @Test
    void theVersionIncludesTheRaceFormAttachmentScale() {
        assertEquals("3", ModNetwork.PROTOCOL);
    }
}
