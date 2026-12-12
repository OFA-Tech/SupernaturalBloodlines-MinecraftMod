package net.ofatech.supernaturalbloodlines.parts.raceforms;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.ofatech.supernaturalbloodlines.parts.raceforms.catches.CarvedBodyCatch;
import net.ofatech.supernaturalbloodlines.parts.raceforms.catches.FeastCatch;
import net.ofatech.supernaturalbloodlines.parts.raceforms.catches.MoonBoundCatch;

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
        if (e.getEntity() instanceof ServerPlayer p) {
            RaceChangeReset.firstLogin(p);
            MoonBoundCatch.tick(p);
            CarvedBodyCatch.check(p);
            refresh(p);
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
        if (e.getEntity() instanceof ServerPlayer p) {
            FeastCatch.tick(p);
            if (p.tickCount % PERIOD == 0) {
                MoonBoundCatch.tick(p);
                if (p.tickCount % CarvedBodyCatch.CHECK_TICKS == 0) {
                    CarvedBodyCatch.check(p);
                }
                FormService.refresh(p);
            }
        }
    }

    private static void refresh(net.minecraft.world.entity.player.Player p) {
        if (p instanceof ServerPlayer sp) {
            FormService.refresh(sp);
        }
    }
}
