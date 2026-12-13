package net.ofatech.supernaturalbloodlines.parts.raceforms.gametest;

import io.github.manasmods.manascore.race.api.ManasRace;
import io.github.manasmods.manascore.race.api.RaceAPI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.raceform.FamilyTable;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.core.raceform.FormDims;
import net.ofatech.supernaturalbloodlines.core.raceform.FormView;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.raceforms.FamilyTables;
import net.ofatech.supernaturalbloodlines.parts.raceforms.FormService;
import net.ofatech.supernaturalbloodlines.parts.raceforms.FormSizing;
import net.ofatech.supernaturalbloodlines.parts.raceforms.RaceFormsConfig;
import net.ofatech.supernaturalbloodlines.shared.raceform.RaceFormSaved;

/** Hitbox, eye height and scale: a family's own shape in true form, the player's in human form, Tensura's scale kept, Shrink's cancelled. */
@PrefixGameTestTemplate(false)
public final class FormSizingGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    /** The slime is made a rite family with a wolf-like shape, because the real wolves are Mysticism's. */
    private static final String SHAPED = "{\"families\":{\"s\":{\"look\":\"creature\",\"route\":{\"kind\":\"rite\",\"rite\":\"shed_skin\"},\"dims\":{\"width\":0.8,\"height\":0.9,\"eye\":0.75}}},\"races\":{\"tensura:slime\":\"s\"}}";

    private FormSizingGameTests() {
    }

    private static ServerPlayer playerOf(GameTestHelper helper, String race) {
        ServerPlayer p = TestPlayers.create(helper);
        RaceAPI.getRaceFrom(p).setRace(ResourceLocation.parse(race), false);
        FormService.refresh(p);
        return p;
    }

    /** The box of a player of this race that the form service leaves alone (it is off), sized the way vanilla sizes it. */
    private static float[] plainBox(GameTestHelper helper, String race) {
        RaceFormsConfig.override("enabled", false);
        try {
            ServerPlayer p = playerOf(helper, race);
            p.refreshDimensions();
            return new float[] {p.getBbWidth(), p.getBbHeight()};
        } finally {
            RaceFormsConfig.override("enabled", null);
        }
    }

    private static boolean near(float a, double b) {
        return Math.abs(a - b) < 1e-3;
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void familyDimsApplyInTrueForm(GameTestHelper helper) {
        FamilyTable saved = FamilyTables.current();
        FamilyTables.set(FamilyTable.parse(List.of(new FamilyTable.Source("test", SHAPED)), "{}"));
        try {
            ServerPlayer p = playerOf(helper, "tensura:slime");
            float[] plain = plainBox(helper, "tensura:slime");
            helper.assertTrue(near(p.getBbWidth(), plain[0] * 0.8 / 0.6) && near(p.getBbHeight(), plain[1] * 0.9 / 1.8),
                    "the box is " + p.getBbWidth() + " x " + p.getBbHeight() + " but a plain slime is " + plain[0] + " x " + plain[1] + ": the shape must rescale it");
            helper.assertTrue(near(p.getEyeHeight(), p.getBbHeight() * 0.75 / 0.9), "the eye is at " + p.getEyeHeight() + " in a box " + p.getBbHeight() + " high");
        } finally {
            FamilyTables.set(saved);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void humanFormUsesPlayerDimsAndTheyRefreshWithTheView(GameTestHelper helper) {
        FamilyTable saved = FamilyTables.current();
        FamilyTables.set(FamilyTable.parse(List.of(new FamilyTable.Source("test", SHAPED)), "{}"));
        try {
            ServerPlayer p = playerOf(helper, "tensura:slime");
            float shaped = p.getBbHeight();
            FormService.unlock(p, "rite:shed_skin");
            FormService.switchTo(p, Form.HUMAN);
            helper.assertTrue(near(p.getBbHeight(), Player.STANDING_DIMENSIONS.height()) && near(p.getBbWidth(), Player.STANDING_DIMENSIONS.width()),
                    "the human form is " + p.getBbWidth() + " x " + p.getBbHeight() + ", not a player's (the shaped form was " + shaped + " high)");
            FormService.forceTrue(p, "test");
            helper.assertTrue(near(p.getBbHeight(), shaped), "the shape did not come back with the true form: " + p.getBbHeight());
        } finally {
            FamilyTables.set(saved);
        }
        helper.succeed();
    }

    /**
     * Owner ruling 2026-12-12 (what you see is what you hit): a dragon drawn as the drake gets the drake's box in true form, whichever True Dragon race it is, as soon
     * as the body is picked; one with no drake body keeps the dragon family's box.
     */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aDragonDrawnAsTheDrakeGetsTheBoxOfWhatIsDrawn(GameTestHelper helper) {
        int checked = 0;
        for (String race : List.of("tensura:divine_dragon", "tensurahorizons:storm_dragon")) {
            Optional<FamilyTable.Resolved> family = FamilyTables.current().resolve(race);
            if (family.isEmpty() || !net.ofatech.supernaturalbloodlines.core.appearance.ShowLooks.drakeFamily(family.get().family().id())
                    || RaceAPI.getRaceRegistry().get(ResourceLocation.parse(race)) == null) {
                continue; // Tensura Horizons absent
            }
            checked++;
            ServerPlayer p = playerOf(helper, race);
            float[] plain = plainBox(helper, race);
            FormView before = p.getData(RaceFormSaved.VIEW);
            helper.assertTrue(before.form() == Form.TRUE && before.dims().equals(family.get().family().dims()), race + ": with no drake body the box is the family's, got " + before);
            net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceService.reset(p, Form.TRUE); // a True Dragon's defaults pick the drake body
            var d = net.ofatech.supernaturalbloodlines.core.appearance.ShowLooks.DRAKE_DIMS;
            helper.assertTrue(p.getData(RaceFormSaved.VIEW).dims().equals(Optional.of(d)), race + ": picking the drake did not give its box: " + p.getData(RaceFormSaved.VIEW));
            helper.assertTrue(near(p.getBbWidth(), plain[0] * d.width() / 0.6) && near(p.getBbHeight(), plain[1] * d.height() / 1.8)
                    && near(p.getEyeHeight(), p.getBbHeight() * d.eye() / d.height()), race + ": the box is " + p.getBbWidth() + " x " + p.getBbHeight() + ", eyes " + p.getEyeHeight());
        }
        helper.assertTrue(checked > 0, "setup: Tensura's Divine Dragon is a dragon-family race");
        helper.succeed();
    }

    /** What vanilla gives every player: width, height and eye height by pose. */
    private static final Map<Pose, float[]> VANILLA = Map.of(Pose.STANDING, new float[] {0.6f, 1.8f, 1.62f}, Pose.CROUCHING, new float[] {0.6f, 1.5f, 1.27f},
            Pose.SWIMMING, new float[] {0.6f, 0.6f, 0.4f}, Pose.FALL_FLYING, new float[] {0.6f, 0.6f, 0.4f});

    /**
     * Every race that has a human form, put in it: the box, the eyes and the scale are the vanilla player's in every pose, whatever the race's own size,
     * Tensura's width and height multipliers or the family's shape. (The routes into the form are the other tests': this one is about what the form is.)
     */
    @GameTest(template = "empty", templateNamespace = NS, timeoutTicks = 600)
    public static void everyHumanFormIsAVanillaPlayersBox(GameTestHelper helper) {
        List<String> bad = new ArrayList<>();
        int checked = 0;
        for (ManasRace race : RaceAPI.getRaceRegistry()) {
            ResourceLocation id = RaceAPI.getRaceRegistry().getId(race);
            Optional<FamilyTable.Resolved> found = id == null ? Optional.empty() : FamilyTables.current().resolve(id.toString());
            if (found.isEmpty() || found.get().family().unchanged()) {
                continue;
            }
            ServerPlayer p = playerOf(helper, id.toString());
            FormView before = FormService.view(p);
            FormView human = new FormView(found.get().family().id(), Form.HUMAN, FormDims.of(Form.HUMAN, found.get().family().dims()));
            p.setData(RaceFormSaved.VIEW, human);
            FormSizing.sync(p, before, human);
            checked++;
            if (!near(p.getScale(), 1.0)) {
                bad.add(id + ": scale " + p.getScale());
            }
            for (Map.Entry<Pose, float[]> pose : VANILLA.entrySet()) {
                p.setPose(pose.getKey());
                p.refreshDimensions();
                float[] want = pose.getValue();
                if (!near(p.getBbWidth(), want[0]) || !near(p.getBbHeight(), want[1]) || !near(p.getEyeHeight(), want[2])) {
                    bad.add(id + " " + pose.getKey() + ": " + p.getBbWidth() + " x " + p.getBbHeight() + ", eyes " + p.getEyeHeight());
                }
            }
        }
        helper.assertTrue(checked > 10, "setup: only " + checked + " races have a human form");
        helper.assertTrue(bad.isEmpty(), bad.size() + " human forms are not a vanilla player's: " + bad.subList(0, Math.min(8, bad.size())));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void noDimsFamilyKeepsTensurasScale(GameTestHelper helper) {
        ServerPlayer p = playerOf(helper, "tensura:orc");
        float[] plain = plainBox(helper, "tensura:orc");
        helper.assertTrue(plain[1] > 1.9f, "setup: a plain orc is " + plain[1] + " high");
        p.refreshDimensions();
        helper.assertTrue(near(p.getBbHeight(), plain[1]) && near(p.getBbWidth(), plain[0]), "an orc's box is " + p.getBbWidth() + " x " + p.getBbHeight() + ", a plain orc's is " + plain[0] + " x " + plain[1]);
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void shrinkCancelsTheRaceScaleInHumanForm(GameTestHelper helper) {
        ServerPlayer p = playerOf(helper, "tensura:giant");
        float big = p.getScale();
        helper.assertTrue(big > 1.01f, "setup: a giant's scale is " + big);
        helper.assertTrue(FormService.view(p).family().equals("giant"), "setup: the family is " + FormService.view(p).family());
        FormService.unlock(p, "rite:shrink");
        FormService.switchTo(p, Form.HUMAN);
        helper.assertTrue(near(p.getScale(), 1.0), "the shrunk giant's scale is " + p.getScale());
        helper.assertTrue(near(p.getBbHeight(), Player.STANDING_DIMENSIONS.height()) && near(p.getBbWidth(), Player.STANDING_DIMENSIONS.width()), "the shrunk giant's box is " + p.getBbWidth() + " x " + p.getBbHeight());
        helper.assertTrue(RaceAPI.getRaceFrom(p).getRace().orElseThrow().getRaceId().toString().equals("tensura:giant"), "the race changed");
        FormService.forceTrue(p, "test");
        helper.assertTrue(near(p.getScale(), big), "the true form's scale did not come back: " + p.getScale());
        helper.succeed();
    }
}
