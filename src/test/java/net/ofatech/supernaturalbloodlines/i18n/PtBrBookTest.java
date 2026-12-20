package net.ofatech.supernaturalbloodlines.i18n;

import static org.junit.jupiter.api.Assertions.assertFalse;

import java.nio.file.Files;
import net.ofatech.supernaturalbloodlines.SourceTree;
import org.junit.jupiter.api.Test;

/**
 * Spec guard 5 (a Portuguese twin of every book file) is dropped by the audit (d) verdict: Modopedia groups a book's files by language across namespaces, so a
 * {@code pt_br/} of ours alone would hide Enchanted's whole Art of Witchcraft book from Portuguese players. Until that follow-up, this guards the opposite: no
 * partial {@code pt_br/} folder slips in.
 */
class PtBrBookTest {
    @Test
    void noPartialPtBrBookUntilEnchantedShipsOne() {
        assertFalse(Files.exists(SourceTree.root().resolve("src/main/resources/assets/supernaturalbloodlines/modopedia/books/art_of_witchcraft/pt_br")),
                "a pt_br book folder of ours alone hides Enchanted's book from pt_br players: see docs/i18n/audit.md (d)");
    }
}
