package net.ofatech.supernaturalbloodlines.shared.species;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;

/**
 * Server-side reflection bridge to read Tensura evolution requirements for the hub TEN tab.
 * Returns an empty list when Tensura is absent or any reflection call fails.
 * Reflection path: RaceAPI.getRaceFrom(player) → Races.getRace() → ManasRaceInstance,
 * then TensuraRace.getEvolutionRequirements(instance, entity) and getAwakeningEvolution(instance, entity).
 */
public final class TensuraEvolutionBridge {

    private static volatile boolean initialized;
    private static volatile boolean available;
    private static volatile Method getRaceFrom;
    private static volatile Method racesGetRace;
    private static volatile Method getNextEvolutions;
    private static volatile Method getEvolutionProgress;
    private static volatile Method getRaceName;
    private static volatile Method getEvolutionRequirements;
    private static volatile Method getRequirementComponent;
    private static volatile Method getRequirementProgress;
    private static volatile Method getAwakeningEvolution;

    private TensuraEvolutionBridge() {}

    /** Reads the player's current Tensura evolution targets with requirement breakdowns. Empty when Tensura is absent or the player has no race. */
    public static List<TensuraEvolution> of(ServerPlayer p) {
        if (!ensureInitialized()) {
            return List.of();
        }
        try {
            Object races = getRaceFrom.invoke(null, p);
            if (races == null) {
                return List.of();
            }
            Optional<?> raceOpt = (Optional<?>) racesGetRace.invoke(races);
            if (raceOpt.isEmpty()) {
                return List.of();
            }
            Object instance = raceOpt.get();
            Object currentRace = instance.getClass().getMethod("getRace").invoke(instance);
            if (currentRace == null) {
                return List.of();
            }
            // Check if current race is a TensuraRace (has getEvolutionRequirements)
            if (!getEvolutionRequirements.getDeclaringClass().isAssignableFrom(currentRace.getClass())) {
                return List.of();
            }
            List<TensuraEvolution> out = new ArrayList<>();
            // Next evolutions
            @SuppressWarnings("unchecked")
            List<Object> nextEvos = (List<Object>) getNextEvolutions.invoke(currentRace, instance, p);
            for (Object target : nextEvos) {
                out.add(buildEvolution(currentRace, instance, target, p));
            }
            // Awakening evolution (if distinct from next evolutions)
            Object awakening = getAwakeningEvolution.invoke(currentRace, instance, p);
            if (awakening != null && !containsTarget(nextEvos, awakening)) {
                out.add(buildEvolution(currentRace, instance, awakening, p));
            }
            return List.copyOf(out);
        } catch (Exception e) {
            return List.of();
        }
    }

    private static TensuraEvolution buildEvolution(Object currentRace, Object instance, Object target, ServerPlayer p) throws Exception {
        String name = ((net.minecraft.network.chat.Component) getRaceName.invoke(target)).getString();
        float progress = (float) getEvolutionProgress.invoke(currentRace, instance, p, target);
        @SuppressWarnings("unchecked")
        Map<Object, Float> reqs = (Map<Object, Float>) getEvolutionRequirements.invoke(currentRace, instance, p);
        List<TensuraEvolution.RequirementLine> lines = new ArrayList<>();
        for (Map.Entry<Object, Float> entry : reqs.entrySet()) {
            Object req = entry.getKey();
            float reqProgress = entry.getValue();
            String text = ((net.minecraft.network.chat.Component) getRequirementComponent.invoke(req, instance, p)).getString();
            lines.add(new TensuraEvolution.RequirementLine(text, reqProgress));
        }
        return new TensuraEvolution(name, progress, lines);
    }

    private static boolean containsTarget(List<Object> evos, Object target) {
        for (Object e : evos) {
            try {
                Object eid = e.getClass().getMethod("getRegistryName").invoke(e);
                Object tid = target.getClass().getMethod("getRegistryName").invoke(target);
                if (eid != null && eid.equals(tid)) {
                    return true;
                }
            } catch (Exception ignored) {
                // fall through to identity check
            }
            if (e == target) {
                return true;
            }
        }
        return false;
    }

    private static boolean ensureInitialized() {
        if (initialized) {
            return available;
        }
        synchronized (TensuraEvolutionBridge.class) {
            if (initialized) {
                return available;
            }
            initialized = true;
            if (!ModList.get().isLoaded("tensura")) {
                available = false;
                return false;
            }
            try {
                Class<?> raceApi = Class.forName("io.github.manasmods.manascore.race.api.RaceAPI");
                Class<?> racesClass = Class.forName("io.github.manasmods.manascore.race.api.Races");
                Class<?> instanceClass = Class.forName("io.github.manasmods.manascore.race.api.ManasRaceInstance");
                Class<?> manasRace = Class.forName("io.github.manasmods.manascore.race.api.ManasRace");
                Class<?> tensuraRace = Class.forName("io.github.manasmods.tensura.race.TensuraRace");
                Class<?> evoReq = Class.forName("io.github.manasmods.tensura.race.template.EvolutionRequirement");

                getRaceFrom = raceApi.getMethod("getRaceFrom", net.minecraft.world.entity.LivingEntity.class);
                racesGetRace = racesClass.getMethod("getRace");
                getNextEvolutions = manasRace.getMethod("getNextEvolutions", instanceClass, net.minecraft.world.entity.LivingEntity.class);
                getEvolutionProgress = manasRace.getMethod("getEvolutionProgress", instanceClass, net.minecraft.world.entity.LivingEntity.class, manasRace);
                getRaceName = manasRace.getMethod("getName");
                getEvolutionRequirements = tensuraRace.getMethod("getEvolutionRequirements", instanceClass, net.minecraft.world.entity.LivingEntity.class);
                getRequirementComponent = evoReq.getMethod("getRequirementComponent", instanceClass, net.minecraft.world.entity.LivingEntity.class);
                getRequirementProgress = evoReq.getMethod("getProgress", instanceClass, net.minecraft.world.entity.LivingEntity.class);
                getAwakeningEvolution = tensuraRace.getMethod("getAwakeningEvolution", instanceClass, net.minecraft.world.entity.LivingEntity.class);

                available = true;
            } catch (Exception e) {
                available = false;
            }
            return available;
        }
    }
}