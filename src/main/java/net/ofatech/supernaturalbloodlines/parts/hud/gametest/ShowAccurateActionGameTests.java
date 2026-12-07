package net.ofatech.supernaturalbloodlines.parts.hud.gametest;

import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.VampirismRegistries;
import de.teamlapen.vampirism.api.entity.player.skills.ISkill;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.skillmap.ShowLocks;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.hud.action.ActionService;
import net.ofatech.supernaturalbloodlines.parts.hud.action.FactionActions;
import net.ofatech.supernaturalbloodlines.parts.hud.action.LoadoutService;
import net.ofatech.supernaturalbloodlines.parts.hud.wheel.FactionProvider;

/**
 * R561: with {@code show_accurate_skills} on, a locked action is off the wheel and the six slots and cannot be toggled, while Infect, which the same skill (fledgling) gives, stays
 * usable; a slot that held a locked action is freed. Needs Vampirism. The tests pin the setting with {@link ShowLocks#overrideForTest} and clear it before they end.
 */
@PrefixGameTestTemplate(false)
public final class ShowAccurateActionGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final ResourceLocation BAT = ResourceLocation.parse("vampirism:bat");
    private static final ResourceLocation INFECT = ResourceLocation.parse("vampirism:infect");
    private static final ResourceLocation SUNSCREEN = ResourceLocation.parse("vampirism:sunscreen");
    private static final ResourceLocation REGEN = ResourceLocation.parse("vampirism:regen");

    private ShowAccurateActionGameTests() {
    }

    /** A vampire who owns fledgling (bat and infect), sunscreen and regeneration: the skills are enabled directly, as their own onEnable unlocks the actions. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static ServerPlayer vampire(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(VReference.VAMPIRE_FACTION, 14), "could not become a vampire");
        var handler = VampirismAPI.factionPlayerHandler(p).getCurrentFactionPlayer().orElseThrow().getSkillHandler();
        for (String id : List.of("vampirism:fledgling", "vampirism:sunscreen", "vampirism:vampire_regeneration")) {
            handler.enableSkill((ISkill) VampirismRegistries.SKILL.get().get(ResourceLocation.parse(id)), true);
        }
        return p;
    }

    private static List<ResourceLocation> wheel(ServerPlayer p) {
        return new FactionProvider().list(p).stream().map(e -> e.ref().id()).toList();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aLockedActionIsOffTheWheelAndTheSlotsAndCannotBeToggled(GameTestHelper helper) {
        try {
            ServerPlayer p = vampire(helper);
            ShowLocks.overrideForTest(false);
            helper.assertTrue(FactionActions.unlockedIds(p).containsAll(List.of(BAT, SUNSCREEN, INFECT, REGEN)), "setup: the actions are not unlocked: " + FactionActions.unlockedIds(p));
            helper.assertTrue(wheel(p).containsAll(List.of(BAT, SUNSCREEN)), "setup: the wheel does not list them: " + wheel(p));
            helper.assertTrue(LoadoutService.set(p, 2, BAT) == null && LoadoutService.set(p, 3, SUNSCREEN) == null, "setup: a slot refused the action");

            ShowLocks.overrideForTest(true);
            List<ResourceLocation> ids = FactionActions.unlockedIds(p);
            helper.assertTrue(!ids.contains(BAT) && !ids.contains(SUNSCREEN), "the action list still has a locked action: " + ids);
            helper.assertTrue(ids.contains(INFECT) && ids.contains(REGEN), "an action that is not locked left the list: " + ids);
            List<ResourceLocation> wheel = wheel(p);
            helper.assertTrue(!wheel.contains(BAT) && !wheel.contains(SUNSCREEN), "the wheel still lists a locked action: " + wheel);
            helper.assertTrue(wheel.contains(INFECT) && wheel.contains(REGEN), "the wheel lost an action that is not locked: " + wheel);
            helper.assertTrue(!FactionActions.unlocked(p, BAT) && FactionActions.unlocked(p, INFECT), "unlocked(): bat or infect");
            helper.assertTrue(LoadoutService.set(p, 4, BAT) != null, "a slot accepted a locked action");
            helper.assertTrue("not_unlocked".equals(FactionActions.toggleFor(p, BAT, -1)), "the toggle of a locked action was not refused as not unlocked");
            helper.assertTrue(ActionService.triggerById(p, BAT, -1, false) != null, "the wheel's trigger started a locked action");
            helper.assertTrue(!"not_unlocked".equals(FactionActions.toggleFor(p, INFECT, -1)), "infect is refused as locked");
            // the slots that held them are freed on the next sweep, and nothing else
            helper.assertTrue(LoadoutService.prune(p), "the sweep freed nothing");
            helper.assertTrue(LoadoutService.get(p).get(2).isEmpty() && LoadoutService.get(p).get(3).isEmpty(), "a slot still holds a locked action: " + LoadoutService.get(p).slots());

            ShowLocks.overrideForTest(false);
            helper.assertTrue(FactionActions.unlockedIds(p).containsAll(List.of(BAT, SUNSCREEN)) && LoadoutService.set(p, 2, BAT) == null, "OFF: the bat did not come back");
            helper.succeed();
        } finally {
            ShowLocks.overrideForTest(null);
        }
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void infectStaysUsableWhenOnlyTheBatIsLocked(GameTestHelper helper) {
        try {
            ServerPlayer p = vampire(helper);
            ShowLocks.overrideForTest(true);
            helper.assertTrue(ShowLocks.current().action("vampirism:bat") && !ShowLocks.current().action("vampirism:infect"), "the list does not lock the bat alone");
            helper.assertTrue(!ShowLocks.current().skill("vampirism:fledgling"), "fledgling is locked, and it gives infect");
            helper.assertTrue(LoadoutService.set(p, 1, INFECT) == null, "a slot refused infect");
            helper.assertTrue(wheel(p).contains(INFECT), "the wheel lost infect");
            helper.succeed();
        } finally {
            ShowLocks.overrideForTest(null);
        }
    }
}
