package net.ofatech.supernaturalbloodlines.core.raceform;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Which bone of a creature model is its hand. A model that has a bone made to hold an item (Tensura's {@code rightItem}) is read first because it sits on the
 * arm bone that swings, then a hand bone, then an arm bone. Names are compared without case, digits, separators or word order ({@code arm_right},
 * {@code RightArm}). Armor, wing and leg bones are none of these.
 */
public final class HandBones {
    public enum Kind { ITEM, HAND, ARM }

    public record Pick(String name, Kind kind) {
    }

    private HandBones() {
    }

    public static Optional<Pick> pick(Collection<String> bones, boolean left) {
        String side = left ? "left" : "right";
        String initial = left ? "l" : "r";
        for (Kind kind : Kind.values()) {
            List<String> accepted = accepted(kind, side, initial);
            for (String bone : bones) {
                if (accepted.contains(normal(bone))) {
                    return Optional.of(new Pick(bone, kind));
                }
            }
        }
        return Optional.empty();
    }

    private static final List<List<String>> HEADS = List.of(List.of("head"), List.of("rotatinghead", "rotatedhead"), List.of("jaw"), List.of("mouth"), List.of("neck"));

    /** The bone a head carries an item on (a mouth or a beak): a head bone, else a jaw, a mouth, or the neck a body made of neck and body has its head on. */
    public static Optional<String> head(Collection<String> bones) {
        for (List<String> accepted : HEADS) {
            for (String bone : bones) {
                if (accepted.contains(normal(bone))) {
                    return Optional.of(bone);
                }
            }
        }
        return Optional.empty();
    }

    /** The bone is an arm bone of that side (not a hand or item bone, not a lower arm: {@code RightArmLower} is no arm, {@code RightForeArm} is). */
    public static boolean isArm(String bone, boolean left) {
        return accepted(Kind.ARM, left ? "left" : "right", left ? "l" : "r").contains(normal(bone));
    }

    private static List<String> accepted(Kind kind, String side, String initial) {
        return switch (kind) {
            case ITEM -> List.of(side + "item", "item" + side, side + "handitem", "handitem" + side);
            case HAND -> List.of(side + "hand", "hand" + side, initial + "hand", "hand" + initial);
            case ARM -> List.of(side + "arm", "arm" + side, side + "forearm", "forearm" + side, side + "lowerarm", "lowerarm" + side, initial + "arm", "arm" + initial);
        };
    }

    private static String normal(String name) {
        return name.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z]", "");
    }
}
