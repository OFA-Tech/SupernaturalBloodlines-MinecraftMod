package net.ofatech.supernaturalbloodlines.parts.speciestensura;

import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.ofatech.supernaturalbloodlines.parts.speciestensura.apex.ApexSpec;
import net.ofatech.supernaturalbloodlines.shared.tensura.ApexLines;

/**
 * Tensura's {@code human_like} race tag holds only the five base races (human, dwarf, elf, merfolk, beastfolk), so a
 * race that evolved inside its line is listed here too. No game classes. See docs/parts/species_tensura.md.
 */
public final class HumanLikeLine {
    /** The evolved races of the five lines. */
    public static final Set<String> EVOLVED = Set.of(
            "tensura:enlightened_human", "tensura:human_saint", "tensura:divine_human",
            "tensura:enlightened_dwarf", "tensura:dwarf_saint", "tensura:divine_dwarf",
            "tensura:enlightened_elf", "tensura:elf_saint", "tensura:divine_elf",
            "tensura:enlightened_merfolk", "tensura:merfolk_saint", "tensura:divine_fish",
            "tensura:beast_lord", "tensura:spirit_beast", "tensura:divine_beast",
            "tensurahorizons:ascendant_elf", "tensurahorizons:runeforged_dwarf", "tensurahorizons:tide_sovereign");

    /**
     * Humanoid races of lines Tensura's tag leaves out (the wiki's Kijin and Oni, Dragonewt and Hobgoblin lines). They are human-like for the bloodline and biology
     * checks, so the races that evolve into them are too (Goblin, Ogre, Lizardman). Listed one by one: what a race evolves into is not taken in with it (a dragonewt
     * evolves into dragons). Used only with {@code humanlike_by_evolution}.
     */
    public static final Set<String> EVOLUTION_SEEDS = Set.of("tensura:dragonewt", "tensura:true_dragonewt",
            "tensura:kijin", "tensura:enlightened_ogre", "tensura:mystic_oni", "tensura:wicked_oni", "tensura:spirit_oni", "tensura:death_oni", "tensura:divine_oni",
            "tensura:divine_fighter", "tensura:hobgoblin", "tensura:enlightened_hobgoblin", "tensura:hobgoblin_saint");

    /** Tier 3 and 4 of a line: the "saint or higher" races that may be offered an apex race. */
    public static final Set<String> SAINT_OR_HIGHER = Stream.concat(ApexLines.SAINT_TIER.stream(), ApexLines.BEASTFOLK.stream()).collect(Collectors.toUnmodifiableSet());

    private HumanLikeLine() {}

    /** An evolved race of the five lines, or an apex race of ours (those are tagged human_like too). */
    public static boolean isEvolvedMember(String raceId) {
        return EVOLVED.contains(raceId) || ApexSpec.ALL.stream().anyMatch(s -> raceId.equals(ApexSpec.RACE_NAMESPACE + ":" + s.id()));
    }

    public static boolean isSaintOrHigher(String raceId) {
        return SAINT_OR_HIGHER.contains(raceId);
    }
}
