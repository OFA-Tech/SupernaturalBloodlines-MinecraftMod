package net.ofatech.supernaturalbloodlines.shared.teleport;

import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.ofatech.supernaturalbloodlines.shared.supernatural.WorldNowHook;

/**
 * When a teleport that is not ours (a Waystones warp, compat wave 1, R624) is refused: while the player is in a boss fight or an Alpha Trial, in a rite that
 * is running, or when it would cross a closed Mountain Ash ring for a creature the ash holds. The decision is {@link #decide}; the facts come from the part
 * that knows each ({@link #riteSource}, {@link #ashSource}; the bosses and the trial through {@link WorldNowHook}). Without a part, its fact is false.
 */
public final class TeleportGuard {
    public enum Why {
        BOSS_FIGHT("boss_fight"), RITE("rite"), ASH_RING("ash_ring");

        private final String key;

        Why(String key) {
            this.key = key;
        }

        /** The translation key of the line the player is told. */
        public String line() {
            return "supernaturalbloodlines.teleport.refused." + key;
        }
    }

    /** What the guard weighs about one player and one destination. */
    public record Facts(boolean exempt, boolean bossFight, boolean midRite, boolean crossesAsh) {
    }

    @FunctionalInterface
    public interface AshSource {
        /** Whether the player is ash bound and the move to {@code to} in {@code level} crosses (leaves, enters or ends on) a closed ring. */
        boolean crosses(ServerPlayer player, ServerLevel level, Vec3 to);
    }

    private static volatile Predicate<ServerPlayer> riteSource = p -> false;
    private static volatile AshSource ashSource = (p, level, to) -> false;

    private TeleportGuard() {
    }

    public static void setRiteSource(Predicate<ServerPlayer> source) {
        riteSource = source == null ? p -> false : source;
    }

    /** The installed source, so a test can put it back after it swapped its own. */
    public static Predicate<ServerPlayer> riteSource() {
        return riteSource;
    }

    public static void setAshSource(AshSource source) {
        ashSource = source == null ? (p, level, to) -> false : source;
    }

    /** The one decision: why the teleport is refused, in this order, or empty. A creative or spectator player is never refused. */
    public static Optional<Why> decide(Facts f) {
        if (f.exempt()) {
            return Optional.empty();
        }
        if (f.bossFight()) {
            return Optional.of(Why.BOSS_FIGHT);
        }
        if (f.midRite()) {
            return Optional.of(Why.RITE);
        }
        return f.crossesAsh() ? Optional.of(Why.ASH_RING) : Optional.empty();
    }

    /** The facts of {@code player} going to {@code to} in {@code level}, read from the parts. */
    public static Optional<Why> check(ServerPlayer player, ServerLevel level, Vec3 to) {
        boolean exempt = player.isCreative() || player.isSpectator();
        if (exempt) {
            return Optional.empty();
        }
        WorldNowHook.Flags now = WorldNowHook.of(player);
        boolean boss = now.bossNear() == WorldNowHook.BossNear.STANDING || now.trial() == WorldNowHook.Flags.TRIAL_RUNNING;
        return decide(new Facts(false, boss, riteSource.test(player), ashSource.crosses(player, level, to)));
    }
}
