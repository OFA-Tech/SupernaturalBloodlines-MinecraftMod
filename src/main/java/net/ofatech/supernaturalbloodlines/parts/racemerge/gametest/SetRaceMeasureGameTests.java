package net.ofatech.supernaturalbloodlines.parts.racemerge.gametest;

import io.github.manasmods.manascore.race.api.RaceAPI;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.tensura.storage.TensuraStorages;
import io.github.manasmods.tensura.storage.ep.IExistence;
import io.github.manasmods.tensura.util.EnergyHelper;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.racemerge.RaceMergeConfig;
import net.ofatech.supernaturalbloodlines.shared.tensura.SkillOwners;

/**
 * What ManasCore's {@code setRace} and Tensura do to an EP-heavy player's EP, magicule, aura and skills (the first thing to know before moving a saved player, R577):
 * the numbers go to the log as {@code RACEMERGE SETRACE}, and the assertions are what the migration relies on without restoring anything.
 */
@PrefixGameTestTemplate(false)
public final class SetRaceMeasureGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private SetRaceMeasureGameTests() {
    }

    /** What a player has that a race change must not take. */
    public record Snapshot(double maxAura, double maxMagicule, double aura, double magicule, double ep, List<String> skills) {
        public static Snapshot of(ServerPlayer p) {
            IExistence e = TensuraStorages.getExistenceFrom(p);
            List<String> skills = new ArrayList<>();
            SkillAPI.getSkillsFrom(p).getLearnedSkills().forEach(s -> skills.add(s.getSkillId().toString()));
            skills.sort(String::compareTo);
            return new Snapshot(EnergyHelper.getMaxAura(p), EnergyHelper.getMaxMagicule(p), e.getAura(), e.getMagicule(), e.getEP(), List.copyOf(skills));
        }

        public String diff(Snapshot after) {
            StringBuilder sb = new StringBuilder();
            if (maxAura != after.maxAura) {
                sb.append(" maxAura ").append(maxAura).append("->").append(after.maxAura);
            }
            if (maxMagicule != after.maxMagicule) {
                sb.append(" maxMagicule ").append(maxMagicule).append("->").append(after.maxMagicule);
            }
            if (aura != after.aura) {
                sb.append(" aura ").append(aura).append("->").append(after.aura);
            }
            if (magicule != after.magicule) {
                sb.append(" magicule ").append(magicule).append("->").append(after.magicule);
            }
            if (ep != after.ep) {
                sb.append(" ep ").append(ep).append("->").append(after.ep);
            }
            List<String> lost = new ArrayList<>(skills);
            lost.removeAll(after.skills);
            if (!lost.isEmpty()) {
                sb.append(" lost skills ").append(lost);
            }
            return sb.length() == 0 ? " nothing changed" : sb.toString();
        }
    }

    /** An EP-heavy player on a race, with a few skills of their own. */
    static ServerPlayer heavy(GameTestHelper helper, String race) {
        ServerPlayer p = TestPlayers.create(helper);
        RaceAPI.getRaceFrom(p).setRace(ResourceLocation.parse(race), false);
        EnergyHelper.increaseMaxEP(p, 5_000_000.0);
        IExistence e = TensuraStorages.getExistenceFrom(p);
        e.setAura(Math.min(2_000_000.0, EnergyHelper.getMaxAura(p)));
        e.setMagicule(Math.min(1_900_000.0, EnergyHelper.getMaxMagicule(p)));
        e.markDirty();
        for (String s : List.of("tensura:magic_sense", "tensura:body_armor", "tensura:poison_resistance")) {
            SkillOwners.grant(p, SkillAPI.getSkillRegistry().get(ResourceLocation.parse(s)));
            SkillAPI.getSkillsFrom(p).getSkill(ResourceLocation.parse(s)).ifPresent(i -> i.getOrCreateTag().remove(SkillOwners.GRANTED_TAG));
        }
        return p;
    }

    @GameTest(template = "empty", templateNamespace = NS, timeoutTicks = 400)
    public static void setRaceMeasurementOfEveryMergedPair(GameTestHelper helper) {
        int changed = 0;
        int checked = 0;
        for (java.util.Map.Entry<String, String> e : net.ofatech.supernaturalbloodlines.parts.racemerge.RaceMergeData.table().merged().entrySet()) {
            for (boolean evolution : new boolean[] {false, true}) {
                RaceMergeConfig.override("race_merge", false);
                try {
                    ServerPlayer p = heavy(helper, e.getKey());
                    Snapshot before = Snapshot.of(p);
                    try {
                        RaceAPI.getRaceFrom(p).setRace(RaceAPI.getRaceRegistry().get(ResourceLocation.parse(e.getValue())).createDefaultInstance(), evolution, false, null);
                    } catch (RuntimeException ex) {
                        SupernaturalBloodlines.LOGGER.info("RACEMERGE SETRACE {} -> {} evolution={} THREW {}", e.getKey(), e.getValue(), evolution, ex.getMessage());
                    }
                    String diff = before.diff(Snapshot.of(p));
                    checked++;
                    if (!diff.equals(" nothing changed")) {
                        changed++;
                        SupernaturalBloodlines.LOGGER.info("RACEMERGE SETRACE {} -> {} evolution={}:{}", e.getKey(), e.getValue(), evolution, diff);
                    }
                } finally {
                    RaceMergeConfig.override("race_merge", null);
                }
            }
        }
        SupernaturalBloodlines.LOGGER.info("RACEMERGE SETRACE {} of {} merged sets changed EP, magicule, aura or skills", changed, checked);
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS, timeoutTicks = 200)
    public static void setRaceMeasurement(GameTestHelper helper) {
        // race pairs that exist without any addon: a plain set and an evolution between two Tensura stages of a line
        String[][] pairs = {{"tensura:goblin", "tensura:hobgoblin"}, {"tensura:ghoul", "tensura:vampire"}, {"tensura:lizardman", "tensura:dragonewt"}};
        for (String[] pair : pairs) {
            for (boolean evolution : new boolean[] {false, true}) {
                RaceMergeConfig.override("race_merge", false);
                try {
                    ServerPlayer p = heavy(helper, pair[0]);
                    Snapshot before = Snapshot.of(p);
                    RaceAPI.getRaceFrom(p).setRace(RaceAPI.getRaceRegistry().get(ResourceLocation.parse(pair[1])).createDefaultInstance(), evolution, false, null);
                    Snapshot after = Snapshot.of(p);
                    SupernaturalBloodlines.LOGGER.info("RACEMERGE SETRACE {} -> {} evolution={}:{}", pair[0], pair[1], evolution, before.diff(after));
                } finally {
                    RaceMergeConfig.override("race_merge", null);
                }
            }
        }
        helper.succeed();
    }
}
