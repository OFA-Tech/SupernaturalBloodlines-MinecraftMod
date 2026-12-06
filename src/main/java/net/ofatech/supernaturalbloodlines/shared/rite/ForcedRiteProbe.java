package net.ofatech.supernaturalbloodlines.shared.rite;

import java.util.function.Predicate;
import net.minecraft.world.entity.LivingEntity;

/** What the species rites part cannot see itself: whether someone stands inside a closed Mountain Ash ring (the artifacts part sets it, R482, R516). */
public final class ForcedRiteProbe {
    private static volatile Predicate<LivingEntity> ring = e -> false;

    private ForcedRiteProbe() {
    }

    public static void setRing(Predicate<LivingEntity> probe) {
        ring = probe;
    }

    public static boolean inClosedRing(LivingEntity e) {
        return ring.test(e);
    }
}
