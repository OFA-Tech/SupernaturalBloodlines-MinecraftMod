package net.ofatech.supernaturalbloodlines.parts.racemerge;

import io.github.manasmods.manascore.race.api.ManasRace;
import io.github.manasmods.manascore.race.api.RaceAPI;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.racemerge.MergeTable;

/**
 * The live merge table: the files under {@code data/supernaturalbloodlines/race_merge/} of this jar (read from the classpath, not as a datapack: the start pool is asked
 * from a mixin on the client and the server before any datapack reload), kept to the groups whose mods are loaded and to the races the registry really has.
 * {@link MergeTable#EMPTY} while the part is off or the switch {@code race_merge} is off, so every caller falls back to the mods' own behaviour.
 */
public final class RaceMergeData {
    private static volatile MergeTable cached;
    private static volatile MergeTable cachedReference;

    private RaceMergeData() {
    }

    public static MergeTable table() {
        if (!RaceMergePart.loaded() || !RaceMergeConfig.enabled()) {
            return MergeTable.EMPTY;
        }
        MergeTable t = cached;
        if (t == null) {
            t = build();
            cached = t;
        }
        return t;
    }

    /** The table whatever the switch says (the groups whose mods are loaded): what the merge can have granted, so it can be taken back with the switch off. */
    public static MergeTable reference() {
        if (!RaceMergePart.loaded()) {
            return MergeTable.EMPTY;
        }
        MergeTable t = cachedReference;
        if (t == null) {
            t = build();
            cachedReference = t;
        }
        return t;
    }

    /** Forget the cached tables (a switch changed, or a test pinned one). */
    public static void reset() {
        cached = null;
        cachedReference = null;
        net.ofatech.supernaturalbloodlines.core.race.RaceGraphEpoch.bump();
    }

    private static MergeTable build() {
        ModList mods = ModList.get();
        MergeTable all = MergeTable.load(RaceMergeData::read, mods::isLoaded);
        all.problems().forEach(p -> SupernaturalBloodlines.LOGGER.warn("race_merge: {}", p));
        if (RaceAPI.getRaceRegistry().getIds().isEmpty()) {
            return all; // too early to know which races exist: do not cache a table cut by a half-built registry
        }
        MergeTable ready = all.onlyExisting(id -> {
            ResourceLocation rl = ResourceLocation.tryParse(id);
            return rl != null && RaceAPI.getRaceRegistry().get(rl) != null;
        });
        SupernaturalBloodlines.LOGGER.info("race_merge: {} groups live, {} races merged, {} start races removed", ready.groups().size(), ready.merged().size(), ready.startRemoved().size());
        return ready;
    }

    private static Optional<String> read(String name) {
        try (InputStream in = RaceMergeData.class.getResourceAsStream("/data/" + SupernaturalBloodlines.MODID + "/race_merge/" + name)) {
            return in == null ? Optional.empty() : Optional.of(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            return Optional.empty();
        }
    }

    /** The registered race for an id, or null. */
    public static ManasRace race(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        return rl == null ? null : RaceAPI.getRaceRegistry().get(rl);
    }

    /** The id of a race instance's race as a string. */
    public static String id(io.github.manasmods.manascore.race.api.ManasRaceInstance instance) {
        return instance.getRaceId().toString();
    }
}
