package net.ofatech.supernaturalbloodlines.parts.species.phoenix;

/** Starts everything the Phoenix Sword, Eight Lives and the Hunter's Curse listen to (R820 to R829). Species part, Vampirism only. */
public final class PhoenixEvents {
    private PhoenixEvents() {
    }

    public static void register() {
        PhoenixSword.register();
        PhoenixTracking.register();
        EightLivesRuntime.register();
        PhoenixBlood.register();
        HuntersCurseTimed.register();
    }
}
