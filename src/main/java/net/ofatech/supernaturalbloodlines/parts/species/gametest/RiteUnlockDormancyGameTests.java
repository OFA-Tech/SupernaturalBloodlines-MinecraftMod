package net.ofatech.supernaturalbloodlines.parts.species.gametest;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.rite.RiteAdvancements;
import net.ofatech.supernaturalbloodlines.core.rite.RiteUnlockTable;
import net.ofatech.supernaturalbloodlines.parts.species.unlock.RiteUnlocks;

/**
 * What a player has learned of the rites is saved with their advancements, and the rites themselves are Enchanted data of the species rites part. The
 * two must not depend on each other: with that part off, or Enchanted missing, the rites are not loaded but every unlock advancement still is, and a
 * rite learned in a world that had the part keeps its progress. No Enchanted class is named, so this runs in every set the species part does.
 */
@PrefixGameTestTemplate(false)
public final class RiteUnlockDormancyGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private RiteUnlockDormancyGameTests() {
    }

    private static AdvancementHolder holder(ServerPlayer p, String id) {
        return p.server.getAdvancements().get(ResourceLocation.parse(id));
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void everyUnlockAdvancementIsLoadedWhateverIsOff(GameTestHelper helper) {
        ServerPlayer p = LineTestPlayer.createWithAdvancements(helper);
        helper.assertTrue(!RiteUnlockTable.GATED.isEmpty(), "no gated rite in the table");
        for (String rite : RiteUnlockTable.GATED.keySet()) {
            helper.assertTrue(holder(p, RiteAdvancements.known(rite)) != null && holder(p, RiteAdvancements.sealed(rite)) != null,
                    rite + ": an unlock advancement is not loaded, so a player's progress on it would be dropped at the next save");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aLearnedRiteKeepsItsProgressWhetherItsDataIsLoadedOrNot(GameTestHelper helper) throws java.io.IOException {
        LineTestPlayer p = LineTestPlayer.createWithAdvancements(helper);
        for (String rite : RiteUnlockTable.GATED.keySet()) {
            AdvancementHolder known = holder(p, RiteAdvancements.known(rite));
            helper.assertTrue(known != null, rite + ": its known advancement is not loaded");
            p.getAdvancements().award(known, RiteAdvancements.CRITERION);
        }
        RiteUnlocks.reconcile(p);
        p.reloadAdvancements();
        for (String rite : RiteUnlockTable.GATED.keySet()) {
            helper.assertTrue(RiteUnlocks.done(p, RiteAdvancements.known(rite)),
                    rite + ": what the player learned was dropped (the rite is " + (RiteUnlocks.present(p, rite) ? "loaded" : "not loaded") + ")");
        }
        helper.succeed();
    }
}
