package net.ofatech.supernaturalbloodlines.shared.raceform;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.player.Player;
import net.ofatech.supernaturalbloodlines.core.raceform.ArmBox;

/**
 * How a worn ring gets onto a creature copy's hand: the race forms part knows where the hand is, the artifacts part knows which ring a player wears there and
 * how it is drawn, and neither names the other. The artifacts part registers a painter; the race forms part calls {@link #paint} once per hand. Client only.
 */
public final class CopyRings {
    /**
     * Draws the ring the {@code wearer} shows on a hand, if any. {@code poses} is at the ring's centre, in the frame of a vanilla arm part (y points down the
     * arm); {@code arm} is the box of the creature's arm, so the ring is as wide as it; {@code armored} is a chest armor shell on the copy.
     */
    public interface Painter {
        void paint(Player wearer, boolean left, ArmBox arm, boolean armored, PoseStack poses, MultiBufferSource buffers, int light);
    }

    private static final List<Painter> PAINTERS = new CopyOnWriteArrayList<>();

    private CopyRings() {
    }

    public static void register(Painter painter) {
        PAINTERS.add(painter);
    }

    public static boolean any() {
        return !PAINTERS.isEmpty();
    }

    public static void paint(Player wearer, boolean left, ArmBox arm, boolean armored, PoseStack poses, MultiBufferSource buffers, int light) {
        for (Painter p : PAINTERS) {
            p.paint(wearer, left, arm, armored, poses, buffers, light);
        }
    }
}
