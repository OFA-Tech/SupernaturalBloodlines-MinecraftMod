package net.ofatech.supernaturalbloodlines.core.witch;

import java.util.List;
import org.jetbrains.annotations.Nullable;

/** R780: the thirteen spells. The numbers are the design's table; no game classes. */
public final class SpellCatalogue {
    public enum Element { NONE, FLAME, EARTH, WIND, LIGHTNING }

    /** @param skill the skill-map node that teaches it; @param offensive hurts or hinders its target (a resisting target is skipped) */
    public record Spell(String skill, String key, String name, String incantation, double baseCost, int cooldownSeconds, Element element, boolean offensive) {
        public String actionPath() {
            return "spell_" + key;
        }
    }

    public static final List<Spell> ALL = List.of(
            new Spell("S-SPL-1", "incendia", "Incendia", "Incendia!", 8, 4, Element.FLAME, true),
            new Spell("S-SPL-2", "motus", "Motus", "Motus!", 10, 6, Element.NONE, true),
            new Spell("S-SPL-3", "scutum", "Scutum", "Scutum!", 15, 15, Element.NONE, false),
            new Spell("S-SPL-4", "healing", "Healing", "Surgere sanus!", 15, 10, Element.NONE, false),
            new Spell("S-SPL-5", "ah_sha_lana", "Ah Sha Lana", "Ah Sha Lana!", 20, 20, Element.NONE, true),
            new Spell("S-SPL-6", "phasmatos_somnus", "Phasmatos Somnus", "Phasmatos Somnus!", 18, 25, Element.NONE, true),
            new Spell("S-SPL-7", "fluctus_inpulsa", "Fluctus inpulsa", "Fluctus inpulsa!", 20, 12, Element.WIND, true),
            new Spell("S-SPL-8", "bulla", "Bulla", "Bulla!", 25, 30, Element.NONE, false),
            new Spell("S-SPL-9", "stone_cannon", "Stone Cannon", "Lapis rotans!", 12, 5, Element.EARTH, true),
            new Spell("S-SPL-10", "quagmire", "Quagmire", "Terra mollis!", 22, 20, Element.EARTH, true),
            new Spell("S-SPL-11", "deep_mist", "Deep Mist", "Caligo profunda!", 25, 40, Element.NONE, false),
            new Spell("S-SPL-12", "lightning", "Lightning", "Fiate fulguris!", 28, 18, Element.LIGHTNING, true),
            new Spell("S-SPL-13", "vados", "Vados", "Vados!", 50, 60, Element.FLAME, true));

    private SpellCatalogue() {
    }

    @Nullable
    public static Spell byKey(String key) {
        return ALL.stream().filter(s -> s.key().equals(key)).findFirst().orElse(null);
    }

    @Nullable
    public static Spell bySkill(String skill) {
        return ALL.stream().filter(s -> s.skill().equals(skill)).findFirst().orElse(null);
    }
}
