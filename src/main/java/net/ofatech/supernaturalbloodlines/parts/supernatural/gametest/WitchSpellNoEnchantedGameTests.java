package net.ofatech.supernaturalbloodlines.parts.supernatural.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.attachment.ModAttachments;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.core.supernatural.SkillTable;
import net.ofatech.supernaturalbloodlines.core.supernatural.SupernaturalRace;
import net.ofatech.supernaturalbloodlines.core.witch.SpellCatalogue;
import net.ofatech.supernaturalbloodlines.core.witch.WitchMagic;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.supernatural.witch.WitchCasting;
import net.ofatech.supernaturalbloodlines.parts.supernatural.witch.WitchMagicService;
import net.ofatech.supernaturalbloodlines.shared.admin.AdminEntries;
import net.ofatech.supernaturalbloodlines.shared.admin.AdminRows;
import net.ofatech.supernaturalbloodlines.shared.hud.ExtraActions;

/** R780: without Enchanted the witch spells do not exist: no action, no skill-map node, no mana pool, no Admin row. Registered only in a run without Enchanted. */
@PrefixGameTestTemplate(false)
public final class WitchSpellNoEnchantedGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private WitchSpellNoEnchantedGameTests() {
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void noWitchSpellIsOnTheWheel(GameTestHelper helper) {
        for (SpellCatalogue.Spell s : SpellCatalogue.ALL) {
            helper.assertTrue(ExtraActions.get(WitchCasting.id(s)).isEmpty(), s.key() + " is installed as an action without Enchanted");
        }
        helper.assertTrue(ExtraActions.get(net.ofatech.supernaturalbloodlines.parts.supernatural.witch.WitchLinks.ACTION_ID).isEmpty(), "Link magic is installed as an action without Enchanted");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void noWitchSpellNodeIsOnTheSkillMap(GameTestHelper helper) {
        SkillTable table = SkillTable.current();
        for (SpellCatalogue.Spell s : SpellCatalogue.ALL) {
            helper.assertTrue(table.skill(s.skill()).isEmpty(), s.skill() + " is in the catalogue without Enchanted");
            for (SupernaturalRace race : SupernaturalRace.values()) {
                helper.assertTrue(!table.tree(race).lists(s.skill()), race.id() + " lists " + s.skill() + " without Enchanted");
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aWitchGetsNoManaPoolAndCannotCast(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().species(Species.WITCH).build());
        try {
            helper.assertTrue(!WitchMagicService.enabled(), "the spells are on without Enchanted");
            WitchMagicService.tick(p);
            helper.assertTrue(WitchMagicService.get(p).equals(WitchMagic.NONE), "a witch got a mana pool without Enchanted: " + WitchMagicService.get(p));
            for (SpellCatalogue.Spell s : SpellCatalogue.ALL) {
                helper.assertTrue(!WitchCasting.available(p, s), s.key() + " is available without Enchanted");
                helper.assertTrue(WitchCasting.cast(p, s, null) != null, s.key() + " was cast without Enchanted");
            }
            helper.assertTrue(WitchMagicService.get(p).equals(WitchMagic.NONE), "a refused cast touched the pool");
        } finally {
            BloodlineAccess.set(p, BloodlineState.NONE);
            p.setData(ModAttachments.WITCH_MAGIC, WitchMagic.NONE);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void noWitchSpellRowIsOnTheAdminPage(GameTestHelper helper) {
        String prefix = AdminEntries.SUPERNATURAL_FILE + ":witch_";
        helper.assertTrue(AdminEntries.ALL.stream().anyMatch(e -> e.id().startsWith(prefix)), "the witch spell rows are gone from the entries");
        for (AdminRows.Row r : AdminRows.of(AdminEntries.ALL)) {
            helper.assertTrue(!r.id().startsWith(prefix), r.id() + " is shown without Enchanted");
        }
        helper.succeed();
    }
}
