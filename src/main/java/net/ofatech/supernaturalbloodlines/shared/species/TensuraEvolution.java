package net.ofatech.supernaturalbloodlines.shared.species;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

/**
 * A Tensura evolution target for the hub TEN tab: the race name, overall progress (0 to 1), and each requirement line with its own text and progress (0 to 1).
 * Built on the server from Tensura's own API (Tensura is optional) and sent in the hub snapshot. Empty list when Tensura is absent or the player has no race.
 * A progress of {@link #UNREAD} marks what could not be read: the row or line is listed with what it is, never a guessed number. A text that starts with
 * Text travels as components (Tensura's own, or one of our {@code hub.quests.tensura.*} keys), so the client words it in its own language.
 */
public record TensuraEvolution(Component targetName, float progress, List<RequirementLine> requirements) {
    public static final float UNREAD = -1f;
    /** The wire caps: more targets or requirements than this are cut, the last kept place saying how many more there are. */
    public static final int MAX_TARGETS = 8;
    public static final int MAX_REQUIREMENTS = 16;
    /** Our keys: {@code supernaturalbloodlines.hub.quests.tensura.<name>}. */
    public static final String KEY = "supernaturalbloodlines.hub.quests.tensura.";
    private static final Pattern RAW_NUMBER = Pattern.compile("(?<![\\d.,])(\\d{4,})(?:\\.0+)?(?![\\d.,])");

    public record RequirementLine(Component text, float progress) {
        public boolean readable() {
            return progress >= 0;
        }
    }

    public TensuraEvolution {
        requirements = capRequirements(requirements);
    }

    public boolean readable() {
        return progress >= 0;
    }

    /** A "+N more" row or line: listed, so nothing is dropped silently. */
    public boolean isMore() {
        return isMore(targetName);
    }

    public static boolean isMore(Component text) {
        return text.getContents() instanceof TranslatableContents t && t.getKey().equals(KEY + "more");
    }

    /** One of our language keys with its arguments (each sent as text). */
    public static Component key(String key, Object... args) {
        return Component.translatable(KEY + key, java.util.Arrays.stream(args).map(String::valueOf).toArray());
    }

    /** The one row sent when the player tracks no evolution in Tensura: the client adds a link to Tensura's evolution screen. */
    public boolean isUntracked() {
        return targetName.getContents() instanceof TranslatableContents t && t.getKey().equals(KEY + "untracked");
    }

    /**
     * Only the evolution the player tracks in Tensura. {@code tracked} is null when the track could not be read (every row is kept, as before), empty when nothing
     * is tracked; a track that is not among {@code byId}'s targets (left over after an evolution) counts as nothing tracked. {@code all} is {@code byId}'s rows plus
     * the unread ones. Every row is kept when there is no target at all (a race with nothing to evolve into), or when the track is not among the read targets
     * while some target could not be read (it may be that one).
     */
    public static <K> List<TensuraEvolution> trackedOnly(@org.jetbrains.annotations.Nullable java.util.Optional<K> tracked, java.util.Map<K, TensuraEvolution> byId, List<TensuraEvolution> all) {
        if (tracked == null || byId.isEmpty()) {
            return all;
        }
        TensuraEvolution row = tracked.map(byId::get).orElse(null);
        if (row == null && tracked.isPresent() && all.size() > byId.size()) {
            return all;
        }
        return List.of(row != null ? row : new TensuraEvolution(key("untracked"), UNREAD, List.of()));
    }

    /** Which row label the client draws: a readable target, a "+N more" row, or a "could not read" row (a "nothing tracked" row draws its own name). */
    public static String labelKey(TensuraEvolution e) {
        return e.isMore() ? "tensura.more" : e.readable() ? "tensura_row" : "tensura_unread";
    }

    /** At most {@link #MAX_TARGETS}: past it the last place is a "+N more" row. */
    public static List<TensuraEvolution> cap(List<TensuraEvolution> rows) {
        if (rows.size() <= MAX_TARGETS) {
            return List.copyOf(rows);
        }
        List<TensuraEvolution> out = new ArrayList<>(rows.subList(0, MAX_TARGETS - 1));
        out.add(new TensuraEvolution(key("more", rows.size() - out.size()), UNREAD, List.of()));
        return List.copyOf(out);
    }

    private static List<RequirementLine> capRequirements(List<RequirementLine> lines) {
        if (lines.size() <= MAX_REQUIREMENTS) {
            return List.copyOf(lines);
        }
        List<RequirementLine> out = new ArrayList<>(lines.subList(0, MAX_REQUIREMENTS - 1));
        out.add(new RequirementLine(key("more", lines.size() - out.size()), UNREAD));
        return List.copyOf(out);
    }

    /** Overall progress as Tensura counts it: each requirement's weight (its share, the weights summing to 100) times its progress capped at 1. */
    public static float overall(List<Float> weights, List<Float> progress) {
        float sum = 0;
        for (int i = 0; i < weights.size(); i++) {
            sum += weights.get(i) * Math.min(1f, Math.max(0f, progress.get(i)));
        }
        return Math.min(100f, sum) / 100f;
    }

    /** Tensura's text prints its numbers as raw doubles ("800000.0"): shown as 800,000. Only the display text changes. */
    public static String prettyNumbers(String text) {
        Matcher m = RAW_NUMBER.matcher(text);
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            String digits = m.group(1);
            m.appendReplacement(out, digits.length() > 18 ? digits : net.ofatech.supernaturalbloodlines.shared.hub.kit.NumberText.grouped(Long.parseLong(digits)));
        }
        return m.appendTail(out).toString();
    }
}
