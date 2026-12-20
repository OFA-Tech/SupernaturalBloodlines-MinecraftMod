package net.ofatech.supernaturalbloodlines.shared.species;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.fml.ModList;

/**
 * Server-side bridge to Tensura's own evolution progress for the hub TEN tab, by reflection (Tensura is optional).
 * RaceAPI.getRaceFrom(player).getRace() gives the instance; its race's getNextEvolutions, plus TensuraRace's awakening and harvest festival targets, are the
 * targets. The requirements of a target are the target's own getEvolutionRequirements (requirement to weight, the weights summing to 100), each with its
 * getProgress and getRequirementComponent. Whatever cannot be read is listed with {@link TensuraEvolution#UNREAD}, never guessed. Empty without Tensura or a race.
 * Only the evolution tracked in Tensura's evolution screen is returned (TensuraStorages.getPlayerDataFrom(p).getTrackedEvolution()), or one "nothing tracked"
 * row; when the track cannot be read, every target is.
 */
public final class TensuraEvolutionBridge {

    private static volatile boolean initialized;
    private static volatile boolean available;
    private static volatile Method getRaceFrom;
    private static volatile Method racesGetRace;
    private static volatile Method instanceGetRace;
    private static volatile Method getNextEvolutions;
    private static volatile Method getRaceName;
    private static volatile Method getRegistryName;
    private static volatile Class<?> tensuraRace;
    private static volatile Method getEvolutionRequirements;
    private static volatile Method getRequirementComponent;
    private static volatile Method getRequirementProgress;
    private static volatile Method getAwakeningEvolution;
    private static volatile Method getHarvestFestivalEvolution;
    private static volatile Method getPlayerData;
    private static volatile Method getTrackedEvolution;

    private TensuraEvolutionBridge() {}

    /** The player's Tensura evolution targets with their requirements. Empty when Tensura is absent or the player has no race. */
    public static List<TensuraEvolution> of(ServerPlayer p) {
        if (!ModList.get().isLoaded("tensura")) {
            return List.of();
        }
        if (!ensureInitialized()) {
            return List.of(unread("api"));
        }
        Object instance;
        Object current;
        try {
            Optional<?> race = (Optional<?>) racesGetRace.invoke(getRaceFrom.invoke(null, p));
            if (race.isEmpty()) {
                return List.of();
            }
            instance = race.get();
            current = instanceGetRace.invoke(instance);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return List.of(unread("current_race"));
        }
        if (current == null) {
            return List.of();
        }
        // the targets by id, so the awakening or festival target that is also a next evolution is listed once
        Map<Object, Object> targets = new LinkedHashMap<>();
        List<TensuraEvolution> out = new ArrayList<>();
        try {
            for (Object t : (List<?>) getNextEvolutions.invoke(current, instance, p)) {
                targets.putIfAbsent(idOf(t), t);
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            out.add(unread("next"));
        }
        if (tensuraRace.isInstance(current)) {
            extra(getAwakeningEvolution, "awakening", current, instance, p, targets, out);
            extra(getHarvestFestivalEvolution, "harvest", current, instance, p, targets, out);
        }
        List<TensuraEvolution> rows = new ArrayList<>();
        Map<Object, TensuraEvolution> byId = new LinkedHashMap<>();
        for (Map.Entry<Object, Object> t : targets.entrySet()) {
            TensuraEvolution row = row(t.getValue(), instance, p);
            rows.add(row);
            byId.put(t.getKey(), row);
        }
        rows.addAll(out);
        Optional<Object> tracked = tracked(p);
        if (tracked != null && tracked.isPresent() && !byId.containsKey(tracked.get()) && !out.isEmpty()) {
            tracked = null; // the tracked target may be one that could not be read: list what was read rather than say nothing is tracked
        }
        return TensuraEvolution.trackedOnly(tracked, byId, List.copyOf(rows));
    }

    /** The id of the evolution the player tracks in Tensura's evolution screen: empty when none, null when it cannot be read. */
    @org.jetbrains.annotations.Nullable
    private static Optional<Object> tracked(LivingEntity p) {
        if (getPlayerData == null || getTrackedEvolution == null) {
            return null;
        }
        try {
            Object race = getTrackedEvolution.invoke(getPlayerData.invoke(null, p));
            return race == null ? Optional.empty() : Optional.of(idOf(race));
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    private static void extra(Method m, String what, Object current, Object instance, LivingEntity p, Map<Object, Object> targets, List<TensuraEvolution> out) {
        if (m == null) {
            out.add(unread(what)); // this Tensura has no such method: only that target is unread
            return;
        }
        try {
            Object t = m.invoke(current, instance, p);
            if (t != null) {
                targets.putIfAbsent(idOf(t), t);
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            out.add(unread(what));
        }
    }

    private static TensuraEvolution row(Object target, Object instance, LivingEntity p) {
        Component name;
        try {
            name = (Component) getRaceName.invoke(target);
        } catch (ReflectiveOperationException | RuntimeException e) {
            name = Component.literal(String.valueOf(idOf(target)));
        }
        if (!tensuraRace.isInstance(target)) {
            return new TensuraEvolution(name, TensuraEvolution.UNREAD, List.of(new TensuraEvolution.RequirementLine(TensuraEvolution.key("not_tensura", target.getClass().getSimpleName()), TensuraEvolution.UNREAD)));
        }
        Map<?, ?> reqs;
        try {
            reqs = (Map<?, ?>) getEvolutionRequirements.invoke(target, instance, p);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return new TensuraEvolution(name, TensuraEvolution.UNREAD, List.of(new TensuraEvolution.RequirementLine(TensuraEvolution.key("requirements"), TensuraEvolution.UNREAD)));
        }
        List<TensuraEvolution.RequirementLine> lines = new ArrayList<>();
        List<Float> weights = new ArrayList<>();
        List<Float> progress = new ArrayList<>();
        boolean allRead = true;
        for (Map.Entry<?, ?> e : reqs.entrySet()) {
            Object req = e.getKey();
            Component text;
            try {
                text = (Component) getRequirementComponent.invoke(req, instance, p);
            } catch (ReflectiveOperationException | RuntimeException ex) {
                text = Component.literal(req.getClass().getSimpleName());
            }
            float done;
            try {
                done = (float) getRequirementProgress.invoke(req, instance, p);
            } catch (ReflectiveOperationException | RuntimeException ex) {
                lines.add(new TensuraEvolution.RequirementLine(text, TensuraEvolution.UNREAD));
                allRead = false;
                continue;
            }
            lines.add(new TensuraEvolution.RequirementLine(text, Math.min(1f, Math.max(0f, done))));
            weights.add(e.getValue() instanceof Number n ? n.floatValue() : 0f);
            progress.add(done);
        }
        return new TensuraEvolution(name, allRead ? TensuraEvolution.overall(weights, progress) : TensuraEvolution.UNREAD, lines);
    }

    private static TensuraEvolution unread(String what) {
        return new TensuraEvolution(TensuraEvolution.key("unread." + what), TensuraEvolution.UNREAD, List.of());
    }

    private static Object idOf(Object race) {
        try {
            Object id = getRegistryName.invoke(race);
            return id != null ? id : race;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return race;
        }
    }

    /** A method only some Tensura versions have: null without it, so its target alone is listed as unread. */
    @org.jetbrains.annotations.Nullable
    private static Method optional(Class<?> owner, String name, Class<?> instanceClass) {
        try {
            return owner.getMethod(name, instanceClass, LivingEntity.class);
        } catch (NoSuchMethodException | RuntimeException e) {
            return null;
        }
    }

    private static boolean ensureInitialized() {
        if (initialized) {
            return available;
        }
        synchronized (TensuraEvolutionBridge.class) {
            if (initialized) {
                return available;
            }
            try {
                Class<?> raceApi = Class.forName("io.github.manasmods.manascore.race.api.RaceAPI");
                Class<?> racesClass = Class.forName("io.github.manasmods.manascore.race.api.Races");
                Class<?> instanceClass = Class.forName("io.github.manasmods.manascore.race.api.ManasRaceInstance");
                Class<?> manasRace = Class.forName("io.github.manasmods.manascore.race.api.ManasRace");
                Class<?> tensura = Class.forName("io.github.manasmods.tensura.race.TensuraRace");
                Class<?> evoReq = Class.forName("io.github.manasmods.tensura.race.template.EvolutionRequirement");
                getRaceFrom = raceApi.getMethod("getRaceFrom", LivingEntity.class);
                racesGetRace = racesClass.getMethod("getRace");
                instanceGetRace = instanceClass.getMethod("getRace");
                getNextEvolutions = manasRace.getMethod("getNextEvolutions", instanceClass, LivingEntity.class);
                getRaceName = manasRace.getMethod("getName");
                getRegistryName = manasRace.getMethod("getRegistryName");
                getEvolutionRequirements = tensura.getMethod("getEvolutionRequirements", instanceClass, LivingEntity.class);
                getAwakeningEvolution = optional(tensura, "getAwakeningEvolution", instanceClass);
                getHarvestFestivalEvolution = optional(tensura, "getHarvestFestivalEvolution", instanceClass);
                getRequirementComponent = evoReq.getMethod("getRequirementComponent", instanceClass, LivingEntity.class);
                getRequirementProgress = evoReq.getMethod("getProgress", instanceClass, LivingEntity.class);
                try {
                    getPlayerData = Class.forName("io.github.manasmods.tensura.storage.TensuraStorages").getMethod("getPlayerDataFrom", LivingEntity.class);
                    getTrackedEvolution = Class.forName("io.github.manasmods.tensura.storage.player.ITensuraPlayer").getMethod("getTrackedEvolution");
                } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                    getPlayerData = null; // this Tensura has no tracked evolution: every target is listed, as before
                    getTrackedEvolution = null;
                }
                tensuraRace = tensura;
                available = true;
            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                available = false;
            }
            initialized = true;
            return available;
        }
    }
}
