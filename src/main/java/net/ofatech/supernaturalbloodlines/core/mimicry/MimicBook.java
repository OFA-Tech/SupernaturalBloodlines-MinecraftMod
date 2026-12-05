package net.ofatech.supernaturalbloodlines.core.mimicry;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * What a player has eaten with the mist and what they have analysed, kept apart. A form is mimicable when it is in both, in either order. A set
 * stops at twice the cap and a form that would be the one past the cap is refused, so a long game cannot grow the save without limit.
 */
public record MimicBook(Set<MimicKey> absorbed, Set<MimicKey> analysed) {
    public static final MimicBook NONE = new MimicBook(Set.of(), Set.of());

    private static final Codec<Set<MimicKey>> KEYS = Codec.STRING.listOf().xmap(
            texts -> (Set<MimicKey>) texts.stream().map(MimicKey::parse).flatMap(Optional::stream).collect(Collectors.toCollection(LinkedHashSet::new)),
            set -> set.stream().map(MimicKey::text).sorted().toList());

    public static final Codec<MimicBook> CODEC = RecordCodecBuilder.create(i -> i.group(
            KEYS.lenientOptionalFieldOf("absorbed", Set.<MimicKey>of()).forGetter(MimicBook::absorbed),
            KEYS.lenientOptionalFieldOf("analysed", Set.<MimicKey>of()).forGetter(MimicBook::analysed)).apply(i, (a, b) -> new MimicBook(Set.copyOf(a), Set.copyOf(b))));

    /** The forms the player may take, sorted by their text. */
    public List<MimicKey> mimicable() {
        return absorbed.stream().filter(analysed::contains).sorted(Comparator.comparing(MimicKey::text)).toList();
    }

    public MimicBook withAbsorbed(MimicKey key, int cap) {
        if (absorbed.contains(key) || absorbed.size() >= 2 * cap || (analysed.contains(key) && mimicable().size() >= cap)) {
            return this;
        }
        return new MimicBook(plus(absorbed, key), analysed);
    }

    public MimicBook withAnalysed(MimicKey key, int cap) {
        if (analysed.contains(key) || analysed.size() >= 2 * cap || (absorbed.contains(key) && mimicable().size() >= cap)) {
            return this;
        }
        return new MimicBook(absorbed, plus(analysed, key));
    }

    private static Set<MimicKey> plus(Set<MimicKey> set, MimicKey key) {
        Set<MimicKey> next = new LinkedHashSet<>(set);
        next.add(key);
        return Set.copyOf(next);
    }
}
