package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import net.ofatech.supernaturalbloodlines.SourceTree;
import net.ofatech.supernaturalbloodlines.shared.hub.OtherMods;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class AdminDebugRowsTest {
    private static final String PAGE = "src/main/java/net/ofatech/supernaturalbloodlines/parts/supernatural/client/hub/page/AdminPage.java";

    @AfterEach
    void clear() {
        OtherMods.clear();
    }

    private static OtherMods.Opener opener(boolean works, AtomicInteger opened) {
        return new OtherMods.Opener() {
            public boolean works() {
                return works;
            }

            public void open() {
                opened.incrementAndGet();
            }
        };
    }

    @Test
    void theTogglesAreTheDebugEntriesAndNotThePageButtons() {
        AtomicInteger opened = new AtomicInteger();
        OtherMods.install(new OtherMods.Entry("menu", "m", "key.menu", "label.menu"), opener(true, opened));
        OtherMods.install(new OtherMods.Entry("dbg", "m", "key.dbg", "label.dbg", true), opener(true, opened));
        assertEquals(List.of("menu"), OtherMods.installed().stream().map(OtherMods.Entry::id).toList());
        assertEquals(List.of("dbg"), OtherMods.installedDebug().stream().map(OtherMods.Entry::id).toList());
        assertTrue(OtherMods.replacedKeys().containsAll(List.of("key.menu", "key.dbg")), "both kinds hide their key");
    }

    @Test
    void aMissingModHidesItsToggle() {
        OtherMods.install(new OtherMods.Entry("dbg", "m", "key.dbg", "label.dbg", true), opener(false, new AtomicInteger()));
        assertTrue(OtherMods.installedDebug().isEmpty());
        assertFalse(OtherMods.replacedKeys().contains("key.dbg"), "a toggle that cannot work leaves its key bound");
    }

    @Test
    void aToggleRunsItsOpenerOnThisClientOnly() {
        AtomicInteger opened = new AtomicInteger();
        OtherMods.install(new OtherMods.Entry("dbg", "m", "key.dbg", "label.dbg", true), opener(true, opened));
        assertTrue(OtherMods.open("dbg"));
        assertEquals(1, opened.get());
    }

    @Test
    void noServerPayloadIsSentFromTheCard() {
        String page = SourceTree.read(PAGE);
        int from = page.indexOf("private int clientToggles(");
        int to = page.indexOf("A debug button: its command row");
        assertTrue(from > 0 && to > from, "the card is gone");
        String card = page.substring(from, to);
        assertFalse(card.contains("PacketDistributor") || card.contains("AdminSetPayload") || card.contains("HubClient.runCommand"), "the card talks to the server");
    }

    @Test
    void theCardIsOnTheAdminPageWhichOnlyAnOperatorSees() {
        assertTrue(SourceTree.read(PAGE).contains("y = clientToggles(f, r, y);"));
    }
}
