package net.ofatech.supernaturalbloodlines.core.appearance;

import java.util.List;
import java.util.Optional;
import net.ofatech.supernaturalbloodlines.core.appearance.PreviewPlacement.Box;

/**
 * Where the model panel of the open race card is on the Great Sage mod's race carousel (0.0.7.1), which replaces Tensura's race screen with its own card
 * screen: the numbers are the ones its {@code RaceCarousel.render/open} use, so the preview lands on the panel that mod draws the player's own skin in.
 * Pure; coordinates are scaled GUI pixels.
 */
public final class SceneCardLayout {
    private SceneCardLayout() {
    }

    /** The race the carousel has in front: the nearest one to its scroll position, or -1 when there is none. */
    public static int focused(float position, int count) {
        if (count <= 0) {
            return -1;
        }
        return Math.max(0, Math.min(count - 1, Math.round(position)));
    }

    /** The panel of the open card, or empty when the carousel sits between two races (no card is open then). */
    public static Optional<Box> modelPanel(int screenW, int screenH, float position, int count) {
        int index = focused(position, count);
        if (index < 0 || Math.abs(index - position) >= 0.5f) {
            return Optional.empty();
        }
        float w = Math.min(screenW * 0.34f, screenH * 0.52f);
        float h = w * 1.62f;
        float x0 = screenW / 2f - w / 2f + (index - position) * w;
        float y0 = screenH * 0.5f - h / 2f;
        float pad = w * 0.055f;
        int left = (int) (x0 + pad);
        int top = (int) (y0 + pad + 14f);
        int bottom = (int) (y0 + h - pad - 17f - 6f);
        return Optional.of(new Box(left, top, (int) (w * 0.4f), bottom - top));
    }

    /** How a model is drawn in a slot: pixels per block, and the height offset (blocks) that puts the middle of its box on the slot's middle. */
    public record Fit(int scale, float yOffset) {
    }

    /**
     * The scale that makes the model's box fill 90% of the slot on its tighter side, and the offset to hand {@code renderEntityInInventoryFollowsMouse}, which
     * centres on half of the height of the entity it is given ({@code drawnHeight}) rather than of the model that is really shown ({@code bbHeight}).
     */
    public static Fit fit(int slotW, int slotH, float bbWidth, float bbHeight, float drawnHeight) {
        float h = Math.max(0.3f, bbHeight);
        // the box leaves out what is really drawn: a humanoid's arms reach past its width and horns, ears and halos stand over its head
        float seenW = Math.max(Math.max(0.3f, bbWidth), h * ARM_SPAN);
        float seenH = h * HEADROOM;
        int scale = Math.max(4, (int) Math.min(slotH * FILL / seenH, slotW * FILL / seenW));
        return new Fit(scale, (h - drawnHeight) / 2f);
    }

    /** How wide a standing humanoid is drawn, arms included, against its height. */
    static final float ARM_SPAN = 0.55f;
    /** Room over the box for pieces worn on the head. */
    static final float HEADROOM = 1.2f;
    /** How much of the slot the drawn model fills on its tighter side. */
    static final float FILL = 0.8f;

    /** The panel shared by the shots: a lone shot takes it all, two put the true form big on top and the second one small under it. */
    public static List<Box> split(Box panel, int shots) {
        if (shots <= 0) {
            return List.of();
        }
        if (shots == 1) {
            return List.of(panel);
        }
        int main = panel.h() * 62 / 100;
        int gap = 2;
        return List.of(new Box(panel.x(), panel.y(), panel.w(), main), new Box(panel.x(), panel.y() + main + gap, panel.w(), panel.h() - main - gap));
    }
}
