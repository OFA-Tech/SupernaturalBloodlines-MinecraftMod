package net.ofatech.supernaturalbloodlines.shared.hub.kit;

import java.text.NumberFormat;
import java.util.Locale;
import java.util.function.Supplier;

/** Numbers for display, written the way the game's language writes them: grouped whole numbers (1,028 in en_us, 1.028 in pt_br), fixed-place decimals, and numbers the server sent as text. */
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

    /** A decimal with exactly {@code digits} places, in the language's marks: 12.50 in en_us, 12,50 in pt_br. */
    public static String decimal(double v, int digits, Locale locale) {
        NumberFormat f = NumberFormat.getNumberInstance(locale);
        f.setMinimumFractionDigits(digits);
        f.setMaximumFractionDigits(digits);
        f.setRoundingMode(java.math.RoundingMode.HALF_UP); // same rounding as the String.format("%.Nf") it replaced
        return f.format(v);
    }

    public static String decimal(double v, int digits) {
        return decimal(v, digits, localeOf(language.get()));
    }

    /** A stat (health, attack): grouped when whole (20), else one place (2.5). */
    public static String stat(double v, Locale locale) {
        return v == Math.rint(v) ? grouped((long) v, locale) : decimal(v, 1, locale);
    }

    public static String stat(double v) {
        return stat(v, localeOf(language.get()));
    }

    /** A number the server sent as text ("4.8", "24"), re-written in the game's language with as many places as it was sent with; the text as sent if it is not a number. */
    public static String sent(String text) {
        try {
            int dot = text.indexOf('.');
            return decimal(Double.parseDouble(text), dot < 0 ? 0 : text.length() - dot - 1);
        } catch (NumberFormatException e) {
            return text;
        }
    }
}
