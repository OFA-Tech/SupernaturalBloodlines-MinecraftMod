package net.ofatech.supernaturalbloodlines.core.copied;

/** One active ability of a creature: its kind, the magicules it costs, its cooldown in ticks and its power (what the kind does with it is the kind's own). */
public record AbilityDef(String kind, int cost, int cooldown, double power) {
}
