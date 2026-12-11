package net.ofatech.supernaturalbloodlines.parts.racemerge.gametest;

import io.github.manasmods.manascore.race.api.RaceAPI;
import io.github.manasmods.manascore.skill.api.ManasSkill;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.racemerge.MergeTable;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.racemerge.RaceMergeConfig;
import net.ofatech.supernaturalbloodlines.parts.racemerge.RaceMergeData;
import net.ofatech.supernaturalbloodlines.parts.racemerge.UnionGrants;
import net.ofatech.supernaturalbloodlines.shared.tensura.SkillOwners;

/** R574: a kept stage gains what the merged stages had, once, and loses only what the merge gave when the player leaves it. Needs the addons (the union is theirs). */
@PrefixGameTestTemplate(false)
public final class UnionGrantGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private UnionGrantGameTests() {
    }

    private static boolean addons(GameTestHelper helper, String... mods) {
        for (String m : mods) {
            if (!ModList.get().isLoaded(m)) {
                SupernaturalBloodlines.LOGGER.info("RACEMERGE a union test is skipped: {} is not loaded", m);
                helper.succeed();
                return false;
            }
        }
        return true;
    }

    private static void set(ServerPlayer p, String id) {
        RaceAPI.getRaceFrom(p).setRace(ResourceLocation.parse(id), false);
        UnionGrants.flush(p);
    }

    private static boolean holds(ServerPlayer p, String skill) {
        return SkillAPI.getSkillsFrom(p).getSkill(ResourceLocation.parse(skill)).isPresent();
    }

    private static ManasSkill skill(String id) {
        return SkillAPI.getSkillRegistry().get(ResourceLocation.parse(id));
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void anAngelGainsWhatTheAscensionAngelHad(GameTestHelper helper) {
        if (!addons(helper, "ascension", "mysticism")) {
            return;
        }
        ServerPlayer p = TestPlayers.create(helper);
        set(p, "mysticism:lesser_angel");
        helper.assertTrue(holds(p, "ascension:angel_wings"), "no angel wings on a Lesser Angel");
        helper.assertTrue(holds(p, "tensura:holy_attack_resistance"), "no holy resistance on a Lesser Angel");
        helper.assertTrue(SkillOwners.isGranted(p, ResourceLocation.parse("ascension:angel_wings")), "the wings are not marked as granted by the mod");
        helper.succeed();
    }

    /** A14: the Phantom line gains Relapse, spiritual attack resistance and the spirit-body tag of the Forgotten line merged into it; the Empty line has them already. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aFieldOfficerGainsWhatTheRemnantHad(GameTestHelper helper) {
        if (!addons(helper, "mysticism")) {
            return;
        }
        var spiritual = net.minecraft.tags.TagKey.create(RaceAPI.getRaceRegistryKey(), ResourceLocation.parse("tensura:spiritual"));
        for (String id : List.of("mysticism:phantom", "mysticism:field_officer", "mysticism:general", "mysticism:staff_officer", "mysticism:mystic_angel")) {
            ServerPlayer p = TestPlayers.create(helper);
            set(p, id);
            helper.assertTrue(holds(p, "mysticism:relapse"), "no Relapse on " + id);
            helper.assertTrue(holds(p, "tensura:spiritual_attack_resistance"), "no spiritual attack resistance on " + id);
            helper.assertTrue(SkillOwners.isGranted(p, ResourceLocation.parse("mysticism:relapse")), "Relapse on " + id + " is not marked as granted by the mod");
            helper.assertTrue(RaceAPI.getRaceRegistry().get(ResourceLocation.parse(id)).createDefaultInstance().is(spiritual), id + " is not in the spiritual tag");
        }
        ServerPlayer e = TestPlayers.create(helper);
        set(e, "mysticism:empty");
        helper.assertTrue(holds(e, "mysticism:relapse") && !SkillOwners.isGranted(e, ResourceLocation.parse("mysticism:relapse")), "an Empty's own Relapse is marked as granted by the merge");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void wyvernsGetFireOrColdByTheirElement(GameTestHelper helper) {
        if (!addons(helper, "mysticism", "tensurahorizons")) {
            return;
        }
        String fire = "tensura:flame_attack_resistance";
        String cold = "tensura:cold_resistance";
        ServerPlayer greater = TestPlayers.create(helper);
        set(greater, "tensurahorizons:greater_wyvern");
        helper.assertTrue(holds(greater, fire) && holds(greater, cold), "a Greater Wyvern (merged from both the pyre and the glacier wyrm) lacks fire or cold resistance");
        ServerPlayer flame = TestPlayers.create(helper);
        set(flame, "tensurahorizons:flame_dragon");
        helper.assertTrue(holds(flame, fire), "a Flame Dragon has no fire resistance");
        ServerPlayer ice = TestPlayers.create(helper);
        set(ice, "tensurahorizons:ice_dragon");
        helper.assertTrue(holds(ice, cold), "an Ice Dragon has no cold resistance");
        helper.succeed();
    }

    /** A13 (owner 2026-12-10): a Human is never Restricted; one who takes the Bound Enlightenment branch keeps what they had and gains Restricted after it. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void humanBranchesIntoBoundEnlightenmentKeepingItsSkills(GameTestHelper helper) {
        if (!addons(helper, "mysticism")) {
            return;
        }
        ServerPlayer p = TestPlayers.create(helper);
        set(p, "tensura:human");
        helper.assertFalse(holds(p, "mysticism:restricted"), "a Human is Restricted");
        List<String> evolutions = RaceAPI.getRaceRegistry().get(ResourceLocation.parse("tensura:human")).createDefaultInstance().getNextEvolutions(p).stream()
                .map(r -> r.getRegistryName().toString()).toList();
        helper.assertTrue(evolutions.contains("tensura:enlightened_human") && evolutions.contains("mysticism:bound_enlightenment"),
                "a Human cannot evolve into both branches: " + evolutions);
        var own = skill("tensura:magic_sense").createDefaultInstance();
        own.getOrCreateTag().putBoolean("NoMagiculeCost", true);
        helper.assertTrue(SkillAPI.getSkillsFrom(p).learnSkill(own), "could not give the Human a skill first");
        RaceAPI.getRaceFrom(p).setRace(ResourceLocation.parse("mysticism:bound_enlightenment"), true);
        UnionGrants.flush(p);
        helper.assertTrue(holds(p, "mysticism:restricted"), "Bound Enlightenment did not bring Restricted");
        helper.assertTrue(holds(p, "tensura:magic_sense"), "a skill held before the branch was lost to Restricted");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS, timeoutTicks = 400)
    public static void everyKeptStageHoldsItsWholeUnion(GameTestHelper helper) {
        MergeTable table = RaceMergeData.table();
        List<String> bad = new ArrayList<>();
        int checked = 0;
        for (String stage : table.unionStages()) {
            ServerPlayer p = TestPlayers.create(helper);
            set(p, stage);
            for (String id : table.union(stage).allSkills()) {
                if (skill(id) != null) {
                    checked++;
                    if (!holds(p, id)) {
                        bad.add(stage + " lacks " + id);
                    }
                }
            }
        }
        helper.assertTrue(checked > 0 || table.unionStages().isEmpty(), "no union skill is registered");
        helper.assertTrue(bad.isEmpty(), bad.size() + " of " + checked + " union skills missing: " + bad.subList(0, Math.min(6, bad.size())));
        helper.succeed();
    }

    /** Owner 2026-12-09: a merge loses no skill. Every intrinsic skill of a merged race is the kept race's own or in its union (duplicates once). */
    @GameTest(template = "empty", templateNamespace = NS, timeoutTicks = 400)
    public static void everyMergedRaceSkillReachesItsKeptStage(GameTestHelper helper) {
        MergeTable table = RaceMergeData.table();
        ServerPlayer p = TestPlayers.create(helper);
        List<String> missing = new ArrayList<>();
        int checked = 0;
        for (var e : table.merged().entrySet()) {
            var from = RaceAPI.getRaceRegistry().get(ResourceLocation.parse(e.getKey()));
            var to = RaceAPI.getRaceRegistry().get(ResourceLocation.parse(e.getValue()));
            if (from == null || to == null) {
                continue;
            }
            // Mysticism swaps its base insect for a random base on set (audit B7): the base union lives on those bases
            String unionStage = e.getValue().equals("mysticism:insect") ? "mysticism:ant" : e.getValue();
            java.util.Set<String> has = new java.util.HashSet<>(table.union(unionStage).allSkills());
            to.getIntrinsicSkills(to.createDefaultInstance(), p).stream().filter(java.util.Objects::nonNull).forEach(s -> has.add(s.getRegistryName().toString()));
            for (ManasSkill s : from.getIntrinsicSkills(from.createDefaultInstance(), p)) {
                if (s == null) {
                    continue;
                }
                checked++;
                String id = s.getRegistryName().toString();
                String kept = e.getValue();
                if (!has.contains(id) && table.branchOf(id).filter(b -> table.edgesAddedBelow(kept).contains(b)).isEmpty()) {
                    missing.add(e.getValue() + " <- " + id + " (from " + e.getKey() + ")");
                }
            }
        }
        missing.forEach(m -> SupernaturalBloodlines.LOGGER.info("RACEMERGE missing union: {}", m));
        helper.assertTrue(missing.isEmpty(), missing.size() + " of " + checked + " merged skills reach no kept stage: " + missing.subList(0, Math.min(6, missing.size())));
        helper.succeed();
    }

    /** The movement tags come from a datapack tag file of this jar (conditioned on the part), not from a grant. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void dragonewtsAndFallenAngelsFlyLikeTheRacesMergedIntoThem(GameTestHelper helper) {
        if (!addons(helper, "mysticism")) {
            return;
        }
        var flight = net.minecraft.tags.TagKey.create(RaceAPI.getRaceRegistryKey(), ResourceLocation.parse("tensura:has_creative_flight"));
        for (String id : List.of("tensura:dragonewt", "mysticism:fallen", "mysticism:lesser_fallen")) {
            helper.assertTrue(RaceAPI.getRaceRegistry().get(ResourceLocation.parse(id)).createDefaultInstance().is(flight), id + " is not in has_creative_flight");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void leavingTheStageTakesBackOnlyWhatTheMergeGave(GameTestHelper helper) {
        if (!addons(helper, "ascension", "mysticism")) {
            return;
        }
        ServerPlayer p = TestPlayers.create(helper);
        SkillOwners.grant(p, skill("tensura:holy_attack_resistance"));
        RaceAPI.getRaceFrom(p).setRace(ResourceLocation.parse("tensura:human"), false);
        // the player had the resistance before: stripping the mark makes it theirs, as a skill learned in play would be
        SkillAPI.getSkillsFrom(p).getSkill(ResourceLocation.parse("tensura:holy_attack_resistance")).ifPresent(i -> i.getOrCreateTag().remove(SkillOwners.GRANTED_TAG));
        set(p, "mysticism:lesser_angel");
        helper.assertTrue(holds(p, "ascension:angel_wings"), "no wings");
        set(p, "tensura:human");
        helper.assertTrue(!holds(p, "ascension:angel_wings"), "the wings stayed after the player left the angel line");
        helper.assertTrue(holds(p, "tensura:holy_attack_resistance"), "a resistance the player had before was taken back");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void evolvingKeepsWhatTheMergeGave(GameTestHelper helper) {
        if (!addons(helper, "ascension", "mysticism")) {
            return;
        }
        ServerPlayer p = TestPlayers.create(helper);
        set(p, "mysticism:lesser_angel");
        RaceAPI.getRaceFrom(p).evolveRace(ResourceLocation.parse("mysticism:greater_angel"));
        UnionGrants.flush(p);
        helper.assertTrue("mysticism:greater_angel".equals(RaceAPI.getRaceFrom(p).getRace().map(r -> r.getRaceId().toString()).orElse("")), "setup: not a Greater Angel");
        helper.assertTrue(holds(p, "ascension:angel_wings"), "the wings were lost on evolving to the Greater Angel");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void switchOffTakesTheGrantsBackAndOnGivesThemAgain(GameTestHelper helper) {
        if (!addons(helper, "ascension", "mysticism")) {
            return;
        }
        ServerPlayer p = TestPlayers.create(helper);
        set(p, "mysticism:lesser_angel");
        helper.assertTrue(holds(p, "ascension:angel_wings"), "no wings");
        RaceMergeConfig.override("race_merge", false);
        try {
            UnionGrants.flush(p);
            helper.assertTrue(!holds(p, "ascension:angel_wings"), "the switch is off and the wings stayed");
            // a player who comes in with the switch off gets nothing
            ServerPlayer q = TestPlayers.create(helper);
            set(q, "mysticism:lesser_angel");
            helper.assertTrue(!holds(q, "ascension:angel_wings"), "the switch is off and a new angel got wings");
        } finally {
            RaceMergeConfig.override("race_merge", null);
        }
        UnionGrants.onLogin(p);
        helper.assertTrue(holds(p, "ascension:angel_wings"), "switching back on and logging in did not give the wings again");
        helper.succeed();
    }
}
