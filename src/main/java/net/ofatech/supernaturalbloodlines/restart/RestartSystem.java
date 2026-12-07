package net.ofatech.supernaturalbloodlines.restart;

import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.ofatech.supernaturalbloodlines.core.restart.Scope;
import net.ofatech.supernaturalbloodlines.core.restart.Sealed;
import net.ofatech.supernaturalbloodlines.core.restart.UnsealRules;

/** One system a restart touches. A system that needs a mod is installed only when that mod is loaded. */
interface RestartSystem {
    /** Reads what the restart will seal; changes nothing, so a failure later cannot lose a record. */
    List<Sealed> seal(ServerPlayer p, Scope scope);

    /** Resets what the scope names, after the records are stored. */
    void reset(ServerPlayer p, Scope scope, Report report);

    /** What is true of the player now, for {@link UnsealRules#met}. */
    void facts(ServerPlayer p, Facts f);

    /** Whether this system brings back powers of {@code system}. */
    boolean handles(String system);

    /** Brings one power back; true when it is handled (back, or no longer possible), so the entry goes. */
    boolean restore(ServerPlayer p, Sealed s);

    /** The mutable pieces of {@link UnsealRules.Facts}, filled by the systems. */
    final class Facts {
        double maxEp;
        double maxMagicule;
        final java.util.Set<String> raceIntrinsic = new java.util.HashSet<>();
        final java.util.Set<String> heldTensura = new java.util.HashSet<>();
        String factionId = "";
        int factionLevel;
        final java.util.Map<String, Integer> rungs = new java.util.HashMap<>();
        final java.util.Set<String> raceSince = new java.util.HashSet<>();
        final java.util.Set<String> knownRites = new java.util.HashSet<>();

        UnsealRules.Facts build() {
            return new UnsealRules.Facts(maxEp, maxMagicule, raceIntrinsic, heldTensura, factionId, factionLevel, rungs, raceSince, knownRites);
        }
    }
}
