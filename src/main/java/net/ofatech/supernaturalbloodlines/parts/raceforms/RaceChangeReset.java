package net.ofatech.supernaturalbloodlines.parts.raceforms;

import dev.architectury.event.EventResult;
import io.github.manasmods.manascore.network.api.util.Changeable;
import io.github.manasmods.manascore.race.api.ManasRaceInstance;
import io.github.manasmods.manascore.race.api.RaceAPI;
import io.github.manasmods.manascore.race.api.RaceEvents;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.ofatech.supernaturalbloodlines.core.appearance.RaceChange;
import net.ofatech.supernaturalbloodlines.core.appearance.ShowLooks;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved;
import net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceService;
import net.ofatech.supernaturalbloodlines.shared.appearance.WolfLook;

/**
 * Owner rule: an evolution inside the race's whole evolution tree (every branch, and the races merged into them) keeps every gallery choice. A change to a race outside
 * the tree starts from the new race's own look but keeps each choice, hidden and shown piece the new tree still offers (the Face fit and the saved looks always stay).
 * SET_RACE fires before the change and a later listener may refuse it, so the clearing waits a tick and happens only if the player really has the new race by then.
 * Server thread only.
 */
public final class RaceChangeReset {
    private static final Map<UUID, String> PENDING = new HashMap<>();

    private RaceChangeReset() {
    }

    static void register() {
        RaceEvents.SET_RACE.register(RaceChangeReset::onSetRace);
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            if (!PENDING.isEmpty()) {
                new ArrayList<>(PENDING.keySet()).forEach(id -> settle(e.getServer().getPlayerList().getPlayer(id), id));
            }
        });
    }

    private static EventResult onSetRace(ManasRaceInstance before, LivingEntity entity, ManasRaceInstance after, boolean flag, Changeable<Boolean> changeable,
            Changeable<MutableComponent> message) {
        if (entity instanceof ServerPlayer p && !p.level().isClientSide && after != null
                && (before == null ? p.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG).getBoolean("sblShowLooks")
                        : RaceChange.wipes(before.getRaceId().toString(), after.getRaceId().toString(), RaceLine.tree(before.getRaceId().toString())))) {
            PENDING.put(p.getUUID(), after.getRaceId().toString());
        }
        return EventResult.pass();
    }

    /** Clears the player's choices now if a race change is waiting and they have that race. Public for the tests. */
    public static void settle(ServerPlayer p) {
        settle(p, p.getUUID());
    }

    private static void settle(ServerPlayer p, UUID id) {
        String raceId = PENDING.remove(id);
        if (raceId == null || p == null) {
            return;
        }
        if (raceId.equals(RaceAPI.getRaceFrom(p).getRace().map(r -> r.getRaceId().toString()).orElse(null))) {
            List<String> offered = RaceTreeSync.pieces(raceId);
            var kept = RaceChange.kept(p.getData(AppearanceSaved.LOOKS), offered, WolfLook.isWerewolf(p));
            var hidden = RaceChange.kept(p.getData(AppearanceSaved.HIDDEN), offered);
            var shown = RaceChange.kept(p.getData(AppearanceSaved.SHOWN), offered);
            AppearanceService.clearForNewRace(p);
            if (p.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG).getBoolean("sblShowLooks")) {
                defaults(p, raceId);
            }
            var next = RaceChange.over(p.getData(AppearanceSaved.LOOKS), kept);
            if (!next.equals(p.getData(AppearanceSaved.LOOKS))) {
                p.setData(AppearanceSaved.LOOKS, next);
            }
            if (!hidden.names().isEmpty()) {
                p.setData(AppearanceSaved.HIDDEN, hidden);
            }
            if (!shown.names().isEmpty()) {
                p.setData(AppearanceSaved.SHOWN, shown);
            }
        }
    }

    /** A player who has never played and has no gallery choices is flagged for the show defaults and gets their race's now. Public for the tests. */
    public static void firstLogin(ServerPlayer p) {
        if (p.getStats().getValue(net.minecraft.stats.Stats.CUSTOM.get(net.minecraft.stats.Stats.PLAY_TIME)) != 0 || !p.getData(AppearanceSaved.LOOKS).isEmpty()) {
            return;
        }
        var data = p.getPersistentData();
        String key = net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG;
        var persisted = data.getCompound(key);
        persisted.putBoolean("sblShowLooks", true);
        data.put(key, persisted);
        RaceAPI.getRaceFrom(p).getRace().ifPresent(r -> defaults(p, r.getRaceId().toString()));
    }

    private static void defaults(ServerPlayer p, String race) {
        var now = p.getData(AppearanceSaved.LOOKS);
        var next = ShowLooks.reset(ShowLooks.reset(now, race, Form.TRUE), race, Form.HUMAN);
        if (!next.equals(now)) {
            p.setData(AppearanceSaved.LOOKS, next);
            FormService.refresh(p); // a drake body by default changes the true form's box
        }
    }

    /** For tests: forget everything waiting. */
    public static void clear() {
        PENDING.clear();
    }
}
