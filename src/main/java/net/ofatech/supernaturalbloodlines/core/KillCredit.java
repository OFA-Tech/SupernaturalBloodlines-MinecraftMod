package net.ofatech.supernaturalbloodlines.core;

import java.util.List;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import org.jetbrains.annotations.Nullable;

/**
 * The player behind an ordinary creature's death: the attacker, the victim's kill credit when the blow names nobody, or a pet's owner (by uuid, server-wide).
 * Vanilla only, as it runs without Vampirism: a minion's kill credits nobody here. The bosses (Vampirism present) use {@code Deals.playerBehind}, which also
 * follows a minion to its lord. A change to the pet-owner rule goes in both.
 */
public final class KillCredit {
    /** GameTests: the players to look in instead of the server's (fake players are in no player list). */
    private static volatile @Nullable List<ServerPlayer> testPlayers;

    private KillCredit() {
    }

    public static @Nullable ServerPlayer playerOf(DamageSource s) {
        return playerOf(s, null);
    }

    public static @Nullable ServerPlayer playerOf(DamageSource s, @Nullable LivingEntity victim) {
        Entity who = s.getEntity();
        if (who == null && victim != null) {
            who = victim.getKillCredit();
        }
        if (who instanceof OwnableEntity pet && who.getServer() != null) {
            UUID owner = pet.getOwnerUUID();
            who = owner == null ? null : online(who.getServer(), owner);
        }
        return who instanceof ServerPlayer p ? p : null;
    }

    public static @Nullable ServerPlayer online(MinecraftServer server, UUID id) {
        List<ServerPlayer> t = testPlayers;
        return t == null ? server.getPlayerList().getPlayer(id) : t.stream().filter(p -> p.getUUID().equals(id)).findFirst().orElse(null);
    }

    public static List<? extends ServerPlayer> playersIn(ServerLevel level) {
        List<ServerPlayer> t = testPlayers;
        return t == null ? level.players() : t.stream().filter(p -> p.level() == level).toList();
    }

    public static void overridePlayers(@Nullable List<ServerPlayer> players) {
        testPlayers = players;
    }
}
