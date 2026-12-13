package net.ofatech.supernaturalbloodlines.client;

import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.werewolves.api.entities.player.IWerewolfPlayer;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;
import net.ofatech.supernaturalbloodlines.core.network.EyeColorPayload.Color;

/**
 * When a werewolf's eyes glow outside a Werewolves form (R91): while the wolf is angry, that is the Alpha Roar and anything else that adds a reason here. The eyes
 * themselves are painted in the rank's colour by {@code WolfEyes}; the colour the server last said for each player (the payload) is kept for anyone who asks. Client
 * only: nothing but the payload handler in ModNetwork refers to this class.
 */
public final class EyeColorClient {
    // reasons to glow in human form: the Alpha Roar (task 4) adds its own
    private static final List<Predicate<Player>> GLOW = new CopyOnWriteArrayList<>();

    private EyeColorClient() {}

    public static void set(int playerId, Color color) {
        // the colour is read off the synced wolf state when the eyes are drawn; nothing to keep
    }

    /** Hook for the Roar: {@code roaring} says whether this player glows right now. */
    public static void addGlowCondition(Predicate<Player> roaring) {
        GLOW.add(roaring);
    }

    /** The wolf is angry: a reason added with {@link #addGlowCondition} holds. */
    public static boolean angry(Player p) {
        return GLOW.stream().anyMatch(c -> c.test(p));
    }

    /** Whether Werewolves shows this player in one of its beast forms (beast, survivalist…; not its human form). */
    public static boolean inWerewolfForm(Player p) {
        return ModList.get().isLoaded("werewolves") && WerewolvesForm.transformed(p);
    }

    /** Own class so Werewolves is only linked when it is installed. */
    private static final class WerewolvesForm {
        static boolean transformed(Player p) {
            return VampirismAPI.factionPlayerHandler(p).getCurrentFactionPlayer()
                    // Werewolves' human form (ears and claws) counts as transformed there, but it is the calm form whose eyes the player picks (owner 2026-12-13)
                    .filter(f -> f instanceof IWerewolfPlayer w && w.getForm().isTransformed() && !"human".equalsIgnoreCase(w.getForm().getName())).isPresent();
        }
    }
}
