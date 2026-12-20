package net.ofatech.supernaturalbloodlines.parts.bosses;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.boss.BossId;
import net.ofatech.supernaturalbloodlines.core.boss.BossState;
import net.ofatech.supernaturalbloodlines.parts.bosses.director.BossIndex;
import net.ofatech.supernaturalbloodlines.shared.factionguide.Bestiary;
import net.ofatech.supernaturalbloodlines.shared.factionguide.FactionGuide;
import net.ofatech.supernaturalbloodlines.shared.factionguide.FactionGuideSaved;

/** D1: a world where a boss already showed up gives every player who logs in its {@code met:} (never {@code slain:}); a wolf boss only with its mods loaded. */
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
        for (BossId b : BossId.values()) {
            String id = SupernaturalBloodlines.MODID + ":" + b.id();
            boolean modsLoaded = Bestiary.byMember(id).map(en -> en.mods().stream().allMatch(ModList.get()::isLoaded)).orElse(false);
            if (modsLoaded && index.state(b) != BossState.UNSEEN) {
                met.add(FactionGuide.met(id));
            }
        }
        return !met.isEmpty() && FactionGuideSaved.add(p, met);
    }
}
