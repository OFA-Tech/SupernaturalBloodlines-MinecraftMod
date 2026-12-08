package net.ofatech.supernaturalbloodlines.parts.artifacts.gametest;

import static net.ofatech.supernaturalbloodlines.parts.artifacts.gametest.TouchGameTests.has;
import static net.ofatech.supernaturalbloodlines.parts.artifacts.gametest.TouchGameTests.hold;
import static net.ofatech.supernaturalbloodlines.parts.artifacts.gametest.TouchGameTests.item;
import static net.ofatech.supernaturalbloodlines.parts.artifacts.gametest.TouchGameTests.pocket;

import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.werewolves.api.WReference;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.gametest.PartGate;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.artifacts.ArtifactItems;
import net.ofatech.supernaturalbloodlines.parts.artifacts.MountainAsh;
import net.ofatech.supernaturalbloodlines.parts.artifacts.touch.Touch;
import net.ofatech.supernaturalbloodlines.parts.artifacts.werewolves.WolfsbaneStrains;

/** R552, R553 for the werewolf kinds. Links Werewolves, so it is registered only when Werewolves is loaded. */
@PrefixGameTestTemplate(false)
public final class TouchWerewolfGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private TouchWerewolfGameTests() {
    }

    private static ServerPlayer werewolf(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.createMortal(helper);
        helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(WReference.WEREWOLF_FACTION, 1), "could not make a werewolf");
        return p;
    }

    private static ServerPlayer hybrid(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.createMortal(helper);
        BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().species(Species.HYBRID).build());
        return p;
    }

    private static boolean untouched(ServerPlayer p) {
        return TouchGameTests.healthy(p) && !has(p, MobEffects.WEAKNESS);
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void wolfsbaneInHandBurnsAWerewolfNotAVampireOrAHuman(GameTestHelper helper) {
        for (String id : new String[] {"werewolves:wolfsbane", "supernaturalbloodlines:yellow_wolfsbane", "supernaturalbloodlines:northern_blue_wolfsbane",
                "supernaturalbloodlines:wolf_lichen"}) {
            ServerPlayer wolf = werewolf(helper);
            hold(wolf, item(id));
            Touch.scan(wolf);
            helper.assertTrue(TouchGameTests.lost(wolf, 1.0f) && has(wolf, MobEffects.WEAKNESS), id + " in hand did not burn a werewolf: " + wolf.getHealth());
        }
        ServerPlayer vampire = TouchGameTests.vampire(helper);
        hold(vampire, item("werewolves:wolfsbane"));
        Touch.scan(vampire);
        helper.assertTrue(untouched(vampire), "wolfsbane in hand hurt a vampire");
        ServerPlayer human = TouchGameTests.human(helper);
        hold(human, item("werewolves:wolfsbane"));
        Touch.scan(human);
        helper.assertTrue(untouched(human), "wolfsbane in hand hurt a human");
        helper.succeed();
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void wolfsbaneInAPocketOrAsSeedOrAshDoesNothing(GameTestHelper helper) {
        ServerPlayer wolf = werewolf(helper);
        pocket(wolf, item("werewolves:wolfsbane"));
        Touch.scan(wolf);
        helper.assertTrue(untouched(wolf), "wolfsbane in a pocket hurt a werewolf");
        for (String id : new String[] {"supernaturalbloodlines:yellow_wolfsbane_seeds", "supernaturalbloodlines:yellow_wolfsbane_ash", "supernaturalbloodlines:wolf_lichen_ash"}) {
            hold(wolf, item(id));
            Touch.scan(wolf);
        }
        helper.assertTrue(untouched(wolf), "a seed or an ash in hand hurt a werewolf");
        helper.succeed();
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void aWolfsbanePouchWeakensAWerewolfAndNeverBurns(GameTestHelper helper) {
        ServerPlayer wolf = werewolf(helper);
        pocket(wolf, WolfsbaneStrains.WOLFSBANE_POUCH.get());
        Touch.scan(wolf);
        helper.assertTrue(has(wolf, MobEffects.WEAKNESS) && TouchGameTests.healthy(wolf), "a wolfsbane pouch in a pocket: weakness=" + has(wolf, MobEffects.WEAKNESS) + " health=" + wolf.getHealth());
        ServerPlayer wolf2 = werewolf(helper);
        hold(wolf2, WolfsbaneStrains.WOLFSBANE_POUCH.get());
        Touch.scan(wolf2);
        helper.assertTrue(has(wolf2, MobEffects.WEAKNESS) && TouchGameTests.healthy(wolf2), "a wolfsbane pouch in hand burned or did not weaken");
        ServerPlayer vampire = TouchGameTests.vampire(helper);
        hold(vampire, WolfsbaneStrains.WOLFSBANE_POUCH.get());
        Touch.scan(vampire);
        helper.assertTrue(untouched(vampire), "a wolfsbane pouch weakened a vampire");
        ServerPlayer wolf3 = werewolf(helper);
        hold(wolf3, ArtifactItems.VERVAIN_POUCH.get());
        Touch.scan(wolf3);
        helper.assertTrue(untouched(wolf3), "a vervain pouch weakened a plain werewolf");
        helper.succeed();
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void aHybridFeelsBothHerbs(GameTestHelper helper) {
        if (PartGate.skipUnlessOn(helper, "species")) {
            return;
        }
        ServerPlayer a = hybrid(helper);
        hold(a, ArtifactItems.VERVAIN.get());
        Touch.scan(a);
        helper.assertTrue(TouchGameTests.lost(a, 1.0f), "vervain did not burn a hybrid: " + a.getHealth());
        ServerPlayer b = hybrid(helper);
        hold(b, item("werewolves:wolfsbane"));
        Touch.scan(b);
        helper.assertTrue(TouchGameTests.lost(b, 1.0f), "wolfsbane did not burn a hybrid: " + b.getHealth());
        helper.succeed();
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void aWerewolfCannotPickUpAshAndTheJarWeakensIt(GameTestHelper helper) {
        ServerPlayer wolf = werewolf(helper);
        ItemEntity dust = TouchGameTests.drop(helper, MountainAsh.DUST.get());
        dust.playerTouch(wolf);
        helper.assertTrue(!dust.isRemoved() && TouchGameTests.count(wolf, MountainAsh.DUST.get()) == 0, "a werewolf took the ash");
        hold(wolf, MountainAsh.JAR.get());
        Touch.scan(wolf);
        helper.assertTrue(has(wolf, MobEffects.WEAKNESS) && has(wolf, MobEffects.MOVEMENT_SLOWDOWN), "the jar in hand did not weaken and slow a werewolf");
        helper.succeed();
    }
}
