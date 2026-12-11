package net.ofatech.supernaturalbloodlines.shared.supernatural;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/**
 * R613: a hybrid's human-form bite does not go through Vampirism's feeding event, which is where the BLOOD skills (Keen Fangs, Predator's Thirst) run. The
 * supernatural part installs them here; without it the bite gives the blood it took.
 */
public final class HybridBiteSkills {
    /** The blood the bite counts for once the skills have had their say. */
    @FunctionalInterface
    public interface Skills {
        int blood(ServerPlayer p, LivingEntity victim, int taken);
    }

    private static volatile Skills skills = (p, victim, taken) -> taken;

    private HybridBiteSkills() {
    }

    public static void set(Skills installed) {
        skills = installed;
    }

    /** {@code p} took {@code taken} blood from {@code victim} in human form: what it counts for after Keen Fangs and Predator's Thirst. */
    public static int blood(ServerPlayer p, LivingEntity victim, int taken) {
        return skills.blood(p, victim, taken);
    }
}
