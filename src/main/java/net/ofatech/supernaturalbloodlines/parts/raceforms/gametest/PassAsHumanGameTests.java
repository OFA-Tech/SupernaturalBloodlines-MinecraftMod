package net.ofatech.supernaturalbloodlines.parts.raceforms.gametest;

import io.github.manasmods.manascore.race.api.RaceAPI;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.raceforms.FormService;
import net.ofatech.supernaturalbloodlines.shared.raceform.LooksHuman;

/** Passing as human: Tensura's human NPCs take no target of a player whose form looks human, and a true form is hunted as before. */
@PrefixGameTestTemplate(false)
public final class PassAsHumanGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private PassAsHumanGameTests() {
    }

    private static ServerPlayer slime(GameTestHelper helper, boolean human) {
        ServerPlayer p = TestPlayers.create(helper);
        RaceAPI.getRaceFrom(p).setRace(ResourceLocation.parse("tensura:slime"), false);
        FormService.refresh(p);
        if (human) {
            FormService.unlock(p, "rite:shed_skin");
            helper.assertTrue(FormService.switchTo(p, Form.HUMAN) == net.ofatech.supernaturalbloodlines.core.raceform.FormRules.Switch.OK, "setup: the switch was refused");
        }
        return p;
    }

    private static Mob npc(GameTestHelper helper, String id) {
        var type = BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse(id));
        helper.assertTrue(BuiltInRegistries.ENTITY_TYPE.containsKey(ResourceLocation.parse(id)), id + " is not registered");
        Mob mob = (Mob) type.create(helper.getLevel());
        helper.assertTrue(mob != null, id + " could not be created");
        mob.moveTo(helper.absoluteVec(new net.minecraft.world.phys.Vec3(1, 1, 1)));
        return mob;
    }

    private static void passes(GameTestHelper helper, String id, boolean human) {
        ServerPlayer p = slime(helper, human);
        Mob mob = npc(helper, id);
        mob.setTarget(p);
        if (human) {
            helper.assertTrue(mob.getTarget() == null, id + " took a human-looking slime as its target");
        } else {
            helper.assertTrue(mob.getTarget() == p, id + " did not take a monster as its target");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void humanFormPassesAtFalmuthKnight(GameTestHelper helper) {
        passes(helper, "tensura:falmuth_knight", true);
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void trueFormDoesNotPassAtFalmuthKnight(GameTestHelper helper) {
        passes(helper, "tensura:falmuth_knight", false);
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void humanFormPassesAtHinata(GameTestHelper helper) {
        passes(helper, "tensura:hinata_sakaguchi", true);
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void trueFormDoesNotPassAtHinata(GameTestHelper helper) {
        passes(helper, "tensura:hinata_sakaguchi", false);
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void anNpcStillAnswersABlowFromAHumanLookingPlayer(GameTestHelper helper) {
        ServerPlayer p = slime(helper, true);
        Mob mob = npc(helper, "tensura:falmuth_knight");
        mob.setLastHurtByMob(p);
        mob.setTarget(p);
        helper.assertTrue(mob.getTarget() == p, "a knight that was struck forgot who struck it");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theSeamAnswersByTheFormAndTheRace(GameTestHelper helper) {
        ServerPlayer monster = slime(helper, false);
        ServerPlayer human = slime(helper, true);
        helper.assertTrue(!LooksHuman.of(monster, false) && LooksHuman.of(monster, true), "a true form does not follow its race");
        helper.assertTrue(LooksHuman.of(human, false), "a human form does not look human");
        helper.succeed();
    }
}
