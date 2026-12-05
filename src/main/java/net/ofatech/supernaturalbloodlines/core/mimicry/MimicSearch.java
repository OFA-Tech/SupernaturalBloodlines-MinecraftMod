package net.ofatech.supernaturalbloodlines.core.mimicry;

import java.util.List;
import java.util.Locale;
import java.util.function.Function;

/** The search field of the form list: every word typed must appear in the form's shown name or in its id, in any case. */
public final class MimicSearch {
    private MimicSearch() {
    }

    public static List<MimicKey> filter(List<MimicKey> keys, String query, Function<MimicKey, String> label) {
        String[] words = query == null ? new String[0] : query.toLowerCase(Locale.ROOT).trim().split("\\s+");
        if (words.length == 0 || words[0].isEmpty()) {
            return keys;
        }
        return keys.stream().filter(k -> {
            String hay = (label.apply(k) + " " + k.text()).toLowerCase(Locale.ROOT);
            for (String w : words) {
                if (!hay.contains(w)) {
                    return false;
                }
            }
            return true;
        }).toList();
    }
}
