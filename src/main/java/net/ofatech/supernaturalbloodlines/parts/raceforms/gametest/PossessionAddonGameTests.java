package net.ofatech.supernaturalbloodlines.parts.raceforms.gametest;

import java.lang.reflect.Method;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.mimicry.BodyChoice;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicView;
import net.ofatech.supernaturalbloodlines.core.raceform.PossessedBody;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.raceforms.routes.PossessionBodies;
import net.ofatech.supernaturalbloodlines.shared.raceform.RaceFormSaved;

/** The addons' possessions, each test only with its addon installed (registered by {@code RaceFormsPart}). */
@PrefixGameTestTemplate(false)
public final class PossessionAddonGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private PossessionAddonGameTests() {
    }

    /** Infinity Stones' SoulNet draws the real mob itself: the player is an invisible ghost, keeps no body of ours and gets none drawn. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void infinitySoulNetMobIsLeftToTheAddon(GameTestHelper helper) throws ReflectiveOperationException {
        if (!ModList.get().isLoaded("infinity")) {
            helper.succeed();
            return;
        }
        ServerPlayer p = TestPlayers.create(helper);
        Mob zombie = helper.spawn(EntityType.ZOMBIE, 2, 2, 2);
        Class<?> possession = Class.forName("com.infinitystones.tensura.soul.Possession");
        // startMob itself needs a player tracked by the chunk map, which a test player is not; ghostFlags is the part of it that changes the player
        Method ghostFlags = possession.getDeclaredMethod("ghostFlags", ServerPlayer.class);
        ghostFlags.setAccessible(true);
        ghostFlags.invoke(null, p);
        PossessionBodies.settle(p);
        helper.assertTrue(p.isInvisible() && !zombie.isRemoved(), "setup: not a ghost beside a live mob");
        helper.assertTrue(p.getData(RaceFormSaved.POSSESSED).equals(PossessedBody.NONE), "a SoulNet ghost kept a body of ours");
        helper.assertTrue(BodyChoice.decide(p.getData(net.ofatech.supernaturalbloodlines.shared.mimicry.MimicSaved.VIEW), p.getData(RaceFormSaved.POSSESSED).active(),
                p.isInvisible(), false) == BodyChoice.Choice.NONE, "we draw over the ghost");
        helper.succeed();
    }

    /** Re:Zero's Spirit Possession is caught where it discards the mob it takes. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void rezeroSpiritPossessionIsHooked(GameTestHelper helper) {
        if (!ModList.get().isLoaded("rezero_tensura")) {
            helper.succeed();
            return;
        }
        for (String skill : new String[] {"SlothSkill", "WitchOfSlothSkill"}) {
            try {
                boolean hooked = java.util.Arrays.stream(Class.forName("com.killk.rezerotensura.skills." + skill).getDeclaredMethods())
                        .anyMatch(m -> m.getName().contains("supernaturalbloodlines$possessed"));
                helper.assertTrue(hooked, "the Spirit Possession hook did not land on " + skill);
            } catch (ClassNotFoundException e) {
                helper.fail(skill + " is gone from Re:Zero: " + e);
            }
        }
        helper.succeed();
    }
}
