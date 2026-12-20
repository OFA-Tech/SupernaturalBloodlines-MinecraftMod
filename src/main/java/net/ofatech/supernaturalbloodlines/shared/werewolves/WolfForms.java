package net.ofatech.supernaturalbloodlines.shared.werewolves;

import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.entity.player.actions.IActionHandler;
import de.teamlapen.werewolves.api.entities.player.IWerewolfPlayer;
import de.teamlapen.werewolves.entities.player.werewolf.actions.WerewolfFormAction;
import net.minecraft.world.entity.player.Player;

/** Links Werewolves: call only behind {@code ModList.isLoaded("werewolves")}. Works on either side (the client's action handler follows the synced skills). */
public final class WolfForms {
    private WolfForms() {
    }

    /**
     * Whether {@code p} is a werewolf with a Werewolves form unlocked: what the full moon can force ({@code WerewolfPlayer.onUpdate} picks the last form used,
     * else any unlocked one). shortcut: the last form is not in Werewolves' API, so a last form whose skill was taken away since counts as none; read it if
     * that case is ever met.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static boolean any(Player p) {
        return VampirismAPI.factionPlayerHandler(p).getCurrentFactionPlayer().filter(f -> f instanceof IWerewolfPlayer).map(f -> {
            IActionHandler handler = (IActionHandler) f.getActionHandler();
            return WerewolfFormAction.getAllAction().stream().anyMatch(handler::isActionUnlocked);
        }).orElse(false);
    }
}
