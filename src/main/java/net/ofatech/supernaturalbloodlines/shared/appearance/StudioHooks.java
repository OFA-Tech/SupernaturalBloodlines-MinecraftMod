package net.ofatech.supernaturalbloodlines.shared.appearance;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;

/** What the race-forms part tells the studio, without the studio naming the part: the pieces the viewer can hide, now. Empty with the part off. */
public final class StudioHooks {
    private static volatile Supplier<List<String>> pieces = List::of;

    private static volatile Function<UUID, Optional<LivingEntity>> bodies = id -> Optional.empty();

    private static volatile Function<UUID, Optional<net.ofatech.supernaturalbloodlines.core.raceform.FaceMap>> faces = id -> Optional.empty();

    /**
     * The viewer's race's own pieces (names, in the race's order) and whether its true form already has a human body; what the gallery's tiles start from.
     *
     * @param bodyName what the true form is drawn as when it is a creature or one of our bodies (the true-form note names it); empty otherwise
     * @param tree every catalog piece worn anywhere in the race's whole evolution tree (every branch, the races merged into them): what the gallery offers
     * @param drawnAsBody the true form is drawn now as a body (a creature copy, the look's body of ours, or one picked in its Body slot): the race forms' own test, the one
     *                    its draw uses
     */
    public record RacePieces(List<String> names, boolean humanBodied, Component bodyName, List<String> tree, String raceId, boolean drawnAsBody) {
        public static final RacePieces NONE = new RacePieces(List.of(), false, Component.empty(), List.of());

        public RacePieces(List<String> names, boolean humanBodied, Component bodyName, List<String> tree, String raceId) {
            this(names, humanBodied, bodyName, tree, raceId, !humanBodied);
        }

        public RacePieces(List<String> names, boolean humanBodied, Component bodyName, List<String> tree) {
            this(names, humanBodied, bodyName, tree, "");
        }

        public RacePieces(List<String> names, boolean humanBodied, Component bodyName) {
            this(names, humanBodied, bodyName, names);
        }

        public RacePieces(List<String> names, boolean humanBodied) {
            this(names, humanBodied, Component.empty());
        }

        /** The true form is drawn on the player's own body, so its pieces can be picked there; false when a creature or a body of ours is drawn instead. */
        public boolean trueOnPlayer() {
            return !drawnAsBody;
        }
    }

    private static volatile Supplier<RacePieces> race = () -> RacePieces.NONE;

    private StudioHooks() {
    }

    /** The race-forms draw installs how to read the viewer's race's pieces. */
    public static void installRace(Supplier<RacePieces> supplier) {
        race = supplier == null ? () -> RacePieces.NONE : supplier;
    }

    /** The pieces of the viewer's race; none with the race forms part off. */
    public static RacePieces racePieces() {
        try {
            return race.get();
        } catch (RuntimeException | LinkageError e) {
            return RacePieces.NONE;
        }
    }

    /** The race-forms draw installs how to read what was found on a player's skin (the Face fit section shows it). */
    public static void installFaces(Function<UUID, Optional<net.ofatech.supernaturalbloodlines.core.raceform.FaceMap>> f) {
        faces = f == null ? id -> Optional.empty() : f;
    }

    /** What was found on this player's skin; empty with the race forms part off or a skin not read yet. */
    public static Optional<net.ofatech.supernaturalbloodlines.core.raceform.FaceMap> faceOf(UUID player) {
        try {
            return faces.apply(player);
        } catch (RuntimeException | LinkageError e) {
            return Optional.empty();
        }
    }

    /** What is on this player's face as the world draws it: what was found on the skin with the player's Face fit applied (the one every face mark is painted from). */
    public static Optional<net.ofatech.supernaturalbloodlines.core.raceform.FaceMap> fittedFaceOf(UUID player, net.ofatech.supernaturalbloodlines.core.appearance.FaceFit fit) {
        return faceOf(player).map(found -> found.fitted(fit));
    }

    private static volatile Function<UUID, Optional<net.ofatech.supernaturalbloodlines.core.raceform.FaceView>> faceViews = id -> Optional.empty();

    /** The race-forms draw installs how to build the picture of a player's head front that the Face fit section shows. */
    public static void installFaceViews(Function<UUID, Optional<net.ofatech.supernaturalbloodlines.core.raceform.FaceView>> f) {
        faceViews = f == null ? id -> Optional.empty() : f;
    }

    /** The head front of this player as drawn now with their fit, our marks and Vampirism's eyes and fangs; empty with the race forms part off or a skin not read yet. */
    public static Optional<net.ofatech.supernaturalbloodlines.core.raceform.FaceView> faceView(UUID player) {
        try {
            return faceViews.apply(player);
        } catch (RuntimeException | LinkageError e) {
            return Optional.empty();
        }
    }

    /** The race-forms draw installs how to find the creature copy standing in for a player (to size the preview). */
    public static void installBodies(Function<UUID, Optional<LivingEntity>> f) {
        bodies = f == null ? id -> Optional.empty() : f;
    }

    public static Optional<LivingEntity> bodyOf(UUID player) {
        return bodies.apply(player);
    }

    private static volatile Function<UUID, Optional<Float>> sizes = id -> Optional.empty();

    /** The race-forms draw installs how tall one of our own bodies drawn in place of a player stands (blocks), so the big preview can fit it. */
    public static void installBodySizes(Function<UUID, Optional<Float>> f) {
        sizes = f == null ? id -> Optional.empty() : f;
    }

    /** The height of the body of ours standing in for this player, if there is one. */
    public static Optional<Float> bodySizeOf(UUID player) {
        return sizes.apply(player);
    }

    public static void installPieces(Supplier<List<String>> supplier) {
        pieces = supplier == null ? List::of : supplier;
    }

    /** The pieces of the viewer's race that show in a human-like form, so the ones a toggle changes something for. */
    public static List<String> hideablePieces() {
        try {
            return pieces.get();
        } catch (RuntimeException | LinkageError e) {
            return List.of();
        }
    }
}
