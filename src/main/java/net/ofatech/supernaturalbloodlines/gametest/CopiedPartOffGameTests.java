package net.ofatech.supernaturalbloodlines.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.core.copied.Catalogue;
import net.ofatech.supernaturalbloodlines.parts.copiedabilities.CopiedActions;
import net.ofatech.supernaturalbloodlines.shared.hud.ExtraActions;

/** What exists exactly while the copiedAbilities part is on. Runs in every matrix run, so the part-off sets prove the off side. */
@GameTestHolder(SupernaturalBloodlines.MODID)
@PrefixGameTestTemplate(false)
public final class CopiedPartOffGameTests {
    private CopiedPartOffGameTests() {
    }

    @GameTest(template = "empty")
    public static void theTenActionsExistExactlyWhileThePartIsOn(GameTestHelper helper) {
        boolean on = EnabledParts.isEnabled("copiedAbilities");
        helper.assertTrue(CopiedActions.installed() == on, "the part is " + (on ? "on" : "off") + " and the actions are " + (CopiedActions.installed() ? "installed" : "not installed"));
        for (String kind : Catalogue.KINDS) {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "copied_" + kind);
            helper.assertTrue(ExtraActions.get(id).isPresent() == on, "the action " + id + " is " + (ExtraActions.get(id).isPresent() ? "there" : "missing") + " with the part " + (on ? "on" : "off"));
        }
        helper.succeed();
    }
}
