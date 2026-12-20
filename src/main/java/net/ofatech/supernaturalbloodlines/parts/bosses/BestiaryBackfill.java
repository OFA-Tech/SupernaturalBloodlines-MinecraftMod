package net.ofatech.supernaturalbloodlines.parts.bosses;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.core.boss.BossId;
import net.ofatech.supernaturalbloodlines.core.boss.BossState;
import net.ofatech.supernaturalbloodlines.parts.bosses.director.BossIndex;
import net.ofatech.supernaturalbloodlines.shared.factionguide.Bestiary;
import net.ofatech.supernaturalbloodlines.shared.factionguide.FactionGuide;
import net.ofatech.supernaturalbloodlines.shared.factionguide.FactionGuideSaved;

/** D1: a world where a boss already showed up gives every player who logs in its {@code met:} (never {@code slain:}); only a boss the Bestiary shows (its part on, its mods loaded). */
public final class BestiaryBackfill {
    private BestiaryBackfill() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                backfill(p);
            }
        });
    }

    public static boolean backfill(ServerPlayer p) {
        BossIndex index = BossIndex.get(p.server);
        List<String> met = new ArrayList<>();
        Set<String> shown = Bestiary.watched(ModList.get()::isLoaded, EnabledParts::isEnabled);
        for (BossId b : BossId.values()) {
            String id = SupernaturalBloodlines.MODID + ":" + b.id();
            if (shown.contains(id) && index.state(b) != BossState.UNSEEN) {
                met.add(FactionGuide.met(id));
            }
        }
        return !met.isEmpty() && FactionGuideSaved.add(p, met);
    }
}
