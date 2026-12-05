package net.ofatech.supernaturalbloodlines.core.copied;

import java.util.List;

/** What holding the form of one creature type gives: passive traits and at most two active abilities. */
public record MobEntry(List<String> traits, List<AbilityDef> abilities) {
    public static final int MAX_TRAITS = 4;
    public static final int MAX_ABILITIES = 2;

    public MobEntry {
        traits = List.copyOf(traits);
        abilities = List.copyOf(abilities);
    }
}
