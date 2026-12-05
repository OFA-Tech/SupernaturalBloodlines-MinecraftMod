package net.ofatech.supernaturalbloodlines.parts.copiedabilities;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.ofatech.supernaturalbloodlines.parts.mimicry.MimicService;

/** When the service looks at a player again: whenever Mimicry refreshes the form, on login, respawn and dimension change, and every second. */
public final class CopiedEvents {
    static final int PERIOD = 20;

    private CopiedEvents() {
    }

    public static void register() {
        MimicService.onChange(CopiedService::refresh);
        NeoForge.EVENT_BUS.register(new CopiedEvents());
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        refresh(e.getEntity());
    }

    @SubscribeEvent
    public void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        refresh(e.getEntity());
    }

    @SubscribeEvent
    public void onDimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        refresh(e.getEntity());
    }

    @SubscribeEvent
    public void onTick(PlayerTickEvent.Post e) {
        if (e.getEntity() instanceof ServerPlayer p && p.tickCount % PERIOD == 0) {
            CopiedService.refresh(p);
            Toggles.tickSecond(p);
        }
    }

    @SubscribeEvent
    public void onDeath(net.neoforged.neoforge.event.entity.living.LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            Toggles.stopAll(p);
        }
    }

    private static void refresh(net.minecraft.world.entity.player.Player p) {
        if (p instanceof ServerPlayer sp) {
            CopiedService.refresh(sp);
        }
    }
}
