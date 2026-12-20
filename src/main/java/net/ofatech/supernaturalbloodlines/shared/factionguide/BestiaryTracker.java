package net.ofatech.supernaturalbloodlines.shared.factionguide;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;

/**
 * Every 40 ticks (offset 10), writes {@code met:} for the watched creatures within 16 blocks of a player: the faction guides' and the Bestiary's. Ids of a mod
 * that is not loaded never match, so it needs no optional mod.
 */
public final class BestiaryTracker {
    private BestiaryTracker() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer p && p.tickCount % 40 == 10) {
                tick(p);
            }
        });
    }

    public static boolean tick(ServerPlayer p) {
        Predicate<String> mods = ModList.get()::isLoaded;
        Predicate<String> parts = EnabledParts::isEnabled;
        List<String> found = FactionGuideSaved.found(p);
        if (p.isSpectator() || FactionGuide.allMet(found, mods, parts)) {
            return false;
        }
        Set<String> watched = Bestiary.watched(mods, parts);
        List<String> met = new ArrayList<>();
        for (Entity en : p.level().getEntities(p, p.getBoundingBox().inflate(16))) {
            String id = BuiltInRegistries.ENTITY_TYPE.getKey(en.getType()).toString();
            if (watched.contains(id) || FactionGuide.WATCHED_CREATURES.contains(id) && mods.test(id.substring(0, id.indexOf(':')))) {
                met.add(FactionGuide.met(id));
            }
        }
        return !met.isEmpty() && FactionGuideSaved.add(p, met);
    }
}
