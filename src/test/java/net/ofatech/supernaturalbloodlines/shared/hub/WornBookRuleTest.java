package net.ofatech.supernaturalbloodlines.shared.hub;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.resources.ResourceLocation;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.book.EnchantedBook;
import org.junit.jupiter.api.Test;

class WornBookRuleTest {
    private static ResourceLocation rl(String s) {
        return ResourceLocation.parse(s);
    }

    @Test
    void onlyTheArtOfWitchcraftIsAccepted() {
        assertTrue(WornBook.isTheBook(rl("modopedia:book"), rl("enchanted:art_of_witchcraft")));
        assertFalse(WornBook.isTheBook(rl("modopedia:book"), rl("other:some_book")), "another Modopedia book");
        assertFalse(WornBook.isTheBook(rl("modopedia:book"), null), "a book with no component");
        assertFalse(WornBook.isTheBook(rl("minecraft:book"), rl("enchanted:art_of_witchcraft")), "a different item");
    }

    @Test
    void theRuleReadsTheComponentNotTheName() {
        assertFalse(WornBook.isTheBook(rl("modopedia:book"), "enchanted:art_of_witchcraft"), "a string is not the book id");
        assertFalse(WornBook.isTheBook(rl("modopedia:book"), Integer.valueOf(1)));
    }

    @Test
    void theBookIdIsTheOneTheHubUses() {
        assertEquals(EnchantedBook.BOOK, WornBook.BOOK_ID);
    }

    @Test
    void anyModopediaBookIsTheCandidateForTheEquipCheck() {
        assertTrue(WornBook.isModopediaBook(rl("modopedia:book")));
        assertFalse(WornBook.isModopediaBook(rl("minecraft:book")));
    }
}
