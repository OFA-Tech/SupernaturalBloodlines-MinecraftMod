package net.ofatech.supernaturalbloodlines.shared.appearance;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.world.entity.LivingEntity;

/** What the race-forms part tells the studio, without the studio naming the part: the pieces the viewer can hide, now. Empty with the part off. */
public final class StudioHooks {
    private static volatile Supplier<List<String>> pieces = List::of;

    private static volatile Function<UUID, Optional<LivingEntity>> bodies = id -> Optional.empty();

    private StudioHooks() {
    }

    /** The race-forms draw installs how to find the creature copy standing in for a player (to size the preview). */
    public static void installBodies(Function<UUID, Optional<LivingEntity>> f) {
        bodies = f == null ? id -> Optional.empty() : f;
    }

    public static Optional<LivingEntity> bodyOf(UUID player) {
        return bodies.apply(player);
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
