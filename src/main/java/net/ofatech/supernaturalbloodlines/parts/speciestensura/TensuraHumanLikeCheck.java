package net.ofatech.supernaturalbloodlines.parts.speciestensura;

import io.github.manasmods.manascore.race.api.RaceAPI;
import net.minecraft.server.level.ServerPlayer;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesEligibility;

/** Human-like for the species part: the player's race is in {@link HumanLikeSource}'s set. */
public final class TensuraHumanLikeCheck implements SpeciesEligibility.HumanLikeCheck {
    public static final TensuraHumanLikeCheck INSTANCE = new TensuraHumanLikeCheck();

    private TensuraHumanLikeCheck() {}

    /** A player with no race is not told apart from one on a server without Tensura: eligible. */
    @Override
    public boolean isHumanLike(ServerPlayer p) {
        return RaceAPI.getRaceFrom(p).getRace().map(r -> HumanLikeSource.contains(r.getRaceId().toString())).orElse(true);
    }
}
