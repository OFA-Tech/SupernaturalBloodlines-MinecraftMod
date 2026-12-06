package net.ofatech.supernaturalbloodlines.core.hud;

import java.util.ArrayList;
import java.util.List;
import org.jetbrains.annotations.Nullable;

/**
 * One small square per mode along the top of a slot's icon, the current mode lit: where each goes. The row sits inside the icon's width (the 16 px the slot art
 * leaves between its 3 px margins), centred, 2 px high. Squares are 2 px wide with a 1 px gap, narrowing to 1 px with no gap for a skill with many modes; past
 * what fits the row shows the modes around the current one, so the lit square is always there. Pure.
 */
public final class ModePips {
    public static final int ROOM = 16;
    private static final int MARGIN = 3;
    private static final int HEIGHT = 2;

    public record Pip(int x, int y, int w, int h, boolean current) {
    }

    private ModePips() {
    }

    public static List<Pip> layout(HudLayout.Box slot, @Nullable ModeList modes) {
        if (modes == null) {
            return List.of();
        }
        int n = modes.count();
        int w = 2;
        int gap = 1;
        if (n * w + (n - 1) * gap > ROOM) {
            w = 1;
        }
        if (n * w + (n - 1) * gap > ROOM) {
            gap = 0;
        }
        int shown = Math.min(n, ROOM / (w + gap));
        int first = Math.max(0, Math.min(modes.current() - shown / 2, n - shown));
        int row = shown * w + (shown - 1) * gap;
        int x = slot.x() + MARGIN + (ROOM - row) / 2;
        List<Pip> out = new ArrayList<>();
        for (int i = 0; i < shown; i++) {
            out.add(new Pip(x + i * (w + gap), slot.y() + 1, w, HEIGHT, first + i == modes.current()));
        }
        return out;
    }
}
