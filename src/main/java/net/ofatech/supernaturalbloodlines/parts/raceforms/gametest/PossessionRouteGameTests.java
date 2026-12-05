package net.ofatech.supernaturalbloodlines.parts.raceforms.gametest;

import io.github.manasmods.manascore.race.api.RaceAPI;
import io.github.manasmods.tensura.entity.variant.BoneGolemVariant;
import io.github.manasmods.tensura.storage.TensuraStorages;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.core.raceform.FormRules.Switch;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.raceforms.FormService;
import net.ofatech.supernaturalbloodlines.parts.raceforms.routes.PossessionRoute;

/** The Possession route: the golem body is the human form, and nothing else is. */
@PrefixGameTestTemplate(false)
public final class PossessionRouteGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private PossessionRouteGameTests() {
    }

    private static ServerPlayer playerOf(GameTestHelper helper, String race) {
        ServerPlayer p = TestPlayers.create(helper);
        RaceAPI.getRaceFrom(p).setRace(ResourceLocation.parse(race), false);
        FormService.refresh(p);
        return p;
    }

    private static void golem(ServerPlayer p, boolean in) {
        var instance = RaceAPI.getRaceFrom(p).getRace().orElseThrow();
        instance.getOrCreateTag().putBoolean("BoneGolem", in);
        instance.markDirty();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void golemBodyShowsHuman(GameTestHelper helper) {
        ServerPlayer p = playerOf(helper, "tensura:lesser_daemon");
        helper.assertTrue(FormService.view(p).form() == Form.TRUE && FormService.view(p).family().equals("daemon"), "setup: " + FormService.view(p));
        golem(p, true);
        FormService.refresh(p);
        helper.assertTrue(PossessionRoute.inGolemBody(p) && FormService.view(p).form() == Form.HUMAN, "a daemon in a golem shows " + FormService.view(p));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void leavingTheGolemShowsTrue(GameTestHelper helper) {
        ServerPlayer p = playerOf(helper, "tensura:lesser_daemon");
        golem(p, true);
        FormService.refresh(p);
        golem(p, false);
        FormService.refresh(p);
        helper.assertTrue(FormService.view(p).form() == Form.TRUE && FormService.state(p).current() == Form.TRUE, "out of the golem the daemon shows " + FormService.view(p));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void golemDestroyedOrResetReturnsToTrue(GameTestHelper helper) {
        ServerPlayer p = playerOf(helper, "tensura:lesser_daemon");
        golem(p, true);
        FormService.refresh(p);
        // what Tensura's death handler and the reset scroll call; neither fires an event, so the route must notice by itself
        BoneGolemVariant.removeBoneGolemFromRace(p, RaceAPI.getRaceFrom(p).getRace().orElseThrow());
        FormService.refresh(p);
        helper.assertTrue(!PossessionRoute.inGolemBody(p) && FormService.view(p).form() == Form.TRUE, "after the golem is gone the daemon shows " + FormService.view(p));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void switchByButtonIsGolem(GameTestHelper helper) {
        ServerPlayer p = playerOf(helper, "tensura:lesser_daemon");
        helper.assertTrue(FormService.switchTo(p, Form.HUMAN) == Switch.GOLEM, "a daemon can switch by button");
        helper.assertTrue(FormService.switchTo(p, Form.TRUE) == Switch.GOLEM, "a daemon can switch back by button");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void spiritualPlayerKeepsTrueForm(GameTestHelper helper) {
        ServerPlayer p = playerOf(helper, "tensura:lesser_daemon");
        TensuraStorages.getExistenceFrom(p).setSpiritualForm(true);
        FormService.refresh(p);
        helper.assertTrue(PossessionRoute.spirit(p) && FormService.view(p).form() == Form.TRUE, "a spirit out of body shows " + FormService.view(p));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aNonPossessionFamilyIgnoresTheFlag(GameTestHelper helper) {
        ServerPlayer p = playerOf(helper, "tensura:slime");
        golem(p, true);
        FormService.refresh(p);
        helper.assertTrue(FormService.view(p).form() == Form.TRUE, "a slime with the flag shows " + FormService.view(p));
        helper.succeed();
    }
}
