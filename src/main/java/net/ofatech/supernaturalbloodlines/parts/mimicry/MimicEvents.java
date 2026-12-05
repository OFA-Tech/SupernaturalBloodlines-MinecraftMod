package net.ofatech.supernaturalbloodlines.parts.mimicry;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicState;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicView;
import net.ofatech.supernaturalbloodlines.shared.mimicry.MimicSaved;
import net.minecraft.core.registries.BuiltInRegistries;

/**
 * When the service looks at a player again: login, respawn, clone and dimension change, and every {@value #PERIOD} ticks (which also catches a lost
 * skill). A death ends the form but keeps the book and the last form. Monsters leave a player who is of their own kind alone.
 */
public final class MimicEvents {
    static final int PERIOD = 20;

    private MimicEvents() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.register(new MimicEvents());
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            MimicService.refresh(p);
            net.ofatech.supernaturalbloodlines.parts.mimicry.net.MimicNet.send(p, false, true);
        }
    }

    @SubscribeEvent
    public void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        refresh(e.getEntity());
    }

    @SubscribeEvent
    public void onClone(PlayerEvent.Clone e) {
        if (e.isWasDeath() && e.getEntity() instanceof ServerPlayer p) {
            MimicState s = p.getData(MimicSaved.STATE);
            p.setData(MimicSaved.STATE, new MimicState(java.util.Optional.empty(), s.last(), 0.0, s.mistEndedAt()));
            p.setData(MimicSaved.VIEW, MimicView.NONE);
        }
        refresh(e.getEntity());
    }

    @SubscribeEvent
    public void onDimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        refresh(e.getEntity());
    }

    @SubscribeEvent
    public void onTick(PlayerTickEvent.Post e) {
        if (e.getEntity() instanceof ServerPlayer p && p.tickCount % PERIOD == 0) {
            MimicService.refresh(p);
        }
    }

    /** The "passes as that monster" half of Mimicry: a monster does not pick a player of its own kind, unless the player hurt it. */
    @SubscribeEvent
    public void onTarget(LivingChangeTargetEvent e) {
        if (!MimicryConfig.kinIgnore() || !(e.getNewAboutToBeSetTarget() instanceof ServerPlayer p) || !(e.getEntity() instanceof Mob mob) || mob.getLastHurtByMob() == p) {
            return;
        }
        p.getData(MimicSaved.VIEW).form().ifPresent(form -> {
            if (BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).equals(form.type())) {
                e.setCanceled(true);
            }
        });
    }

    private static void refresh(net.minecraft.world.entity.player.Player p) {
        if (p instanceof ServerPlayer sp) {
            MimicService.refresh(sp);
        }
    }
}
