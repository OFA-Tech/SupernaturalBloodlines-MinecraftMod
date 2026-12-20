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
 * Every 40 ticks (offset 10), writes {@code met:} for the creatures within 16 blocks of a player: every Bestiary type into {@link BestiarySaved}, and the ones
 * a faction chapter unlocks on into the faction guide too. Each nearby entity is one hash lookup; nothing loops over the types. Needs no optional mod.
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
        if (p.isSpectator()) {
            return false;
        }
        Predicate<String> mods = ModList.get()::isLoaded;
        Set<String> curated = Bestiary.watched(mods, EnabledParts::isEnabled);
        Set<String> auto = BestiaryCatalog.autoIds();
        List<String> met = new ArrayList<>();
        for (Entity en : p.level().getEntities(p, p.getBoundingBox().inflate(16))) {
            String id = BuiltInRegistries.ENTITY_TYPE.getKey(en.getType()).toString();
            if ((curated.contains(id) || auto.contains(id) || FactionGuide.watchedHere(id, mods)) && !met.contains(FactionGuide.met(id))) {
                met.add(FactionGuide.met(id));
            }
        }
        return !met.isEmpty() && BestiarySaved.credit(p, met);
    }
}
