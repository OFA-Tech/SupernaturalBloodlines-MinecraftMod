package net.ofatech.supernaturalbloodlines.shared.factionguide;

import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.entity.factions.IPlayableFaction;
import de.teamlapen.vampirism.api.entity.factions.IFactionPlayerHandler;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Every 40 ticks, writes what a player has met of the faction guides: their faction and level, watched items they hold, watched creatures within 16 blocks. Needs Vampirism. */
public final class FactionGuideTracker {
    private FactionGuideTracker() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer p && p.tickCount % 40 == 0) {
                scan(p);
            }
        });
    }

    public static boolean scan(ServerPlayer p) {
        IFactionPlayerHandler h = VampirismAPI.factionPlayerHandler(p);
        IPlayableFaction<?> f = h.getCurrentFaction();
        List<String> items = new ArrayList<>();
        for (List<ItemStack> list : List.of(p.getInventory().items, p.getInventory().armor, p.getInventory().offhand)) {
            for (ItemStack s : list) {
                if (!s.isEmpty()) {
                    items.add(BuiltInRegistries.ITEM.getKey(s.getItem()).toString());
                }
            }
        }
        List<String> met = new ArrayList<>();
        List<String> found = FactionGuideSaved.found(p);
        if (!FactionGuide.WATCHED_CREATURES.stream().allMatch(id -> found.contains(FactionGuide.met(id)))) {
            for (Entity en : p.level().getEntities(p, p.getBoundingBox().inflate(16))) {
                met.add(BuiltInRegistries.ENTITY_TYPE.getKey(en.getType()).toString());
            }
        }
        return FactionGuideSaved.add(p, FactionGuide.discovered(f == null ? null : f.getID().toString(), f == null ? 0 : h.getCurrentLevel(), items, met));
    }
}
