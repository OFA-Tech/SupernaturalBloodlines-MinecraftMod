package net.ofatech.supernaturalbloodlines.parts.raceforms.aside;

import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.werewolves.api.entities.player.IWerewolfPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;

/** Whether Werewolves shows this player in a werewolf form, which this mod does not draw over. Werewolves is only linked when it is installed. */
public final class WerewolfAside {
    private WerewolfAside() {
    }

    public static boolean transformed(Player p) {
        return ModList.get().isLoaded("werewolves") && Impl.transformed(p);
    }

    /** Own class so Werewolves is only linked when it is installed. */
    private static final class Impl {
        static boolean transformed(Player p) {
            return VampirismAPI.factionPlayerHandler(p).getCurrentFactionPlayer()
                    .filter(f -> f instanceof IWerewolfPlayer w && w.getForm().isTransformed()).isPresent();
        }
    }
}
