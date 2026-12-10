package net.ofatech.supernaturalbloodlines.shared.species;

import java.util.function.Function;
import net.minecraft.world.entity.player.Player;

/**
 * The id of a player's Tensura race, for the parts that must stay free of Tensura (the species part's rite kinds, plan 19d). Installed by species_tensura;
 * without it every player has no race ({@code ""}).
 */
public final class TensuraRaceId {
    private static volatile Function<Player, String> source = p -> "";
    private static volatile Function<Player, net.minecraft.network.chat.Component> name = p -> null;
    private static volatile java.util.function.Predicate<net.minecraft.server.level.ServerPlayer> humanLike = p -> true;

    private TensuraRaceId() {
    }

    public static void install(Function<Player, String> reader) {
        source = reader == null ? p -> "" : reader;
    }

    /** A test seam: installs {@code reader} and returns the one it replaced. */
    public static Function<Player, String> swap(Function<Player, String> reader) {
        Function<Player, String> old = source;
        install(reader);
        return old;
    }

    /** The display name of the player's Tensura race (client or server: Tensura syncs the race), or null without one. */
    public static void installName(Function<Player, net.minecraft.network.chat.Component> reader) {
        name = reader == null ? p -> null : reader;
    }

    /** Server only: whether the player's race may take a bloodline (R361, the world's admin list included). */
    public static void installHumanLike(java.util.function.Predicate<net.minecraft.server.level.ServerPlayer> check) {
        humanLike = check == null ? p -> true : check;
    }

    @org.jetbrains.annotations.Nullable
    public static net.minecraft.network.chat.Component name(Player p) {
        return name.apply(p);
    }

    public static boolean humanLike(net.minecraft.server.level.ServerPlayer p) {
        return humanLike.test(p);
    }

    public static String of(Player p) {
        String id = source.apply(p);
        return id == null ? "" : id;
    }
}
