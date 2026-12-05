package net.ofatech.supernaturalbloodlines.parts.raceforms.gametest;

import io.github.manasmods.manascore.race.api.RaceAPI;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.core.raceform.FormRules.Switch;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.raceforms.FormService;

/** Without Enchanted there are no rites, so a rite family stays in true form; Tensura's own routes and the forms themselves are not affected. */
@PrefixGameTestTemplate(false)
public final class FormsWithoutEnchantedGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private FormsWithoutEnchantedGameTests() {
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theRitesExistExactlyWhereEnchantedAndTensuraAre(GameTestHelper helper) {
        boolean rites = ModList.get().isLoaded("enchanted") && ModList.get().isLoaded("tensura") && EnabledParts.isEnabled("enchantedTensura");
        helper.assertTrue(rites == EnabledParts.isEnabled("enchantedTensura") && (!rites || ModList.get().isLoaded("enchanted")), "the rite part is on without Enchanted");
        ServerPlayer p = TestPlayers.create(helper);
        RaceAPI.getRaceFrom(p).setRace(ResourceLocation.parse("tensura:orc"), false);
        FormService.refresh(p);
        helper.assertTrue(FormService.view(p).family().equals("orc") && FormService.view(p).form() == Form.TRUE, "an orc has no form view: " + FormService.view(p));
        helper.assertTrue(FormService.switchTo(p, Form.HUMAN) == Switch.LOCKED, "an orc with no rite is not locked");
        helper.succeed();
    }
}
