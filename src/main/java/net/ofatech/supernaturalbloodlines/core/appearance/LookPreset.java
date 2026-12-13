package net.ofatech.supernaturalbloodlines.core.appearance;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

/**
 * One saved look: the pieces hidden, the Vampirism and Werewolves options chosen and the mimic variant. A part that is absent is skipped on apply
 * ({@link #allowing}); what a client sends is cleaned ({@link #sanitized}). Pure.
 */
public record LookPreset(String name, Set<String> hidden, Optional<Vampire> vampire, Map<String, Wolf> wolf, Optional<String> mimicVariant, FaceFit face, LookChoices looks, Optional<WolfFur> fur) {
    public static final int MAX_NAME = 24;

    public LookPreset(String name, Set<String> hidden, Optional<Vampire> vampire, Map<String, Wolf> wolf, Optional<String> mimicVariant, FaceFit face, LookChoices looks) {
        this(name, hidden, vampire, wolf, mimicVariant, face, looks, Optional.empty());
    }

    public LookPreset(String name, Set<String> hidden, Optional<Vampire> vampire, Map<String, Wolf> wolf, Optional<String> mimicVariant, FaceFit face) {
        this(name, hidden, vampire, wolf, mimicVariant, face, LookChoices.EMPTY);
    }

    public LookPreset(String name, Set<String> hidden, Optional<Vampire> vampire, Map<String, Wolf> wolf, Optional<String> mimicVariant) {
        this(name, hidden, vampire, wolf, mimicVariant, FaceFit.AUTO);
    }
    /** The most a type number (fang, eye, skin) can be: far above what either mod has, low enough to be nonsense-proof. */
    public static final int MAX_TYPE = 64;
    public static final LookPreset EMPTY = new LookPreset("", Set.of(), Optional.empty(), Map.of(), Optional.empty(), FaceFit.AUTO, LookChoices.EMPTY, Optional.empty());

    public record Vampire(int fang, int eye, boolean glowing) {
        public static final Codec<Vampire> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.fieldOf("fang").forGetter(Vampire::fang), Codec.INT.fieldOf("eye").forGetter(Vampire::eye),
                Codec.BOOL.fieldOf("glowing").forGetter(Vampire::glowing)).apply(i, Vampire::new));
    }

    public record Wolf(int skin, int eye, boolean glowing) {
        public static final Codec<Wolf> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.fieldOf("skin").forGetter(Wolf::skin), Codec.INT.fieldOf("eye").forGetter(Wolf::eye),
                Codec.BOOL.fieldOf("glowing").forGetter(Wolf::glowing)).apply(i, Wolf::new));
    }

    public static final Codec<LookPreset> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("name").forGetter(LookPreset::name),
            Codec.STRING.listOf().xmap(l -> (Set<String>) new java.util.TreeSet<>(l), s -> s.stream().sorted().toList()).fieldOf("hidden").forGetter(LookPreset::hidden),
            Vampire.CODEC.optionalFieldOf("vampire").forGetter(LookPreset::vampire),
            Codec.unboundedMap(Codec.STRING, Wolf.CODEC).optionalFieldOf("wolf", Map.of()).forGetter(LookPreset::wolf),
            Codec.STRING.optionalFieldOf("mimic_variant").forGetter(LookPreset::mimicVariant),
            FaceFit.CODEC.optionalFieldOf("face", FaceFit.AUTO).forGetter(LookPreset::face),
            LookChoices.CODEC.optionalFieldOf("looks", LookChoices.EMPTY).forGetter(LookPreset::looks),
            WolfFur.CODEC.optionalFieldOf("fur").forGetter(LookPreset::fur)).apply(i, LookPreset::new));

    public boolean isEmpty() {
        return name.isEmpty();
    }

    public static String cleanName(String raw) {
        if (raw == null) {
            return "";
        }
        String t = raw.strip();
        return t.length() > MAX_NAME ? t.substring(0, MAX_NAME) : t;
    }

    private static int clamp(int v) {
        return Math.max(0, Math.min(MAX_TYPE, v));
    }

    /** The same look with a clean name, known pieces only, numbers in range and only the Werewolves forms that exist. */
    public LookPreset sanitized() {
        Map<String, Wolf> wolves = new TreeMap<>();
        wolf.forEach((form, w) -> {
            if (StudioTabs.WOLF_FORMS.contains(form)) {
                wolves.put(form, new Wolf(clamp(w.skin()), clamp(w.eye()), w.glowing()));
            }
        });
        return new LookPreset(cleanName(name), PieceHide.sanitize(hidden), vampire.map(v -> new Vampire(clamp(v.fang()), clamp(v.eye()), v.glowing())), Map.copyOf(wolves),
                mimicVariant.filter(s -> s.length() <= 128), face.sanitized(), looks, fur);
    }

    /** What is left of this look when only some parts can be applied: the rest is dropped, never an error. */
    public LookPreset allowing(boolean pieces, boolean vampirism, boolean werewolves, boolean mimicry) {
        return new LookPreset(name, pieces ? hidden : Set.of(), vampirism ? vampire : Optional.empty(), werewolves ? wolf : Map.of(), mimicry ? mimicVariant : Optional.empty(), pieces ? face : FaceFit.AUTO,
                pieces ? looks : LookChoices.EMPTY, werewolves ? fur : Optional.empty());
    }
}
