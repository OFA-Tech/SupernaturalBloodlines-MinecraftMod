package net.ofatech.supernaturalbloodlines.parts.raceforms.gametest;

import io.github.manasmods.manascore.race.api.ManasRace;
import io.github.manasmods.manascore.race.api.RaceAPI;
import io.github.manasmods.tensura.ability.skill.intrinsic.AbsorbDissolveSkill;
import io.github.manasmods.tensura.registry.item.TensuraMobDropItems;
import io.github.manasmods.tensura.registry.skill.IntrinsicSkills;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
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

    private static boolean near(float a, double b) {
        return Math.abs(a - b) < 1e-3;
    }

    /**
     * Owner 2026-12-18: a Lizardman in a boat sat a good half block above where a player sits. Its true-form box had no vehicle attachment, so its feet were
     * on the seat; an upright race box now sinks its feet under the seat by a third of its height, as vanilla's 0.6 does for 1.8, and a human-form box is
     * vanilla's own.
     */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aRaceRiderSitsInTheBoatAsAPlayerDoes(GameTestHelper helper) {
        ServerPlayer lizard = playerOf(helper, "tensura:lizardman");
        float h = lizard.getBbHeight(), w = lizard.getBbWidth();
        helper.assertTrue(h >= 1.5f * w, "setup: the Lizardman's box is not upright: " + w + " x " + h);
        var boat = helper.spawn(net.minecraft.world.entity.EntityType.BOAT, 1, 2, 1);
        lizard.startRiding(boat, true);
        // the rider is put at the seat less this (Entity.positionRider), the next tick
        double under = lizard.getVehicleAttachmentPoint(boat).y;
        helper.assertTrue(Math.abs(under - h / 3.0) < 1e-3, "the Lizardman's feet are " + under + " under the seat, not " + h / 3.0);
        ServerPlayer human = TestPlayers.create(helper);
        var other = helper.spawn(net.minecraft.world.entity.EntityType.BOAT, 3, 2, 3);
        human.startRiding(other, true);
        helper.assertTrue(Math.abs(human.getVehicleAttachmentPoint(other).y - 0.6) < 1e-3, "a plain player's feet are " + human.getVehicleAttachmentPoint(other).y + " under the seat, not 0.6");
        helper.succeed();
    }

    /** A shaped family with no look the server can measure (the test family has none) falls back on its data dims, in blocks. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void familyDimsApplyInTrueForm(GameTestHelper helper) {
        FamilyTable saved = FamilyTables.current();
        FamilyTables.set(FamilyTable.parse(List.of(new FamilyTable.Source("test", SHAPED)), "{}"));
        try {
            ServerPlayer p = playerOf(helper, "tensura:slime");
            helper.assertTrue(near(p.getBbWidth(), 0.8) && near(p.getBbHeight(), 0.9) && near(p.getEyeHeight(), 0.75),
                    "the box is " + p.getBbWidth() + " x " + p.getBbHeight() + ", eyes " + p.getEyeHeight() + ": the data dims are the box");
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
            FormView before = p.getData(RaceFormSaved.VIEW);
            helper.assertTrue(before.form() == Form.TRUE && before.dims().isPresent() && !before.dims().equals(Optional.of(net.ofatech.supernaturalbloodlines.core.appearance.ShowLooks.DRAKE_DIMS)),
                    race + ": with no drake body the box is the dragon body's, got " + before);
            net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceService.reset(p, Form.TRUE); // a True Dragon's defaults pick the drake body
            var d = net.ofatech.supernaturalbloodlines.core.appearance.ShowLooks.DRAKE_DIMS;
            helper.assertTrue(p.getData(RaceFormSaved.VIEW).dims().equals(Optional.of(d)), race + ": picking the drake did not give its box: " + p.getData(RaceFormSaved.VIEW));
            // the drake is drawn at its own size whatever the race's scale, so its box is too
            p.getAttribute(Attributes.SCALE).setBaseValue(1.5);
            FormService.refresh(p);
            helper.assertTrue(near(p.getBbWidth(), d.width()) && near(p.getBbHeight(), d.height()) && near(p.getEyeHeight(), d.eye())
                    && near(FormService.view(p).bodyScale(), 1),
                    race + ": the box is " + p.getBbWidth() + " x " + p.getBbHeight() + ", eyes " + p.getEyeHeight());
        }
        helper.assertTrue(checked > 0, "setup: Tensura's Divine Dragon is a dragon-family race");
        helper.succeed();
    }

    /** How much bigger than what is drawn a true-form box may be, in width and in height. */
    private static final float TOLERANCE = 1.2f;

    /**
     * Owner 2026-12-14: a slime needed two blocks to walk past things. Its box was Tensura's player box for the race (already four times the slime's scale wide) times
     * the family's shape ratio: 1.6 x 0.3 around a slime drawn 0.25 wide. Now it is the slime drawn: Tensura's slime creature, the copy a Slime is drawn as.
     */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aSlimesBoxIsTheSlimeThatIsDrawn(GameTestHelper helper) {
        ServerPlayer p = playerOf(helper, "tensura:slime");
        net.minecraft.world.entity.EntityDimensions slime = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse("tensura:slime")).getDimensions();
        helper.assertTrue(p.getBbWidth() >= slime.width() - 1e-3 && p.getBbWidth() <= slime.width() * TOLERANCE && p.getBbHeight() >= slime.height() - 1e-3
                && p.getBbHeight() <= slime.height() * TOLERANCE && p.getEyeHeight() <= p.getBbHeight(),
                "a slime's box is " + p.getBbWidth() + " x " + p.getBbHeight() + " (eyes " + p.getEyeHeight() + "), the slime drawn is " + slime.width() + " x " + slime.height());
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void absorbingASlimeCoreResizesTheCopyAndSurvivesReload(GameTestHelper helper) {
        ServerPlayer p = playerOf(helper, "tensura:slime");
        var before = FormService.view(p).dims().orElseThrow();
        float originalScale = p.getScale();
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(TensuraMobDropItems.SLIME_CORE.get()));
        var absorb = IntrinsicSkills.ABSORB_DISSOLVE.get();
        absorb.onPressed(absorb.createDefaultInstance(), p, 0, 0);
        helper.assertTrue(p.getMainHandItem().isEmpty(), "Absorb/Dissolve did not consume the Slime Core");
        float growth = p.getScale() / originalScale;
        helper.assertTrue(growth > 1f, "Tensura did not increase scale: " + originalScale + " -> " + p.getScale());
        FormService.refresh(p);
        helper.assertTrue(near(p.getBbWidth(), before.width() * growth) && near(p.getBbHeight(), before.height() * growth)
                && near(p.getEyeHeight(), before.eye() * growth) && near(FormService.view(p).bodyScale(), growth),
                "Slime Core scale " + growth + " did not resize the copied body, box and eyes: " + FormService.view(p));

        ServerPlayer loaded = TestPlayers.create(helper);
        loaded.load(p.saveWithoutId(new CompoundTag()));
        loaded.removeData(RaceFormSaved.VIEW);
        FormService.refresh(loaded);
        helper.assertTrue(FormService.view(loaded).equals(FormService.view(p)) && near(loaded.getScale(), p.getScale()),
                "The grown race did not rebuild the same view from the saved player");

        chooseSlimeBody(helper, p);
        var grownBody = FormService.view(p).dims().orElseThrow();
        chooseSlimeBody(helper, loaded);
        AbsorbDissolveSkill.resetSlimeCoreBoost(loaded);
        FormService.refresh(loaded);
        helper.assertTrue(near(loaded.getBbWidth() * growth, grownBody.width()) && near(loaded.getBbHeight() * growth, grownBody.height())
                && near(loaded.getEyeHeight() * growth, grownBody.eye()) && near(FormService.view(loaded).bodyScale(), 1),
                "Resetting Tensura's growth did not undo the scaling of the custom body, box and eyes");
        helper.succeed();
    }

    private static void chooseSlimeBody(GameTestHelper helper, ServerPlayer p) {
        String body = net.ofatech.supernaturalbloodlines.core.raceform.PieceNames.BODY_VARIANTS.get("slime").getFirst();
        helper.assertTrue(net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceService.choose(p, Form.TRUE,
                net.ofatech.supernaturalbloodlines.core.appearance.Slot.BODY, net.ofatech.supernaturalbloodlines.core.appearance.ShowLooks.choice(body)),
                "setup: could not choose a custom slime body");
    }

    private static String resource(String path) {
        try (var in = FormSizingGameTests.class.getResourceAsStream(path)) {
            return in == null ? null : new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        } catch (java.io.IOException e) {
            return null;
        }
    }

    /** {side-to-side span, front-to-back length, top} of what a client draws for this race with no body picked, in blocks; null when it draws pieces on the player. */
    private static float[] drawn(net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets.RaceLook look, Optional<String> body) {
        Optional<String> model = body.or(look::model);
        if (model.isPresent()) {
            var g = net.ofatech.supernaturalbloodlines.core.raceform.Geometry.parse(resource("/assets/supernaturalbloodlines/race_forms/geo/models/" + model.get() + ".json"));
            float[] b = g.bounds();
            float k = g.scale() * look.scale() / 16f;
            return new float[] {(b[1] - b[0]) * k, (b[5] - b[4]) * k, (24f - b[2]) * k};
        }
        return look.pick(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE::containsKey).map(id -> {
            var d = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.get(id).getDimensions();
            return new float[] {d.width() * look.scale(), d.width() * look.scale(), d.height() * look.scale()};
        }).orElse(null);
    }

    private static boolean keeps(ServerPlayer p, ResourceLocation race) {
        return RaceAPI.getRaceFrom(p).getRace().map(r -> r.getRaceId().equals(race)).orElse(false);
    }

    private static void check(List<String> bad, String what, ServerPlayer p, float[] d) {
        if (FormService.view(p).form() != Form.TRUE) {
            FormService.forceTrue(p, "test");
        }
        float w = p.getBbWidth(), h = p.getBbHeight(), scale = FormService.view(p).bodyScale();
        // the width holds the drawn span; a long body's head and tail may reach past it front and back (#1831), so its length only bounds it from above
        boolean ok = w >= d[0] * scale - 0.01f && w <= TOLERANCE * Math.max(d[0], d[1]) * scale + 0.01f
                && h >= d[2] * scale - 0.01f && h <= TOLERANCE * d[2] * scale + 0.01f && p.getEyeHeight() > 0f && p.getEyeHeight() <= h;
        if (!ok) {
            bad.add(String.format(java.util.Locale.ROOT, "%s (%s, %s): box %.2f x %.2f eyes %.2f, drawn %.2f wide %.2f long %.2f high", what, RaceAPI.getRaceFrom(p).getRace().map(r -> r.getRaceId().toString()).orElse("-"),
                    FormService.view(p), w, h, p.getEyeHeight(), d[0], d[1], d[2]));
        }
    }

    /**
     * Rule #1815, what you see is what you hit: for every race of a shaped family (and every body of ours its family offers in the Body slot), the true-form box holds
     * the drawn body's span and height and is at most a fifth bigger, and the eyes are inside it. The drake has its own ruling and test.
     */
    @GameTest(template = "empty", templateNamespace = NS, timeoutTicks = 1200)
    public static void everyShapedTrueFormBoxIsWhatIsDrawn(GameTestHelper helper) {
        var looks = net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets.parse(resource("/assets/supernaturalbloodlines/race_forms/looks.json"));
        List<String> bad = new ArrayList<>();
        java.util.Set<String> bodiesDone = new java.util.HashSet<>();
        int checked = 0;
        for (ManasRace race : RaceAPI.getRaceRegistry()) {
            ResourceLocation id = RaceAPI.getRaceRegistry().getId(race);
            Optional<FamilyTable.Resolved> found = id == null ? Optional.empty() : FamilyTables.current().resolve(id.toString());
            if (found.isEmpty() || found.get().family().unchanged() || !looks.families().containsKey(found.get().family().id())) {
                continue;
            }
            String family = found.get().family().id();
            var look = looks.families().get(family).of(id.toString());
            float[] d = drawn(look, Optional.empty());
            ServerPlayer own = d == null ? null : playerOf(helper, id.toString());
            if (own != null && keeps(own, id)) {
                check(bad, id.toString(), own, d);
                checked++;
            }
            for (String body : net.ofatech.supernaturalbloodlines.core.raceform.PieceNames.BODY_VARIANTS.getOrDefault(family, List.of())) {
                if (bodiesDone.contains(family + "/" + body)) {
                    continue;
                }
                ServerPlayer p = playerOf(helper, id.toString());
                // a race the setup cannot keep (another mod turns it into one of its own at once) is measured by its own row
                if (keeps(p, id) && net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceService.choose(p, Form.TRUE, net.ofatech.supernaturalbloodlines.core.appearance.Slot.BODY,
                        net.ofatech.supernaturalbloodlines.core.appearance.ShowLooks.choice(body))) {
                    check(bad, id + " as " + body, p, drawn(look, Optional.of(body)));
                    bodiesDone.add(family + "/" + body);
                    checked++;
                }
            }
        }
        helper.assertTrue(checked > 0, "setup: no race of a shaped family");
        helper.assertTrue(bad.isEmpty(), bad.size() + " of " + checked + " true-form boxes are not what is drawn: " + bad.subList(0, Math.min(8, bad.size())));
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
    public static void aPieceOnlyFamilyKeepsTensurasScale(GameTestHelper helper) {
        ServerPlayer p = playerOf(helper, "tensura:giant");
        p.refreshDimensions();
        helper.assertTrue(FormService.view(p).dims().isEmpty() && near(p.getBbHeight(), Player.STANDING_DIMENSIONS.height() * p.getScale()),
                "A giant wears pieces on a Tensura-sized player body");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void giantificationResizesAndRestoresNativeAndCustomBodies(GameTestHelper helper) {
        ServerPlayer giant = playerOf(helper, "tensura:giant");
        ServerPlayer slime = playerOf(helper, "tensura:slime");
        chooseSlimeBody(helper, slime);
        var skill = IntrinsicSkills.GIANTIFICATION.get();
        for (ServerPlayer player : List.of(giant, slime)) {
            player.refreshDimensions();
            var instance = skill.createDefaultInstance();
            float scale = player.getScale();
            float width = player.getBbWidth();
            float height = player.getBbHeight();
            float eyes = player.getEyeHeight();

            skill.onPressed(instance, player, 0, 0);
            FormService.refresh(player);
            player.refreshDimensions();
            float ratio = player.getScale() / scale;
            helper.assertTrue(ratio > 1f, "Giantification did not enlarge the player");
            helper.assertTrue(near(player.getBbWidth(), width * ratio) && near(player.getBbHeight(), height * ratio)
                    && near(player.getEyeHeight(), eyes * ratio), FormService.view(player).family() + " ratio " + ratio
                    + ", width " + width + " -> " + player.getBbWidth() + ", height " + height + " -> " + player.getBbHeight()
                    + ", eyes " + eyes + " -> " + player.getEyeHeight());
            if (player == slime) {
                helper.assertTrue(near(FormService.view(player).bodyScale(), ratio), "the custom renderer did not receive the enlarged scale");
            }

            player.setShiftKeyDown(true);
            skill.onPressed(instance, player, 0, 0);
            player.setShiftKeyDown(false);
            FormService.refresh(player);
            player.refreshDimensions();
            helper.assertTrue(near(player.getScale(), scale) && near(player.getBbWidth(), width) && near(player.getBbHeight(), height)
                    && near(player.getEyeHeight(), eyes) && near(FormService.view(player).bodyScale(), 1f),
                    "deactivating Giantification did not restore the original size");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void insectBodiesFollowEachRaceStageHeight(GameTestHelper helper) {
        for (String race : List.of("ant", "fire_ant", "divine_fire_ant", "wasp", "army_wasp", "centipede")) {
            ResourceLocation id = ResourceLocation.parse("mysticism:" + race);
            if (RaceAPI.getRaceRegistry().get(id) != null) {
                ServerPlayer p = playerOf(helper, id.toString());
                float expected = Player.STANDING_DIMENSIONS.height() * p.getScale();
                helper.assertTrue(near(p.getBbHeight(), expected), id + ": height " + p.getBbHeight() + " instead of " + expected);
            }
        }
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
