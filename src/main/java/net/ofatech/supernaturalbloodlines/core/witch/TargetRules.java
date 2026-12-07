package net.ofatech.supernaturalbloodlines.core.witch;

/** R785: who a spell may be cast on, from facts the game gives. Claims and duels answer the real damage call, not this. No game classes. */
public final class TargetRules {
    private TargetRules() {
    }

    public static boolean fair(boolean alive, boolean sameLevel, boolean casterOwnPet, boolean spectatorOrCreative, boolean isPlayer, boolean pvp) {
        if (!alive || !sameLevel || casterOwnPet || spectatorOrCreative) {
            return false;
        }
        return !isPlayer || pvp;
    }
}
