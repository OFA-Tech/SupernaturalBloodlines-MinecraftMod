package net.ofatech.supernaturalbloodlines.parts.species.testcmd;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.ofatech.supernaturalbloodlines.core.blood.BloodKind;
import net.ofatech.supernaturalbloodlines.core.bloodline.Genes;
import net.ofatech.supernaturalbloodlines.core.bloodline.NpcOriginal;
import net.ofatech.supernaturalbloodlines.core.bloodline.WolfState;
import org.jetbrains.annotations.Nullable;

/** The words {@code /sb test} takes, parsed with no game classes so a unit test can pin them. */
public final class TestArgs {
    /** What a blood word means: the kind to seal, and the NPC Original it names (the source), if any. */
    public record Blood(BloodKind kind, @Nullable NpcOriginal npc) {
    }

    /** The species {@code /sb test species} can make. */
    public enum Kind {
        HUMAN, VAMPIRE, GHOUL, ORIGINAL, ORIGINAL_HYBRID, HYBRID, TRIBRID, WEREWOLF, WITCH, SIPHONER, HERETIC, HUNTER, HUNTER_OF_THE_FIVE, POTENTIAL, AUGUSTINE;

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }

        /** These go through the werewolf faction, so they exist only with Werewolves. */
        public boolean needsWerewolves() {
            return this == ORIGINAL_HYBRID || this == HYBRID || this == TRIBRID || this == WEREWOLF;
        }
    }

    private static final List<String> KINDS = List.of("common", "original", "original_hybrid", "hybrid", "tribrid", "heretic");

    private TestArgs() {
    }

    /** The kinds and the NPC Originals, for tab completion. */
    public static List<String> bloodWords() {
        List<String> out = new ArrayList<>(KINDS);
        Arrays.stream(NpcOriginal.values()).map(NpcOriginal::id).forEach(out::add);
        return out;
    }

    public static Optional<Blood> blood(String word) {
        String w = word.toLowerCase(Locale.ROOT);
        if (w.equals("common")) {
            return Optional.of(new Blood(BloodKind.COMMON_VAMPIRE, null));
        }
        if (KINDS.contains(w)) {
            return Optional.of(new Blood(BloodKind.valueOf(w.toUpperCase(Locale.ROOT)), null));
        }
        return NpcOriginal.byId(w).map(n -> new Blood(BloodKind.ofNpc(n), n));
    }

    public static Optional<Kind> kind(String word) {
        String w = word.toUpperCase(Locale.ROOT);
        return Arrays.stream(Kind.values()).filter(k -> k.name().equals(w)).findFirst();
    }

    /** {@code all} or one gene id. */
    public static Optional<List<String>> genes(String word) {
        String w = word.toLowerCase(Locale.ROOT);
        if (w.equals("all")) {
            return Optional.of(Genes.ALL);
        }
        return Genes.ALL.contains(w) ? Optional.of(List.of(w)) : Optional.empty();
    }

    public static Optional<WolfState.Rank> rank(String word) {
        String w = word.toUpperCase(Locale.ROOT);
        return Arrays.stream(WolfState.Rank.values()).filter(r -> r.name().equals(w)).findFirst();
    }
}
