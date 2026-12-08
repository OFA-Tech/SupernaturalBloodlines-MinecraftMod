package net.ofatech.supernaturalbloodlines.parts.speciestensura;

import io.github.manasmods.manascore.race.api.ManasRace;
import io.github.manasmods.manascore.race.api.RaceAPI;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesEligibility;

/** Human-like for the species part: the player's race is in {@link HumanLikeSource}'s set. */
public final class TensuraHumanLikeCheck implements SpeciesEligibility.HumanLikeCheck {
    public static final TensuraHumanLikeCheck INSTANCE = new TensuraHumanLikeCheck();

    private TensuraHumanLikeCheck() {}

    /** The bloodline and biology answer (R361): the same, and with {@code humanlike_by_evolution} a race whose line reaches a human-like one is too. */
    @Override
    public boolean isHumanLikeForBloodline(ServerPlayer p) {
        return RaceAPI.getRaceFrom(p).getRace().map(r -> HumanLikeSource.containsForBloodline(r.getRaceId().toString())).orElse(true);
    }

    /** The display name of the player's race when that race is why they are not human-like for a bloodline, else null: what the refusal names (R361). */
    public static Component refusedRace(ServerPlayer p) {
        if (INSTANCE.isHumanLikeForBloodline(p)) {
            return null;
        }
        return RaceAPI.getRaceFrom(p).getRace().map(i -> RaceAPI.getRaceRegistry().get(i.getRaceId())).map(ManasRace::getName).orElse(null);
    }

    /** A player with no race is not told apart from one on a server without Tensura: eligible. */
    @Override
    public boolean isHumanLike(ServerPlayer p) {
        return RaceAPI.getRaceFrom(p).getRace().map(r -> HumanLikeSource.contains(r.getRaceId().toString())).orElse(true);
    }
}
