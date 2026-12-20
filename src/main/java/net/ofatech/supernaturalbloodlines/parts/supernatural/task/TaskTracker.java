package net.ofatech.supernaturalbloodlines.parts.supernatural.task;

import net.minecraft.network.chat.Component;
import net.ofatech.supernaturalbloodlines.core.supernatural.SkillTable;
import net.ofatech.supernaturalbloodlines.core.supernatural.QuestRules;
import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.entity.factions.IPlayableFaction;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.attachment.ModAttachments;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.supernatural.VampireSideRules;
import net.ofatech.supernaturalbloodlines.parts.supernatural.vampireside.VampireSide;
import net.ofatech.supernaturalbloodlines.core.supernatural.LadderRules;
import net.ofatech.supernaturalbloodlines.parts.supernatural.LadderService;
import net.ofatech.supernaturalbloodlines.core.supernatural.LadderTable;
import net.ofatech.supernaturalbloodlines.core.supernatural.StatePredicates;
import net.ofatech.supernaturalbloodlines.core.supernatural.SupernaturalAccess;
import net.ofatech.supernaturalbloodlines.core.supernatural.SupernaturalRace;
import net.ofatech.supernaturalbloodlines.core.supernatural.SupernaturalState;
import net.ofatech.supernaturalbloodlines.core.supernatural.TaskEvent;
import net.ofatech.supernaturalbloodlines.core.supernatural.TaskSpec.Detector;
import net.ofatech.supernaturalbloodlines.shared.supernatural.ApexRaceQuery;
import net.ofatech.supernaturalbloodlines.shared.supernatural.PlayerRaces;
import net.ofatech.supernaturalbloodlines.shared.supernatural.SireCount;
import net.ofatech.supernaturalbloodlines.shared.werewolves.EmissaryLines;
import net.ofatech.supernaturalbloodlines.shared.werewolves.MoonControl;
import org.jetbrains.annotations.Nullable;

/**
 * Turns what happens to a player into {@link TaskEvent}s and hands them to {@link LadderRules#apply}, the one door that
 * knows about the Ghoul freeze. One state write per call, however many events.
 */
public final class TaskTracker {
    /** Counting checks that run on a timer (thirst, pack time) add this many ticks each time. */
    public static final int PERIOD = 200;

    private TaskTracker() {
    }

    /** Mods that drive a FakePlayer (deployers, turrets) must not climb ladders for their owners. */
    public static boolean tracked(ServerPlayer p) {
        return SupernaturalAccess.tracksFakePlayers() || !(p instanceof FakePlayer);
    }

    /** Creature race, then the magic race if there is one. */
    public static List<SupernaturalRace> races(Player p) {
        return PlayerRaces.of(p);
    }

    /** One event now. */
    public static void emit(ServerPlayer p, TaskEvent event) {
        run(p, s -> List.of(event));
    }

    /**
     * Everything that can be read off the player right now (level, states, sired, days as a race), so a task that becomes active
     * after its condition was met completes at once. Called on login, on a change of faction, species or rung, and by {@link #periodic}.
     */
    public static void recheck(ServerPlayer p) {
        run(p, s -> readings(p, s));
    }

    /** Every {@link #PERIOD} ticks: the readings, plus the checks that count time (thirst, pack time). */
    public static void periodic(ServerPlayer p) {
        run(p, s -> {
            List<TaskEvent> events = new ArrayList<>(readings(p, s));
            BloodlineState b = BloodlineAccess.get(p);
            for (var task : LadderRules.activeTasks(LadderTable.current(), s, races(p))) {
                for (var leaf : task.leaves()) {
                    if (leaf.detector() == Detector.THIRST_DAYS && b.thirst() >= intArg(leaf.args().get("min"))) {
                        events.add(TaskEvent.of(Detector.THIRST_DAYS, PERIOD, "min", leaf.args().get("min")));
                    }
                }
            }
            if (StatePredicates.inPack(b)) {
                events.add(TaskEvent.of(Detector.PACK_DAYS, PERIOD));
            }
            return events;
        });
    }

    /** The rung "Controlled" (moon_control) is earned with the player's own control; the pack's gift (R96) does not count, it can be taken away at once. */
    public static boolean earnedMoonControl(ServerPlayer p) {
        return ModList.get().isLoaded("werewolves") && MoonControl.earned(p) != MoonControl.Control.NONE;
    }

    private static int intArg(String v) {
        try {
            return Integer.parseInt(v);
        } catch (NumberFormatException e) {
            return Integer.MAX_VALUE; // a bad arg never counts
        }
    }

    private static List<TaskEvent> readings(ServerPlayer p, SupernaturalState s) {
        List<TaskEvent> events = new ArrayList<>();
        if (net.neoforged.fml.ModList.get().isLoaded("vampirism")) {
            var handler = VampirismAPI.factionPlayerHandler(p);
            IPlayableFaction<?> faction = handler.getCurrentFaction();
            if (faction != null) {
                events.add(TaskEvent.of(Detector.LEVEL, handler.getCurrentLevel(), "faction", faction.getID().toString()));
            }
            if (VampireSide.eligible(p)) { // R612: a hybrid type's vampire side climbs the same steps through its own two readings
                events.add(TaskEvent.of(Detector.LEVEL, VampireSide.level(p), "faction", VampireSideRules.SIDE_LEVEL_ID));
                events.add(TaskEvent.of(Detector.LEVEL, p.getData(ModAttachments.VAMPIRE_TASK_POINTS), "faction", VampireSideRules.TASKS_DONE_ID));
            }
        }
        BloodlineState b = BloodlineAccess.get(p);
        long now = p.level().getGameTime();
        boolean emissary = EmissaryLines.isEmissary(p);
        boolean moon = earnedMoonControl(p);
        for (String id : StatePredicates.IDS) {
            long value = StatePredicates.value(id, b, now, emissary, moon).orElse(0);
            if (value > 0) {
                events.add(TaskEvent.of(Detector.STATE, value, "predicate", id));
            }
        }
        int sired = SireCount.of(p);
        if (sired > 0) {
            events.add(TaskEvent.of(Detector.SIRED, sired));
        }
        for (SupernaturalRace race : races(p)) {
            Long since = s.raceSince().get(race.id());
            if (since != null) {
                events.add(TaskEvent.of(Detector.DAYS_AS, Math.max(0, now - since) / StatePredicates.DAY_TICKS, "race", race.id()));
            }
            if (ApexRaceQuery.atApexTier(p, race)) {
                events.add(TaskEvent.of(Detector.TENSURA_TIER, 1, "race", race.id()));
            }
        }
        return events;
    }

    private static void run(ServerPlayer p, Function<SupernaturalState, List<TaskEvent>> eventsFor) {
        if (!tracked(p) || net.ofatech.supernaturalbloodlines.core.automation.Machines.isMachine(p)) { // R724: a machine earns no ladder credit
            return;
        }
        LadderTable table = LadderTable.current();
        SkillTable skills = SkillTable.current();
        SupernaturalState before = SupernaturalAccess.get(p);
        List<SupernaturalRace> races = races(p);
        SupernaturalState s = stamped(before, races, p.level().getGameTime());
        for (TaskEvent event : eventsFor.apply(s)) {
            s = QuestRules.apply(skills, LadderRules.apply(table, s, races, event), races, event);
        }
        s = QuestRules.settle(skills, LadderRules.refreshTotals(table, s, races), races);
        // a rung left with no tasks (its mod or part is missing) is reached on its own, with its reward
        int sp = 0;
        long ep = 0;
        SupernaturalRace reachedRace = null;
        int reachedRung = -1;
        if (!races.contains(SupernaturalRace.GHOUL)) {
            for (SupernaturalRace race : races) {
                LadderRules.ClaimResult settled = LadderRules.settle(table, s, race);
                s = settled.state();
                sp += settled.sp();
                ep += settled.ep();
                if (settled.rungReached() >= 0) {
                    reachedRace = race;
                    reachedRung = settled.rungReached();
                }
            }
        }
        if (!s.equals(before)) {
            SupernaturalAccess.set(p, s);
        }
        for (String quest : s.quests()) {
            if (!before.quests().contains(quest)) {
                p.sendSystemMessage(Component.translatable("supernaturalbloodlines.supernatural.quest.done",
                        net.ofatech.supernaturalbloodlines.shared.i18n.DataText.of("quest", quest, "name", skills.quest(quest).map(q -> q.name()).orElse(quest))));
            }
        }
        if (reachedRung >= 0) {
            LadderService.pay(p, sp, ep, reachedRace, reachedRung);
        }
    }

    /** The first time a race is seen, now is when the player became it (migration may know better). */
    private static SupernaturalState stamped(SupernaturalState s, List<SupernaturalRace> races, long now) {
        if (s.schema() == 0) {
            return s; // not migrated yet: the migration knows when the player really became this race (turnedAt), "now" would be wrong
        }
        Map<String, Long> since = null;
        for (SupernaturalRace race : races) {
            if (race != SupernaturalRace.GHOUL && !s.raceSince().containsKey(race.id())) { // a Ghoul is frozen: no days run for them
                since = since == null ? new HashMap<>(s.raceSince()) : since;
                since.put(race.id(), now);
            }
        }
        return since == null ? s : s.toBuilder().raceSince(since).build();
    }
}
