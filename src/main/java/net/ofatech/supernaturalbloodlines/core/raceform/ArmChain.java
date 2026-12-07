package net.ofatech.supernaturalbloodlines.core.raceform;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Which bones of a GeckoLib creature are drawn as its arm in the first person: the arm bone (the highest arm bone above the creature's hand bone, see
 * {@link HandBones}) and everything under it, armor bones left out (the armor layer draws those). No hand or no arm bone above it: no chain, and the caller
 * keeps the coloured player arm.
 */
public final class ArmChain {
    public record Chain(String root, Set<String> bones) {
    }

    private ArmChain() {
    }

    /** @param parents bone name to its parent's name (null for a top bone), in the model's own order */
    public static Optional<Chain> select(Map<String, String> parents, boolean left) {
        Optional<HandBones.Pick> hand = HandBones.pick(parents.keySet(), left);
        if (hand.isEmpty()) {
            return Optional.empty();
        }
        String root = null;
        String at = hand.get().name();
        for (int steps = 0; at != null; steps++) {
            if (steps > parents.size()) {
                return Optional.empty();
            }
            if (HandBones.isArm(at, left)) {
                root = at;
            }
            at = parents.get(at);
        }
        if (root == null) {
            return Optional.empty();
        }
        Map<String, List<String>> children = new LinkedHashMap<>();
        parents.forEach((name, parent) -> {
            if (parent != null) {
                children.computeIfAbsent(parent, k -> new java.util.ArrayList<>()).add(name);
            }
        });
        Set<String> bones = new LinkedHashSet<>();
        Set<String> seen = new HashSet<>();
        Deque<String> todo = new ArrayDeque<>(List.of(root));
        while (!todo.isEmpty()) {
            String bone = todo.pop();
            if (!seen.add(bone) || armor(bone)) {
                continue;
            }
            bones.add(bone);
            todo.addAll(children.getOrDefault(bone, List.of()));
        }
        return Optional.of(new Chain(root, bones));
    }

    /**
     * An armor, saddle or carried-gear bone (a war gnome's shield and sword, its cloth): the creature's armor layer owns the first, and none of them is the
     * arm. The vanilla item in the player's hand is the first-person gear.
     */
    public static boolean armor(String bone) {
        String n = bone.toLowerCase(Locale.ROOT);
        return GEAR.stream().anyMatch(n::contains);
    }

    private static final List<String> GEAR = List.of("armor", "armour", "saddle", "shield", "sword", "weapon", "cloth", "cape");
}
