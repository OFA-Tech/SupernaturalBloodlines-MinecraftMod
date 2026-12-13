package net.ofatech.supernaturalbloodlines.parts.hud.bite;

import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.event.ActionEvent;
import de.teamlapen.vampirism.api.event.BloodDrinkEvent;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.ofatech.supernaturalbloodlines.shared.appearance.FlareService;

/**
 * Vampirism's side of the flare ({@link FlareService}): every Vampirism and Werewolves action started (both go through Vampirism's action event, from their own keys or
 * ours), every sip of Vampirism's feeding, and a vampire's blood bar for hunger. Registered only with Vampirism.
 */
public final class VampirismFlare {
    private VampirismFlare() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, true, ActionEvent.ActionActivatedEvent.class, e -> {
            if (!e.isCanceled() && e.getFactionPlayer().asEntity() instanceof ServerPlayer sp) {
                FlareService.used(sp);
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, true, BloodDrinkEvent.PlayerDrinkBloodEvent.class, e -> {
            if (e.getVampire().getRepresentingEntity() instanceof ServerPlayer sp) {
                FlareService.used(sp);
            }
        });
        FlareService.werewolfFaction = p -> {
            var faction = VampirismAPI.factionPlayerHandler(p).getCurrentFaction();
            return faction != null && "werewolves:werewolf".equals(String.valueOf(faction.getID()));
        };
        FlareService.vampireBlood = p -> {
            var vampire = VampirismAPI.vampirePlayer(p);
            return vampire.getLevel() > 0 ? vampire.getBloodStats().getBloodLevel() : -1;
        };
    }
}
