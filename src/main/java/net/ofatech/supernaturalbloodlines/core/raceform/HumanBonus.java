package net.ofatech.supernaturalbloodlines.core.raceform;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The human form's race bonuses: the positive part is scaled down, a drawback is left alone. */
public final class HumanBonus {
    /** One attribute modifier a race gives: the attribute id, the operation as an int (the modifier's own ordinal), the amount. */
    public record Template(String attribute, int operation, double amount) {
    }

    /** What to add on top of a race's modifiers to apply the penalty: per attribute and operation. */
    public record Key(String attribute, int operation) {
    }

    private HumanBonus() {
    }

    public static double scale(double modifier, boolean human, double penalty) {
        if (!human || modifier <= 0) {
            return modifier;
        }
        return modifier * (1 - Math.min(1, Math.max(0, penalty)));
    }

    /**
     * The extra modifier per attribute and operation that turns the sum of the race's positive amounts {@code v} into {@code scale(v)}: the penalty
     * times the positive sum, negative. A negative amount adds nothing; a zero penalty, or nothing positive, gives an empty map.
     */
    public static Map<Key, Double> offsets(List<Template> templates, double penalty) {
        Map<Key, Double> positive = new LinkedHashMap<>();
        for (Template t : templates) {
            if (t.amount() > 0) {
                positive.merge(new Key(t.attribute(), t.operation()), t.amount(), Double::sum);
            }
        }
        Map<Key, Double> out = new LinkedHashMap<>();
        positive.forEach((k, v) -> {
            double offset = scale(v, true, penalty) - v;
            if (offset != 0) {
                out.put(k, offset);
            }
        });
        return out;
    }
}
