package net.ofatech.supernaturalbloodlines.core.raceform;

import java.util.Optional;

/**
 * One family of races: how it looks, how it reaches a human-like form, and whether it changes at all.
 *
 * @param slow a slower, dearer rite for a family whose primary route is naming
 * @param rendersItself another mod draws these races (Kumodesu's taratects); we draw nothing
 * @param unchanged the family already looks human; it has no form and no route
 */
public record RaceFamily(String id, Look look, FormRoute route, Optional<FormRoute.Rite> slow, Optional<Dims> dims,
                         boolean rendersItself, boolean unchanged) {
}
