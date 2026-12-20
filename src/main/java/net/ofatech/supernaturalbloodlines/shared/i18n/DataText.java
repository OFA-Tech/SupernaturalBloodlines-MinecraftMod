package net.ofatech.supernaturalbloodlines.shared.i18n;

import java.util.Locale;
import net.minecraft.network.chat.Component;

/**
 * Shown text that a data JSON carries (a rung, skill or quest {@code name}): the lang key {@code supernaturalbloodlines.<kind>.<id lower case>.<field>},
 * with the JSON's English as the fallback, so a third-party data pack without a lang line still shows its own name and never the raw key.
 */
public final class DataText {
    private DataText() {
    }

    public static String key(String kind, String id, String field) {
        return "supernaturalbloodlines." + kind + "." + id.toLowerCase(Locale.ROOT) + "." + field;
    }

    public static Component of(String kind, String id, String field, String fallback) {
        return Component.translatableWithFallback(key(kind, id, field), fallback);
    }
}
