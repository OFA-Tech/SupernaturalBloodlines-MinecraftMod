package net.ofatech.supernaturalbloodlines.shared.hub.profile;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.resources.ResourceLocation;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicKey;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicSearch;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicVariants;
import net.ofatech.supernaturalbloodlines.shared.mimicry.MimicStatePayload;

/**
 * What the Appearance panel's Mimicry section shows, decided from what the server last said: one row per form that matches the search, the form held now
 * first, each with what a press would do. Pure; the panel only draws it and sends the request.
 */
public final class MimicryModel {
    public enum State { CURRENT, AVAILABLE, COOLDOWN, MIST_UP }

    public enum Summary { HOLDING, COOLING, OWN, EMPTY }

    /** @param key the form's text, what a request carries; @param label the name searched and shown, in English as a fallback */
    public record Row(String key, String label, State state, int secondsLeft) {
    }

    private MimicryModel() {
    }

    /** A type's name from its id when no language is at hand: {@code minecraft:iron_golem} reads "Iron golem". */
    public static String plainName(MimicKey key) {
        return label(key, id -> {
            String path = id.getPath().replace('_', ' ');
            return path.isEmpty() ? path : Character.toUpperCase(path.charAt(0)) + path.substring(1);
        });
    }

    /** The type's name and, in brackets, the variant's words ({@code baby}, the profession's path). */
    public static String label(MimicKey key, Function<ResourceLocation, String> typeName) {
        return label(key, typeName, Function.identity(), Function.identity());
    }

    /** As {@link #label(MimicKey, Function)}, with the words in the player's language: {@code baby} the "baby" word, {@code profession} a profession's path. */
    public static String label(MimicKey key, Function<ResourceLocation, String> typeName, Function<String, String> baby, Function<String, String> profession) {
        List<String> words = new ArrayList<>();
        if (MimicVariants.isBaby(key.variant())) {
            words.add(baby.apply("baby"));
        }
        MimicVariants.professionPath(key.variant()).map(profession).ifPresent(words::add);
        return typeName.apply(key.type()) + (words.isEmpty() ? "" : " (" + String.join(", ", words) + ")");
    }

    public static List<Row> rows(MimicStatePayload s, String query, int cooldownTicks, Function<MimicKey, String> label) {
        if (!s.available()) {
            return List.of();
        }
        List<MimicKey> keys = s.forms().stream().map(MimicKey::parse).flatMap(Optional::stream).toList();
        List<Row> out = new ArrayList<>();
        for (MimicKey key : MimicSearch.filter(keys, query, label)) {
            boolean current = s.current().filter(c -> c.equals(key.text())).isPresent();
            State state = current ? State.CURRENT : switch (s.reason()) {
                case "OK" -> State.AVAILABLE;
                case "MIST_UP" -> State.MIST_UP;
                default -> State.COOLDOWN;
            };
            Row row = new Row(key.text(), label.apply(key), state, state == State.COOLDOWN ? (cooldownTicks + 19) / 20 : 0);
            if (current) {
                out.add(0, row);
            } else {
                out.add(row);
            }
        }
        return out;
    }

    public static Summary summary(MimicStatePayload s, int cooldownTicks) {
        if (s.current().isPresent()) {
            return Summary.HOLDING;
        }
        if (s.forms().isEmpty()) {
            return Summary.EMPTY;
        }
        return cooldownTicks > 0 ? Summary.COOLING : Summary.OWN;
    }
}
