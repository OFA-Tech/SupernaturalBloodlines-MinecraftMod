package net.ofatech.supernaturalbloodlines.shared.supernatural;

import java.util.function.BiConsumer;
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
    private static volatile BiConsumer<ServerPlayer, LivingEntity> feed = (p, victim) -> {
    };

    private HybridFeed() {
    }

    public static void set(Predicate<Player> isHybrid, BiConsumer<ServerPlayer, LivingEntity> feeder) {
        hybrid = isHybrid;
        feed = feeder;
    }

    public static boolean isHybrid(Player p) {
        return hybrid.test(p);
    }

    /** {@code p} bit {@code victim}: human-like blood lasts longer than an animal's. */
    public static void feed(ServerPlayer p, LivingEntity victim) {
        feed.accept(p, victim);
    }
}
