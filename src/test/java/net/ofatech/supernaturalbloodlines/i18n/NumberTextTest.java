package net.ofatech.supernaturalbloodlines.i18n;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.function.Supplier;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.Counters;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.NumberText;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** Numbers on screen follow the game language: 1.028 in pt_br, 1,028 in en_us. */
class NumberTextTest {
    private final Supplier<String> before = NumberText.language;

    @AfterEach
    void restore() {
        NumberText.language = before;
    }

    @Test
    void groupingFollowsTheLanguage() {
        assertEquals("1.028", NumberText.grouped(1028, NumberText.localeOf("pt_br")));
        assertEquals("1,028", NumberText.grouped(1028, NumberText.localeOf("en_us")));
        assertEquals("1,028", NumberText.grouped(1028, NumberText.localeOf(null)), "no language: the plain grouping");
    }

    @Test
    void sharedHelpersUseTheSelectedLanguage() {
        NumberText.language = () -> "pt_br";
        assertEquals("3.000 EP", new Counters(6, 3000L).epText());
        NumberText.language = () -> "en_us";
        assertEquals("3,000 EP", new Counters(6, 3000L).epText());
    }
}
