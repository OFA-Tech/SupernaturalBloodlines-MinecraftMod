package net.ofatech.supernaturalbloodlines.parts.speciestensura;

import io.github.manasmods.manascore.race.api.ManasRace;
import io.github.manasmods.manascore.race.api.ManasRaceInstance;
import io.github.manasmods.tensura.race.TensuraRace;
import io.github.manasmods.manascore.race.api.RaceAPI;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.race.HumanLikeSet;
import net.ofatech.supernaturalbloodlines.core.race.HumanLikeSet.Inputs;
import net.ofatech.supernaturalbloodlines.core.race.HumanLikeSet.Result;
import net.ofatech.supernaturalbloodlines.core.race.RaceGraphEpoch;
import net.ofatech.supernaturalbloodlines.core.race.RaceKindTable;
import net.ofatech.supernaturalbloodlines.parts.speciestensura.apex.ApexSpec;
import net.ofatech.supernaturalbloodlines.shared.tensura.RaceTags;
import org.jetbrains.annotations.Nullable;

/**
 * The one reader of "is this race human-like" (R360): Tensura's tag and evolutions, ours, the config's lists and this world's edits, through
 * {@link HumanLikeSet}. Computed when the server has started and after every reload of the tags, kept until the next of those or an edit; a read that
 * cannot be made answers the fallback list, with one warning.
 */
public final class HumanLikeSource {
    private static final LazyTag TAG = new LazyTag();
    private static final Set<String> BASE = Set.of("tensura:human", "tensura:dwarf", "tensura:elf", "tensura:merfolk", "tensura:beastfolk");

    /** What the answers were made from: any change of it (a config reload, the race merge switched) makes them again. */
    private record Stamp(boolean dynamic, boolean byEvolution, List<String> extra, List<String> removed, long graph) {
    }

    private record Computed(Stamp stamp, Result strict, Result bloodline) {
    }

    private static volatile Computed cached;
    private static volatile MinecraftServer server;
    private static boolean warned;

    private HumanLikeSource() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent e) -> {
            server = e.getServer();
            invalidate();
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> {
            server = null;
            invalidate();
        });
        NeoForge.EVENT_BUS.addListener((TagsUpdatedEvent e) -> invalidate());
    }

    /** The set as it was before the reach rule: what the groups and the perception checks read. */
    public static boolean contains(String raceId) {
        return effective().ids().contains(raceId);
    }

    /** The bloodline and biology checks (R361): the set above, and with {@code humanlike_by_evolution} the races whose line reaches one of it. */
    public static boolean containsForBloodline(String raceId) {
        return effectiveForBloodline().ids().contains(raceId);
    }

    /** The set with where each race came from, for the Admin list: without the reach rule. */
    public static Result effective() {
        return current().strict();
    }

    /** What the bloodline checks use now, with where each race came from. */
    public static Result effectiveForBloodline() {
        return current().bloodline();
    }

    private static Computed current() {
        Stamp now = new Stamp(SpeciesTensuraConfig.humanLikeDynamic(), SpeciesTensuraConfig.humanLikeByEvolution(), SpeciesTensuraConfig.humanLikeExtra(),
                SpeciesTensuraConfig.humanLikeRemoved(), RaceGraphEpoch.get());
        Computed c = cached;
        if (c == null || !c.stamp().equals(now)) {
            c = compute(server, now);
            cached = c;
        }
        return c;
    }

    public static void invalidate() {
        cached = null;
    }

    /** An OP's edit of this world (R361): saved with the world, answered at once. */
    public static void add(MinecraftServer s, String raceId) {
        HumanLikeData.get(s).add(raceId);
        invalidate();
    }

    public static void remove(MinecraftServer s, String raceId) {
        HumanLikeData.get(s).remove(raceId);
        invalidate();
    }

    /** Clears the world's edits; the config's lists stay. */
    public static void reset(MinecraftServer s) {
        HumanLikeData.get(s).reset();
        invalidate();
    }

    /** The races of the registry, for a typo guard on an OP's input. */
    public static boolean isRegistered(String raceId) {
        ResourceLocation id = ResourceLocation.tryParse(raceId);
        return id != null && RaceAPI.getRaceRegistry().get(id) != null;
    }

    private static Computed compute(@Nullable MinecraftServer s, Stamp stamp) {
        Set<String> fallback = new HashSet<>(BASE);
        fallback.addAll(HumanLikeLine.EVOLVED);
        Set<String> ours = new HashSet<>();
        ApexSpec.ALL.forEach(a -> ours.add(ApexSpec.RACE_NAMESPACE + ":" + a.id()));
        Set<String> worldAdd = Set.of();
        Set<String> worldRemove = Set.of();
        if (s != null) {
            HumanLikeData data = HumanLikeData.get(s);
            worldAdd = data.added();
            worldRemove = data.removed();
        }
        try {
            Inputs in = new Inputs(stamp.dynamic(), tagMembers(), HumanLikeSource::nextEvolutions, HumanLikeSource::excluded, fallback, ours,
                    Set.copyOf(stamp.extra()), Set.copyOf(stamp.removed()), worldAdd, worldRemove);
            Result r = HumanLikeSet.compute(in);
            if (!r.skipped().isEmpty()) {
                SupernaturalBloodlines.LOGGER.debug("human_like: the evolutions of {} could not be read", r.skipped());
            }
            Result bloodline = r;
            if (stamp.byEvolution()) {
                Set<String> all = new HashSet<>();
                RaceAPI.getRaceRegistry().getIds().forEach(id -> all.add(id.toString()));
                bloodline = HumanLikeSet.byEvolution(r, in, all, HumanLikeLine.EVOLUTION_SEEDS, HumanLikeSource::lineEvolutions);
                if (bloodline.skipped().size() > r.skipped().size()) {
                    SupernaturalBloodlines.LOGGER.debug("human_like: the evolution line of {} could not be read", bloodline.skipped());
                }
            }
            return new Computed(stamp, r, bloodline);
        } catch (RuntimeException | LinkageError e) {
            if (!warned) {
                warned = true;
                SupernaturalBloodlines.LOGGER.warn("human_like: the set could not be read from Tensura ({}); the fixed list answers instead", e.toString());
            }
            Result safe = HumanLikeSet.compute(new Inputs(false, Set.of(), id -> List.of(), id -> false, fallback, ours, Set.of(), Set.of(), worldAdd, worldRemove));
            return new Computed(stamp, safe, safe);
        }
    }

    private static Set<String> tagMembers() {
        Set<String> out = new HashSet<>();
        for (ResourceLocation id : RaceAPI.getRaceRegistry().getIds()) {
            ManasRace race = RaceAPI.getRaceRegistry().get(id);
            if (race != null && race.createDefaultInstance().is(TAG.get())) {
                out.add(id.toString());
            }
        }
        return out;
    }

    private static List<String> nextEvolutions(String id) {
        ManasRace race = RaceAPI.getRaceRegistry().get(ResourceLocation.parse(id));
        if (race == null) {
            return List.of();
        }
        List<String> out = new ArrayList<>();
        for (ManasRace next : race.getNextEvolutions(race.createDefaultInstance(), null)) {
            ResourceLocation nid = RaceAPI.getRaceRegistry().getId(next);
            if (nid != null) {
                out.add(nid.toString());
            }
        }
        return out;
    }

    /**
     * Every race a race can become: the next evolutions as the evolution screen lists them (our race merge redirects them), the default one, and the awakening and
     * harvest-festival ones Tensura reads from its own race classes. Read with no entity; a race whose list needs one throws and is skipped.
     */
    private static List<String> lineEvolutions(String id) {
        ManasRace race = RaceAPI.getRaceRegistry().get(ResourceLocation.parse(id));
        if (race == null) {
            return List.of();
        }
        ManasRaceInstance inst = race.createDefaultInstance();
        Set<ManasRace> out = new LinkedHashSet<>(inst.getNextEvolutions((LivingEntity) null));
        out.add(inst.getDefaultEvolution((LivingEntity) null));
        if (race instanceof TensuraRace t) {
            out.add(t.getAwakeningEvolution(inst, null));
            out.add(t.getHarvestFestivalEvolution(inst, null));
        }
        List<String> ids = new ArrayList<>();
        for (ManasRace next : out) {
            ResourceLocation nid = next == null ? null : RaceAPI.getRaceRegistry().getId(next);
            if (nid != null && !nid.toString().equals(id)) {
                ids.add(nid.toString());
            }
        }
        return ids;
    }

    /** Undead, daemon and the vampire line: the races the closure never takes in (no-blood is not one of them). */
    private static boolean excluded(String id) {
        if (RaceKindTable.isVampireLine(id)) {
            return true;
        }
        ManasRace race = RaceAPI.getRaceRegistry().get(ResourceLocation.parse(id));
        if (race == null) {
            return false;
        }
        var inst = race.createDefaultInstance();
        return inst.is(RaceTags.UNDEAD) || inst.is(RaceTags.DAEMON) || inst.is(RaceTags.ADDON_UNDEAD);
    }

    /** The tag key, made when first needed: the race registry key is not there in a unit test. */
    private static final class LazyTag {
        private volatile TagKey<ManasRace> key;

        TagKey<ManasRace> get() {
            TagKey<ManasRace> k = key;
            if (k == null) {
                k = TagKey.create(RaceAPI.getRaceRegistryKey(), ResourceLocation.fromNamespaceAndPath("tensura", "human_like"));
                key = k;
            }
            return k;
        }
    }
}
