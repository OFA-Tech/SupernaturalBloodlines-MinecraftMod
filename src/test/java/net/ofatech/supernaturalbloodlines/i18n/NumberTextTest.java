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
    void statsAreWholeOrOnePlace() {
        assertEquals("1.200", NumberText.stat(1200.0, NumberText.localeOf("pt_br")));
        assertEquals("20", NumberText.stat(20.0, NumberText.localeOf("en_us")));
        assertEquals("2,5", NumberText.stat(2.5, NumberText.localeOf("pt_br")));
        assertEquals("2.5", NumberText.stat(2.5, NumberText.localeOf("en_us")));
    }

    @Test
    void sharedHelpersUseTheSelectedLanguage() {
        NumberText.language = () -> "pt_br";
        assertEquals("3.000 EP", new Counters(6, 3000L).epText());
        NumberText.language = () -> "en_us";
        assertEquals("3,000 EP", new Counters(6, 3000L).epText());
    }

    /** String.format without a Locale uses the JVM's locale, not the game's language: shown numbers go through NumberText instead. */
    @Test
    void noGroupedOrDecimalFormatWithoutALocale() {
        java.util.regex.Pattern format = java.util.regex.Pattern.compile("String\\.format\\(\"[^\"]*(%,d|%\\.\\d+f)");
        java.util.List<String> bad = new java.util.ArrayList<>();
        for (String file : net.ofatech.supernaturalbloodlines.SourceTree.javaFiles("main")) {
            String[] lines = net.ofatech.supernaturalbloodlines.SourceTree.read(file).split("\\R", -1);
            for (int i = 0; i < lines.length; i++) {
                if (format.matcher(lines[i]).find() && !lines[i].contains("Locale")) {
                    bad.add(file + ":" + (i + 1) + " " + lines[i].trim());
                }
            }
        }
        org.junit.jupiter.api.Assertions.assertTrue(bad.isEmpty(), "String.format of a grouped or decimal number without a Locale:\n" + String.join("\n", bad));
    }

    @Test
    void decimalsFollowTheLanguage() {
        assertEquals("12,50", NumberText.decimal(12.5, 2, NumberText.localeOf("pt_br")));
        assertEquals("12.50", NumberText.decimal(12.5, 2, NumberText.localeOf("en_us")));
        NumberText.language = () -> "pt_br";
        assertEquals("4,8", NumberText.sent("4.8"));
        assertEquals("24", NumberText.sent("24"));
        assertEquals("?", NumberText.sent("?"), "not a number: as sent");
        NumberText.language = () -> "en_us";
        assertEquals("4.8", NumberText.sent("4.8"));
    }

    /** Same rounding as the String.format("%.1f") it replaced, so English x2.25 still reads x2.3. */
    @Test
    void decimalsRoundHalfUp() {
        assertEquals("2.3", NumberText.decimal(2.25, 1, NumberText.localeOf("en_us")));
        assertEquals("2,3", NumberText.decimal(2.25, 1, NumberText.localeOf("pt_br")));
    }
}
