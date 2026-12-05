package net.ofatech.supernaturalbloodlines.parts.raceforms.aside;

import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.VampirismRegistries;
import de.teamlapen.vampirism.api.entity.player.actions.IActionHandler;
import de.teamlapen.vampirism.api.entity.player.actions.ILastingAction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;

/**
 * Whether the player's Vampirism Disguise is showing, which this mod does not draw over. Best effort on the client: the action state of another player may
 * not be synced to this client, and then "not disguised" is the answer (the form is drawn). Vampirism is only linked when it is installed.
 */
public final class DisguiseAside {
    private static final ResourceLocation DISGUISE = ResourceLocation.fromNamespaceAndPath("vampirism", "disguise_vampire");

    private DisguiseAside() {
    }

    public static boolean active(Player p) {
        return ModList.get().isLoaded("vampirism") && Impl.active(p);
    }

    /** Own class so Vampirism is only linked when it is installed. */
    private static final class Impl {
        @SuppressWarnings({"unchecked", "rawtypes"})
        static boolean active(Player p) {
            if (!(VampirismRegistries.ACTION.get().get(DISGUISE) instanceof ILastingAction disguise)) {
                return false;
            }
            return VampirismAPI.factionPlayerHandler(p).getCurrentFactionPlayer().map(fp -> ((IActionHandler) fp.getActionHandler()).isActionActive(disguise)).orElse(false);
        }
    }
}
