package net.ofatech.supernaturalbloodlines.parts.raceforms.catches;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.core.raceform.FormRoute;
import net.ofatech.supernaturalbloodlines.parts.raceforms.FormService;
import net.ofatech.supernaturalbloodlines.parts.raceforms.RaceFormsConfig;

/**
 * The Feast catch: an orc in human form gets hungry {@code feast_hunger_factor} times as fast. There is no event for exhaustion, so it is watched: each
 * tick, whatever the vanilla exhaustion rose by since the last look is added to once more by the extra share. A fall (a point of hunger paid) is
 * only noted.
 */
public final class FeastCatch {
    private static final Map<UUID, Float> LAST = new ConcurrentHashMap<>();

    private FeastCatch() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> LAST.remove(e.getEntity().getUUID()));
    }

    public static boolean applies(ServerPlayer p) {
        return FormService.view(p).form() == Form.HUMAN
                && FormService.familyOf(p).map(f -> f.family().route() instanceof FormRoute.Rite r && r.riteId().equals("feast")).orElse(false);
    }

    /** Every tick. */
    public static void tick(ServerPlayer p) {
        float now = p.getFoodData().getExhaustionLevel();
        Float before = LAST.get(p.getUUID());
        if (before != null && now > before && applies(p)) {
            float extra = (float) ((RaceFormsConfig.feastHungerFactor() - 1) * (now - before));
            p.getFoodData().addExhaustion(extra);
            now = p.getFoodData().getExhaustionLevel();
        }
        LAST.put(p.getUUID(), now);
    }
}
