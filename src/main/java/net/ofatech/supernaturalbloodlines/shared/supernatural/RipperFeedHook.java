package net.ofatech.supernaturalbloodlines.shared.supernatural;

import java.util.function.BiConsumer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/**
 * A bite that does not go through Vampirism's feeding event (the HUD's hybrid bite) is still a feed for a Ripper (R391). The species part installs the
 * rule; without it the bite is what it always was.
 */
public final class RipperFeedHook {
    private static volatile BiConsumer<ServerPlayer, LivingEntity> bite = (p, victim) -> {
    };

    private RipperFeedHook() {
    }

    public static void set(BiConsumer<ServerPlayer, LivingEntity> feeder) {
        bite = feeder;
    }

    public static void bite(ServerPlayer p, LivingEntity victim) {
        bite.accept(p, victim);
    }
}
