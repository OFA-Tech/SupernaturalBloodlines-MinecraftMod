package net.ofatech.supernaturalbloodlines.core.skillmap;

import java.util.List;
import java.util.function.ToIntFunction;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.LabelFit;

/** Text and spacing rules of the skill map's details panel, so no line of it runs past the panel and the big icon is never cut by its top. Pure. */
public final class PanelText {
    /** The big icon's disc: its centre, the glow round it, and the least space above the glow. */
    public static final int ICON_CENTER_Y = 52, ICON_GLOW = 31, ICON_PAD = 8;

    private PanelText() {
    }

    /** "Passive · Supernatural": the kind of node and who it belongs to; the point type is in the cost line. */
    public static String kindLine(String kind, String source) {
        return kind + " \u00b7 " + source;
    }

    /** {@code text} in as many lines as it takes, each at most {@code width} wide (a word wider than that is cut with an ellipsis); never empty. */
    public static List<String> lines(String text, int width, ToIntFunction<String> measure) {
        return LabelFit.wrapWords(text, width, measure);
    }
}
