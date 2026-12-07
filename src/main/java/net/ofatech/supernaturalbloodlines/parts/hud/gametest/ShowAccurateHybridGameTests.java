package net.ofatech.supernaturalbloodlines.parts.hud.gametest;

import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.entity.player.actions.IAction;
import de.teamlapen.vampirism.api.entity.player.actions.IActionHandler;
import de.teamlapen.werewolves.api.WReference;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.core.skillmap.ShowLocks;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.hud.action.FactionActions;
import net.ofatech.supernaturalbloodlines.parts.hud.action.LoadoutService;
import net.ofatech.supernaturalbloodlines.parts.hud.wheel.FactionProvider;

/**
 * R561: the actions {@code show_accurate_skills} locks are also off the wheel and slots of a hybrid type's vampire side (R524: it obeys the same locks) and of a werewolf (Howling is
 * locked, Frightening is not). Needs Vampirism and Werewolves.
 */
@PrefixGameTestTemplate(false)
public final class ShowAccurateHybridGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final ResourceLocation REGEN = ResourceLocation.parse("vampirism:regen");
    private static final ResourceLocation TELEPORT = ResourceLocation.parse("vampirism:teleport");
    private static final ResourceLocation HISSING = ResourceLocation.parse("vampirism:hissing");
    private static final ResourceLocation HOWLING = ResourceLocation.parse("werewolves:howling");
    private static final ResourceLocation FEAR = ResourceLocation.parse("werewolves:fear");

    private ShowAccurateHybridGameTests() {
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void unlock(IActionHandler handler, ResourceLocation... ids) {
        for (ResourceLocation id : ids) {
            handler.unlockActions(List.of((IAction) FactionActions.byId(id)));
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static IActionHandler vampireSide(ServerPlayer p) {
        return (IActionHandler) VampirismAPI.vampirePlayer(p).getActionHandler();
    }

    private static List<ResourceLocation> wheel(ServerPlayer p) {
        return new FactionProvider().list(p).stream().map(e -> e.ref().id()).toList();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHybridsLockedVampireActionsAreOffItsWheelAndSlots(GameTestHelper helper) {
        try {
            for (Species s : new Species[] {Species.HYBRID, Species.ORIGINAL_HYBRID, Species.TRIBRID}) {
                ServerPlayer p = BiteHybridGameTests.hybrid(helper, s, 0);
                unlock(vampireSide(p), REGEN, TELEPORT, HISSING);
                ShowLocks.overrideForTest(false);
                helper.assertTrue(FactionActions.unlockedIds(p).containsAll(List.of(REGEN, TELEPORT, HISSING)) && wheel(p).containsAll(List.of(REGEN, TELEPORT, HISSING)),
                        s + " setup: the vampire actions are not usable: " + FactionActions.unlockedIds(p));
                helper.assertTrue(LoadoutService.set(p, 2, TELEPORT) == null, s + " setup: a slot refused teleport");
                ShowLocks.overrideForTest(true);
                helper.assertTrue(!FactionActions.unlockedIds(p).contains(TELEPORT) && !FactionActions.unlockedIds(p).contains(HISSING), s + ": the list has a locked action");
                helper.assertTrue(!wheel(p).contains(TELEPORT) && !wheel(p).contains(HISSING), s + ": the wheel lists a locked action");
                helper.assertTrue(FactionActions.unlockedIds(p).contains(REGEN) && wheel(p).contains(REGEN), s + ": regeneration, which is not locked, left the wheel");
                helper.assertTrue(LoadoutService.set(p, 3, TELEPORT) != null && LoadoutService.set(p, 3, REGEN) == null, s + ": the slots");
                helper.assertTrue("not_unlocked".equals(FactionActions.toggleFor(p, TELEPORT, -1)), s + ": the toggle of a locked action was not refused");
                helper.assertTrue(LoadoutService.prune(p) && LoadoutService.get(p).get(2).isEmpty(), s + ": the slot with the locked action was not freed");
            }
            helper.succeed();
        } finally {
            ShowLocks.overrideForTest(null);
        }
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aWerewolfsHowlingIsLockedAndFrighteningIsNot(GameTestHelper helper) {
        try {
            ServerPlayer p = TestPlayers.create(helper);
            helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(WReference.WEREWOLF_FACTION, 14), "could not become a werewolf");
            @SuppressWarnings({"unchecked", "rawtypes"})
            IActionHandler handler = (IActionHandler) VampirismAPI.factionPlayerHandler(p).getCurrentFactionPlayer().orElseThrow().getActionHandler();
            unlock(handler, HOWLING, FEAR);
            ShowLocks.overrideForTest(false);
            helper.assertTrue(FactionActions.unlockedIds(p).containsAll(List.of(HOWLING, FEAR)), "setup: " + FactionActions.unlockedIds(p));
            ShowLocks.overrideForTest(true);
            helper.assertTrue(!FactionActions.unlockedIds(p).contains(HOWLING) && !wheel(p).contains(HOWLING), "howling is still on the list or the wheel");
            helper.assertTrue(FactionActions.unlockedIds(p).contains(FEAR) && wheel(p).contains(FEAR), "frightening, which is not locked, left");
            helper.assertTrue(LoadoutService.set(p, 2, HOWLING) != null && LoadoutService.set(p, 2, FEAR) == null, "the slots");
            helper.assertTrue("not_unlocked".equals(FactionActions.toggleFor(p, HOWLING, -1)), "howling was toggled");
            helper.succeed();
        } finally {
            ShowLocks.overrideForTest(null);
        }
    }
}
