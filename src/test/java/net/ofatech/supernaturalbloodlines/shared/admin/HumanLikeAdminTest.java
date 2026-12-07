package net.ofatech.supernaturalbloodlines.shared.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import net.ofatech.supernaturalbloodlines.SourceTree;
import org.junit.jupiter.api.Test;

class HumanLikeAdminTest {
    private static AdminCommands.Row row(String id) {
        return AdminCommands.byId(id).orElseThrow();
    }

    @Test
    void theRaceArgAcceptsAnIdAndNothingElse() {
        assertEquals(Optional.of("admin humanlike add tensura:slime"), AdminCommands.command(row("H2"), List.of("tensura:slime")));
        for (String bad : new String[] {"", "tensura:slime extra", "a;b", "@a", "x\"y"}) {
            assertEquals(Optional.empty(), AdminCommands.command(row("H2"), List.of(bad)), bad);
        }
    }

    @Test
    void everyFormIsOperatorOnlyAndNeedsTheSpeciesTensuraPart() {
        for (String id : List.of("H1", "H2", "H3", "H4")) {
            assertEquals(2, row(id).level(), id);
            assertEquals("speciesTensura", row(id).part(), id);
        }
    }

    @Test
    void theRowsAreOnTheAdminPage() {
        String page = SourceTree.read("src/main/java/net/ofatech/supernaturalbloodlines/parts/supernatural/client/hub/page/AdminPage.java");
        for (String id : List.of("H1", "H2", "H3", "H4")) {
            assertTrue(page.contains("\"" + id + "\""), id);
        }
    }

    @Test
    void theChoicesAreRaceIdsTheCommandAccepts() {
        assertFalse(AdminHumanLike.CHOICES.isEmpty());
        for (String c : AdminHumanLike.CHOICES) {
            assertTrue(AdminCommands.command(row("H3"), List.of(c)).isPresent(), c);
        }
    }
}
