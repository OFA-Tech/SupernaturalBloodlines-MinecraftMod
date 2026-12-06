package net.ofatech.supernaturalbloodlines.shared.compat;

import java.util.Optional;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;

/**
 * What our Jade providers may carry from the server to the viewer, and the rules that decide it. Three keys and nothing else: {@link #KEYS} is the whole
 * wire format, the tests hold every provider's output to it, and a value that is the viewer's own business (the cocoon) is read from the viewer's own state.
 * Vanilla types only (rules and tags, not Jade).
 */
public final class JadeShare {
    public static final String BLOOD = "sb_blood";
    public static final String MAX = "sb_max";
    public static final String COCOON_OPEN = "sb_cocoon_open";
    public static final Set<String> KEYS = Set.of(BLOOD, MAX, COCOON_OPEN);

    public record Blood(int blood, int max) {
    }

    private JadeShare() {
    }

    /**
     * Whether the blood of a creature is shown to this viewer: only a vampire sees it, and only on a creature that is not a player (a player's blood, food
     * and race are theirs), with a pool to show.
     */
    public static boolean bloodShown(boolean viewerIsVampire, boolean targetIsPlayer, int max) {
        return viewerIsVampire && !targetIsPlayer && max > 0;
    }

    /** The tag to send for a creature's blood; an empty one when nothing is shown. */
    public static CompoundTag writeBlood(boolean viewerIsVampire, boolean targetIsPlayer, int blood, int max) {
        CompoundTag tag = new CompoundTag();
        if (bloodShown(viewerIsVampire, targetIsPlayer, max)) {
            tag.putInt(BLOOD, Math.max(0, Math.min(blood, max)));
            tag.putInt(MAX, max);
        }
        return tag;
    }

    /** What a received tag says of blood (Jade merges every provider's keys into one tag, so only ours are looked at); empty when it holds no reading. */
    public static Optional<Blood> readBlood(CompoundTag tag) {
        if (!tag.contains(BLOOD) || !tag.contains(MAX)) {
            return Optional.empty();
        }
        int max = tag.getInt(MAX);
        return max > 0 ? Optional.of(new Blood(Math.max(0, Math.min(tag.getInt(BLOOD), max)), max)) : Optional.empty();
    }

    /** The tag for a cocoon: whether the viewer's own human form from it is already open. */
    public static CompoundTag writeCocoon(boolean opened) {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean(COCOON_OPEN, opened);
        return tag;
    }
}
