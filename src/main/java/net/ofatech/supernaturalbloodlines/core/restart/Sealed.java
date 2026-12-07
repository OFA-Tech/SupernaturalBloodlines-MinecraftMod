package net.ofatech.supernaturalbloodlines.core.restart;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * One earned power a restart sealed. No game classes.
 *
 * @param system    {@link #TENSURA}, {@link #FACTION}, {@link #HUB_SKILL}, {@link #RITE} or {@link #MASTERY}
 * @param id        the skill id, the hub skill's catalogue id, or the rite's name
 * @param faction   the faction id of a {@link #FACTION} power, the {@code SupernaturalRace} id of a {@link #HUB_SKILL}; empty otherwise
 * @param level     the faction level (FACTION) or the rung (HUB_SKILL) the power waits for; 0 otherwise
 * @param raceOwned a Tensura skill the player's race gave (its intrinsic list), which only a race that gives it brings back
 * @param cost      what Tensura charges to learn it (max magicule must be above it); negative when unreadable
 * @param ep        the player's maximum EP at the restart: the fallback for a power with no readable requirement
 * @param data      the recorded skill instance (SNBT: mastery, toggle, modes, tag) of a Tensura skill; empty otherwise
 */
public record Sealed(String system, String id, String faction, int level, boolean raceOwned, double cost, double ep, String data) {
    public static final String TENSURA = "tensura";
    public static final String FACTION = "faction";
    public static final String HUB_SKILL = "hub_skill";
    public static final String RITE = "rite";
    public static final String MASTERY = "mastery";

    public static final Codec<Sealed> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("system").forGetter(Sealed::system),
            Codec.STRING.fieldOf("id").forGetter(Sealed::id),
            Codec.STRING.lenientOptionalFieldOf("faction", "").forGetter(Sealed::faction),
            Codec.INT.lenientOptionalFieldOf("level", 0).forGetter(Sealed::level),
            Codec.BOOL.lenientOptionalFieldOf("race_owned", false).forGetter(Sealed::raceOwned),
            Codec.DOUBLE.lenientOptionalFieldOf("cost", -1.0).forGetter(Sealed::cost),
            Codec.DOUBLE.lenientOptionalFieldOf("ep", 0.0).forGetter(Sealed::ep),
            Codec.STRING.lenientOptionalFieldOf("data", "").forGetter(Sealed::data)
    ).apply(i, Sealed::new));

    public boolean is(String system, String id) {
        return this.system.equals(system) && this.id.equals(id);
    }
}
