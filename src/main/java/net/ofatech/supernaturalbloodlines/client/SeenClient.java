package net.ofatech.supernaturalbloodlines.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.ofatech.supernaturalbloodlines.core.boss.CloakAccess;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.BodyRender;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.FormLooks;
import net.ofatech.supernaturalbloodlines.shared.compat.SeenAs;

/**
 * How the local player sees another player, from what this client already draws: the creature copy, a body of ours, the invisible flag and the synced cloak.
 * The one place the optional compats (a radar, Jade, Ping Wheel) read it; they never read the race, the form or the mimic themselves. Client only.
 */
public final class SeenClient {
    private SeenClient() {
    }

    public static SeenAs of(Player target) {
        Player viewer = Minecraft.getInstance().player;
        boolean drawnAsCreature = BodyRender.copyOf(target.getUUID()).isPresent() || FormLooks.of(target.getUUID()).map(e -> e.model().isPresent()).orElse(false);
        return SeenAs.of(target == viewer, drawnAsCreature, viewer != null && target.isInvisibleTo(viewer), CloakAccess.cloaked(target));
    }
}
