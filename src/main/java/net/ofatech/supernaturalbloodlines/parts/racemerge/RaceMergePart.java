package net.ofatech.supernaturalbloodlines.parts.racemerge;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.shared.admin.AdminSpecs;

/**
 * Race merge: every start race is the first stage of its line, the duplicate races of Tensura and its addons are merged into one line each (hidden, evolutions
 * and saved players moved to the kept stage), and each kept stage gains what the merged stages had. Needs Tensura; each group needs its own addons.
 * Docs: {@code docs/parts/race_merge.md}; rules R570-R579.
 */
public final class RaceMergePart {
    private static boolean loaded;

    private RaceMergePart() {
    }

    /** Whether the part was initialised: it is exactly while the part is on. */
    public static boolean loaded() {
        return loaded;
    }

    public static void init(IEventBus modBus, ModContainer container) {
        loaded = true;
        net.ofatech.supernaturalbloodlines.core.race.MergedRaces.install(() -> RaceMergeData.table().merged());
        net.ofatech.supernaturalbloodlines.core.race.MergedRaces.installGroups(() -> RaceMergeData.table().mergeGroups());
        net.ofatech.supernaturalbloodlines.core.race.MergedRaces.installStartRemoved(() -> RaceMergeData.table().startRemoved().keySet());
        net.ofatech.supernaturalbloodlines.core.race.MergedRaces.installRedirectWaiting(RaceRedirect::waiting);
        container.registerConfig(ModConfig.Type.COMMON, RaceMergeConfig.SPEC, RaceMergeConfig.FILE);
        AdminSpecs.register(RaceMergeConfig.FILE, RaceMergeConfig.SPEC);
        RaceRedirect.register();
        UnionGrants.register(modBus);
        RaceMigration.register();
        modBus.addListener((RegisterGameTestsEvent e) -> {
            e.register(net.ofatech.supernaturalbloodlines.parts.racemerge.gametest.StartPoolGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.racemerge.gametest.EvolutionRedirectGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.racemerge.gametest.UnionGrantGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.racemerge.gametest.SetRaceMeasureGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.racemerge.gametest.MigrationGameTests.class);
        });
        SupernaturalBloodlines.LOGGER.info("RaceMergePart enabled");
    }
}
