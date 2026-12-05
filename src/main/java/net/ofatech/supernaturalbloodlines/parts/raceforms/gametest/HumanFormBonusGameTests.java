package net.ofatech.supernaturalbloodlines.parts.raceforms.gametest;

import io.github.manasmods.manascore.race.api.ManasRace;
import io.github.manasmods.manascore.race.api.RaceAPI;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.raceform.FamilyTable;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.raceforms.FamilyTables;
import net.ofatech.supernaturalbloodlines.parts.raceforms.FormService;
import net.ofatech.supernaturalbloodlines.parts.raceforms.HumanFormBonus;
import net.ofatech.supernaturalbloodlines.parts.raceforms.RaceFormsConfig;

/** The human form's bonus: ten percent of the race's positive modifiers taken back by one transient modifier, gone in true form. */
@PrefixGameTestTemplate(false)
public final class HumanFormBonusGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final String TABLE_HEAD = "{\"families\":{\"t\":{\"look\":\"pieces\",\"route\":{\"kind\":\"rite\",\"rite\":\"shed_skin\"}}},\"races\":{\"";

    private HumanFormBonusGameTests() {
    }

    /** A Tensura race that gives a positive modifier on an attribute that is not size, with the attribute, its operation and the summed amount. */
    private record Pick(ResourceLocation race, Holder<Attribute> attribute, AttributeModifier.Operation op, double sum) {
    }

    private static Pick pick() {
        for (ManasRace race : RaceAPI.getRaceRegistry()) {
            ResourceLocation id = RaceAPI.getRaceRegistry().getId(race);
            if (id == null || !id.getNamespace().equals("tensura")) {
                continue;
            }
            for (var e : race.getAttributeModifiers().entrySet()) {
                if (e.getValue().amount() > 0 && !e.getKey().is(Attributes.SCALE) && !e.getKey().is(io.github.manasmods.tensura.registry.attribute.TensuraAttributes.WIDTH_MULTIPLIER)
                        && !e.getKey().is(io.github.manasmods.tensura.registry.attribute.TensuraAttributes.HEIGHT_MULTIPLIER)) {
                    return new Pick(id, e.getKey(), e.getValue().operation(), e.getValue().amount());
                }
            }
        }
        return null;
    }

    private static FamilyTable table(Pick pick) {
        return FamilyTable.parse(List.of(new FamilyTable.Source("test", TABLE_HEAD + pick.race() + "\":\"t\"}}")), "{}");
    }

    private static ServerPlayer humanPlayer(GameTestHelper helper, Pick pick) {
        ServerPlayer p = TestPlayers.create(helper);
        RaceAPI.getRaceFrom(p).setRace(pick.race(), false);
        FormService.refresh(p);
        return p;
    }

    private static void inHuman(GameTestHelper helper, ServerPlayer p) {
        FormService.unlock(p, "rite:shed_skin");
        helper.assertTrue(FormService.switchTo(p, Form.HUMAN) == net.ofatech.supernaturalbloodlines.core.raceform.FormRules.Switch.OK, "setup: the switch was refused");
    }

    private static AttributeModifier ours(ServerPlayer p, Pick pick) {
        AttributeInstance ai = p.getAttribute(pick.attribute());
        return ai == null ? null : ai.getModifier(HumanFormBonus.id(pick.op()));
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void humanFormScalesTheRaceBonusToNinetyPercent(GameTestHelper helper) {
        Pick pick = pick();
        helper.assertTrue(pick != null, "no Tensura race gives a positive modifier: the penalty has nothing to act on");
        FamilyTable saved = FamilyTables.current();
        FamilyTables.set(table(pick));
        try {
            ServerPlayer p = humanPlayer(helper, pick);
            helper.assertTrue(ours(p, pick) == null, "the true form carries the penalty");
            double before = p.getAttribute(pick.attribute()).getValue();
            inHuman(helper, p);
            AttributeModifier m = ours(p, pick);
            helper.assertTrue(m != null && Math.abs(m.amount() + 0.10 * pick.sum()) < 1e-9, "the penalty is " + (m == null ? "missing" : m.amount()) + ", wanted " + (-0.10 * pick.sum()));
            helper.assertTrue(p.getAttribute(pick.attribute()).getValue() <= before, "the human form is stronger than the true form");
            FormService.switchTo(p, Form.TRUE);
        } finally {
            FamilyTables.set(saved);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void switchingBackRemovesTheModifier(GameTestHelper helper) {
        Pick pick = pick();
        helper.assertTrue(pick != null, "no Tensura race gives a positive modifier");
        FamilyTable saved = FamilyTables.current();
        FamilyTables.set(table(pick));
        try {
            ServerPlayer p = humanPlayer(helper, pick);
            inHuman(helper, p);
            FormService.forceTrue(p, "test");
            helper.assertTrue(ours(p, pick) == null, "the penalty stayed after the return to true form");
        } finally {
            FamilyTables.set(saved);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void loginReappliesIt(GameTestHelper helper) {
        Pick pick = pick();
        helper.assertTrue(pick != null, "no Tensura race gives a positive modifier");
        FamilyTable saved = FamilyTables.current();
        FamilyTables.set(table(pick));
        try {
            ServerPlayer p = humanPlayer(helper, pick);
            inHuman(helper, p);
            p.getAttribute(pick.attribute()).removeModifier(HumanFormBonus.id(pick.op()));
            FormService.refresh(p);
            helper.assertTrue(ours(p, pick) != null, "a transient modifier lost to a relog was not rebuilt from the saved form");
        } finally {
            FamilyTables.set(saved);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void penaltyZeroChangesNothing(GameTestHelper helper) {
        Pick pick = pick();
        helper.assertTrue(pick != null, "no Tensura race gives a positive modifier");
        FamilyTable saved = FamilyTables.current();
        FamilyTables.set(table(pick));
        RaceFormsConfig.override("human_form_penalty", 0.0);
        try {
            ServerPlayer p = humanPlayer(helper, pick);
            inHuman(helper, p);
            helper.assertTrue(ours(p, pick) == null, "a zero penalty added a modifier");
        } finally {
            RaceFormsConfig.override("human_form_penalty", null);
            FamilyTables.set(saved);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void sizeIsNotABonus(GameTestHelper helper) {
        Pick pick = pick();
        helper.assertTrue(pick != null, "no Tensura race gives a positive modifier");
        FamilyTable saved = FamilyTables.current();
        FamilyTables.set(table(pick));
        try {
            ServerPlayer p = humanPlayer(helper, pick);
            inHuman(helper, p);
            AttributeInstance scale = p.getAttribute(Attributes.SCALE);
            for (AttributeModifier.Operation op : AttributeModifier.Operation.values()) {
                helper.assertTrue(scale == null || scale.getModifier(HumanFormBonus.id(op)) == null, "the penalty touches size");
            }
        } finally {
            FamilyTables.set(saved);
        }
        helper.succeed();
    }
}
