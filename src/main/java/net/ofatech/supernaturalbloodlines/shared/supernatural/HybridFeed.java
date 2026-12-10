package net.ofatech.supernaturalbloodlines.shared.supernatural;

import java.util.function.Predicate;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Feeding a hybrid type's blood thirst by a bite (R110 row 3). The species part installs it; without it no one is a hybrid here and
 * feeding does nothing, so the HUD's Bite never offers it.
 */
public final class HybridFeed {
    public static final int MAX_THIRST = 20;

    private static volatile Predicate<Player> hybrid = p -> false;
    /** Feeds {@code p} {@code thirst} blood from {@code victim}. */
    @FunctionalInterface
    public interface Feeder {
        void feed(ServerPlayer p, LivingEntity victim, int thirst);
    }

    /** Thirst a bite gives per blood it takes: 2 blood gave 5 before, so a bite gives only for what it really took (owner 2026-12-10). */
    public static int thirstFor(int bloodTaken) {
        return Math.round(bloodTaken * 2.5f);
    }

    private static volatile Feeder feed = (p, victim, thirst) -> {
    };

    private HybridFeed() {
    }

    public static void set(Predicate<Player> isHybrid, Feeder feeder) {
        hybrid = isHybrid;
        feed = feeder;
    }

    public static boolean isHybrid(Player p) {
        return hybrid.test(p);
    }

    /** {@code p} took {@code bloodTaken} blood from {@code victim}: human-like blood lasts longer than an animal's. */
    public static void feed(ServerPlayer p, LivingEntity victim, int bloodTaken) {
        feed.feed(p, victim, thirstFor(bloodTaken));
    }
}
