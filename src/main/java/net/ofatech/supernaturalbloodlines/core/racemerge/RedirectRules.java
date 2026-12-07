package net.ofatech.supernaturalbloodlines.core.racemerge;

import java.util.List;
import java.util.Optional;

/** What to do when a player is given a race (R571): leave it, send it to another stage, or refuse it. Pure. */
public final class RedirectRules {
    public enum Kind { LEAVE, TO, REFUSE }

    public record Decision(Kind kind, String target) {
        public static final Decision LEAVE = new Decision(Kind.LEAVE, null);
        public static final Decision REFUSE = new Decision(Kind.REFUSE, null);

        public static Decision to(String id) {
            return new Decision(Kind.TO, id);
        }
    }

    private RedirectRules() {}

    /**
     * {@code old} may be empty (a new player). A merged race goes to its kept stage, whatever set it; a kept stage that is the race the player already has means the
     * merged stage was a step on (a mystical fang after a fang): the first edge the table adds below it, or a refusal. An awakening target the table knows to be wrong
     * becomes the right one. A removed start race is redirected for a pick, to the first stage of its line (the Dragonoid pick lands on the Lizardman, though a Dragonoid
     * that already exists is a Dragonewt); an ogre or a zombie is not merged, so evolving into one stays allowed.
     */
    public static Decision decide(MergeTable table, Optional<String> old, String set, boolean evolution, boolean pick) {
        if (old.isPresent() && evolution) {
            Optional<String> fix = table.awakeningFix(old.get(), set);
            if (fix.isPresent()) {
                return Decision.to(fix.get());
            }
        }
        if (pick && !evolution) {
            Optional<String> start = table.startTarget(set);
            if (start.isPresent()) {
                return Decision.to(start.get());
            }
        }
        Optional<String> kept = table.kept(set);
        if (kept.isPresent()) {
            if (old.isPresent() && kept.get().equals(old.get())) {
                List<String> below = table.edgesAddedBelow(old.get());
                return below.isEmpty() ? Decision.REFUSE : Decision.to(below.get(0));
            }
            return Decision.to(kept.get());
        }
        return Decision.LEAVE;
    }
}
