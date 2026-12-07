package net.ofatech.supernaturalbloodlines.parts.species.gametest;

import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.VampirismAPI;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.core.network.HallucinationPayload;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesConfig;
import net.ofatech.supernaturalbloodlines.parts.species.hunter.HunterEvents;
import net.ofatech.supernaturalbloodlines.parts.species.phoenix.HuntersCurseTimed;
import net.ofatech.supernaturalbloodlines.parts.species.phoenix.PhoenixData;

/** The Hunter's Curse, wider (R826): whoever kills a player hunter hallucinates for a while, with no damage. Needs Vampirism only. */
@PrefixGameTestTemplate(false)
public final class HuntersCurseGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private HuntersCurseGameTests() {}

    private static ServerPlayer hunter(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.createMortal(helper);
        VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(VReference.HUNTER_FACTION, 1);
        return p;
    }

    private static void kill(ServerPlayer killer, ServerPlayer victim) {
        NeoForge.EVENT_BUS.post(new LivingDeathEvent(victim, victim.damageSources().source(DamageTypes.GENERIC_KILL, killer)));
    }

    private static void clean(PhoenixData data, ServerPlayer... players) {
        HunterEvents.overrideOnline(null);
        HallucinationPayload.overrideSpy(null);
        SpeciesConfig.overrideHuntersCurse(null);
        for (ServerPlayer p : players) {
            data.lift(p.getUUID());
            VampirismAPI.factionPlayerHandler(p).leaveFaction(false);
            BloodlineAccess.set(p, BloodlineState.NONE);
        }
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void killingAHunterGivesTheKillerHallucinationsForAWhile(GameTestHelper helper) {
        ServerPlayer victim = hunter(helper);
        ServerPlayer killer = TestPlayers.createMortal(helper);
        PhoenixData data = PhoenixData.get(killer.server);
        List<HallucinationPayload.Kind> seen = new ArrayList<>();
        HallucinationPayload.overrideSpy((who, kind) -> {
            if (who == killer) {
                seen.add(kind);
            }
        });
        HunterEvents.overrideOnline(server -> List.of(victim, killer));
        float health = killer.getHealth();
        try {
            kill(killer, victim);
            helper.assertTrue(HuntersCurseTimed.cursed(killer), "the killer of a hunter is not cursed");
            long until = data.cursedUntil(killer.getUUID());
            long now = killer.server.overworld().getGameTime();
            helper.assertTrue(until - now > 23000 && until - now <= 24000, "the curse lasts " + (until - now) + " ticks, not about 24000");
            HuntersCurseTimed.tick(killer.server, killer.server.getTickCount() + 600);
            helper.assertTrue(seen.size() == 1, "no hallucination came when one was due: " + seen);
            helper.assertTrue(killer.getHealth() == health, "the curse did real damage");
        } finally {
            clean(data, victim, killer);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHunterWhoKillsAHunterIsNotCursed(GameTestHelper helper) {
        ServerPlayer victim = hunter(helper);
        ServerPlayer killer = hunter(helper);
        PhoenixData data = PhoenixData.get(killer.server);
        try {
            kill(killer, victim);
            helper.assertTrue(!HuntersCurseTimed.cursed(killer), "a hunter was cursed for killing a hunter");
        } finally {
            clean(data, victim, killer);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHunterOfTheFiveKeepsTheOlderCurseOnly(GameTestHelper helper) {
        ServerPlayer victim = hunter(helper);
        BloodlineAccess.set(victim, BloodlineState.NONE.toBuilder().species(Species.HUNTER_OF_THE_FIVE).build());
        ServerPlayer killer = TestPlayers.createMortal(helper);
        PhoenixData data = PhoenixData.get(killer.server);
        try {
            kill(killer, victim);
            helper.assertTrue(!HuntersCurseTimed.cursed(killer), "the timed curse was added to R83's");
        } finally {
            clean(data, victim, killer);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void withTheSwitchOffNobodyIsCursed(GameTestHelper helper) {
        ServerPlayer victim = hunter(helper);
        ServerPlayer killer = TestPlayers.createMortal(helper);
        PhoenixData data = PhoenixData.get(killer.server);
        SpeciesConfig.overrideHuntersCurse(false);
        try {
            kill(killer, victim);
            helper.assertTrue(!HuntersCurseTimed.cursed(killer), "the switch is off and the killer is cursed");
        } finally {
            clean(data, victim, killer);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aKillerOfANonHunterIsNotCursed(GameTestHelper helper) {
        ServerPlayer victim = TestPlayers.createMortal(helper);
        ServerPlayer killer = TestPlayers.createMortal(helper);
        PhoenixData data = PhoenixData.get(killer.server);
        try {
            kill(killer, victim);
            helper.assertTrue(!HuntersCurseTimed.cursed(killer), "killing a human cursed the killer");
        } finally {
            clean(data, victim, killer);
        }
        helper.succeed();
    }
}
