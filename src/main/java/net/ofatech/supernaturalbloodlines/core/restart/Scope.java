package net.ofatech.supernaturalbloodlines.core.restart;

import java.util.Locale;
import java.util.Optional;

/** What a restart resets. */
public enum Scope {
    TENSURA, VAMPIRISM, SUPERNATURAL, ALL;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Whether running this scope also runs {@code part}. */
    public boolean includes(Scope part) {
        return this == ALL || this == part;
    }

    public static Optional<Scope> parse(String word) {
        for (Scope s : values()) {
            if (s.id().equalsIgnoreCase(word)) {
                return Optional.of(s);
            }
        }
        return Optional.empty();
    }
}
