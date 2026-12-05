package net.ofatech.supernaturalbloodlines.parts.raceforms.gametest;

import io.github.manasmods.manascore.race.api.RaceAPI;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.raceform.FamilyTable;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.raceforms.FamilyTables;
import net.ofatech.supernaturalbloodlines.parts.raceforms.FormService;
import net.ofatech.supernaturalbloodlines.parts.raceforms.RaceFormsConfig;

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
            float[] plain = plainBox(helper, "tensura:slime");
            helper.assertTrue(near(p.getBbHeight(), plain[1]) && near(p.getBbWidth(), plain[0]),
                    "the human form is " + p.getBbWidth() + " x " + p.getBbHeight() + " but a plain slime is " + plain[0] + " x " + plain[1] + " (the shaped form was " + shaped + " high)");
            FormService.forceTrue(p, "test");
            helper.assertTrue(near(p.getBbHeight(), shaped), "the shape did not come back with the true form: " + p.getBbHeight());
        } finally {
            FamilyTables.set(saved);
        }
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
