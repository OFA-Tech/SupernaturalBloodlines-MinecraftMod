package net.ofatech.supernaturalbloodlines.parts.raceforms;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * When the form service recomputes: on login, respawn, clone and dimension change, and every {@value #PERIOD} ticks, which also catches a race
 * change (ManasCore fires no event for it that this part could rely on).
 */
public final class FormEvents {
    static final int PERIOD = 20;

    private FormEvents() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.register(new FormEvents());
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        refresh(e.getEntity());
        if (e.getEntity() instanceof ServerPlayer p) {
            net.ofatech.supernaturalbloodlines.parts.raceforms.net.FormNet.send(p, null, true);
        }
    }

    @SubscribeEvent
    public void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        refresh(e.getEntity());
    }

    @SubscribeEvent
    public void onClone(PlayerEvent.Clone e) {
        refresh(e.getEntity());
    }

    @SubscribeEvent
    public void onDimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        refresh(e.getEntity());
    }

    @SubscribeEvent
    public void onTick(PlayerTickEvent.Post e) {
        if (e.getEntity() instanceof ServerPlayer p && p.tickCount % PERIOD == 0) {
            FormService.refresh(p);
        }
    }

    private static void refresh(net.minecraft.world.entity.player.Player p) {
        if (p instanceof ServerPlayer sp) {
            FormService.refresh(sp);
        }
    }
}
