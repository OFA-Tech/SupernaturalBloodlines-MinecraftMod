package net.ofatech.supernaturalbloodlines.parts.species;

import net.minecraft.server.level.ServerPlayer;

/** Only human-like players can take a species. Without Tensura nobody installs a check, so everyone is. */
public final class SpeciesEligibility {
    @FunctionalInterface
    public interface HumanLikeCheck {
        boolean isHumanLike(ServerPlayer p);

        /** What the bloodline and biology checks ask: the same unless a check reads the evolution line too. */
        default boolean isHumanLikeForBloodline(ServerPlayer p) {
            return isHumanLike(p);
        }
    }

    private static volatile HumanLikeCheck check = p -> true;

    private SpeciesEligibility() {
    }

    /** Plan 5 installs the Tensura check (race tag {@code tensura:human_like}). */
    public static void setCheck(HumanLikeCheck c) {
        check = c;
    }

    public static HumanLikeCheck check() {
        return check;
    }

    /** The groups and perception read this one. */
    public static boolean isHumanLike(ServerPlayer p) {
        return check.isHumanLike(p);
    }

    /** The bloodline rules, human blood and the hunters' potentials read this one (R361). */
    public static boolean isHumanLikeForBloodline(ServerPlayer p) {
        return check.isHumanLikeForBloodline(p);
    }
}
