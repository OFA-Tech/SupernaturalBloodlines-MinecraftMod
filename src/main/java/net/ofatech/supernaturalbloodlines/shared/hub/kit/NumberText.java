package net.ofatech.supernaturalbloodlines.shared.hub.kit;

import java.text.NumberFormat;
import java.util.Locale;
import java.util.function.Supplier;

/** A whole number for display, grouped the way the game's language writes it: 1,028 in en_us, 1.028 in pt_br. */
public final class NumberText {
    /** The game's selected language code; the client sets it ({@code HubClient}), and without it the grouping is the plain 1,028. */
    public static volatile Supplier<String> language = () -> null;

    private NumberText() {
    }

    /** The locale of a Minecraft language code ({@code pt_br} is Brazilian Portuguese). */
    public static Locale localeOf(String code) {
        return code == null || code.isBlank() ? Locale.ROOT : Locale.forLanguageTag(code.replace('_', '-'));
    }

    public static String grouped(long n, Locale locale) {
        return NumberFormat.getIntegerInstance(locale).format(n);
    }

    public static String grouped(long n) {
        return grouped(n, localeOf(language.get()));
    }
}
