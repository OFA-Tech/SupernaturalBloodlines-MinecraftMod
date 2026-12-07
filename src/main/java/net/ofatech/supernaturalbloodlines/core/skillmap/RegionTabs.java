package net.ofatech.supernaturalbloodlines.core.skillmap;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.ToIntFunction;
import org.jetbrains.annotations.Nullable;

/**
 * The header's tabs: one per region, each its icon, its name (when the row has room) and the player's credits of that region's kind of point, so the credits are
 * the buttons (clicking one goes to the region's tree). A region the player has no credits of (another kind's preview) shows no number. Pure.
 */
public final class RegionTabs {
    private RegionTabs() {
    }

    /**
     * @param named   the label with the name: "Vampire 0", or "Hunter" with no credits
     * @param compact the label without it: "0", or "" with no credits (the icon alone)
     * @param credit  the player's credits of this region's kind, or null when they have none of that kind
     */
    public record Tab(Region region, String named, String compact, @Nullable Integer credit, boolean preview) {
    }

    public static List<Tab> build(Map<PointKind, Integer> credits, Map<Region, RegionAccess.Access> access, Function<Region, String> name) {
        List<Tab> out = new ArrayList<>();
        for (Region r : Region.values()) {
            RegionAccess.Access a = access.getOrDefault(r, RegionAccess.Access.ABSENT);
            if (a == RegionAccess.Access.ABSENT) {
                continue;
            }
            Integer credit = credits.get(PointKind.valueOf(r.name()));
            out.add(new Tab(r, credit == null ? name.apply(r) : name.apply(r) + " " + credit, credit == null ? "" : String.valueOf(credit), credit, a == RegionAccess.Access.PREVIEW));
        }
        return out;
    }

    /** Names when every tab fits {@code maxW}, else icon and number only; {@code chrome} is the icon and padding of one tab. */
    public static CreditsLayout.Result layout(List<Tab> tabs, int maxW, int gap, int chrome, ToIntFunction<String> measure) {
        List<Integer> named = new ArrayList<>();
        List<Integer> compact = new ArrayList<>();
        for (Tab t : tabs) {
            named.add(chrome + measure.applyAsInt(t.named()));
            compact.add(chrome + (t.compact().isEmpty() ? 0 : measure.applyAsInt(t.compact())));
        }
        return CreditsLayout.choose(maxW, gap, named, compact);
    }
}
