package net.ofatech.supernaturalbloodlines.parts.supernatural.gametest;

import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.VampirismRegistries;
import de.teamlapen.vampirism.api.entity.player.IFactionPlayer;
import de.teamlapen.vampirism.api.entity.player.actions.IAction;
import de.teamlapen.vampirism.api.entity.player.actions.IActionHandler;
import de.teamlapen.vampirism.api.entity.player.actions.ILastingAction;
import de.teamlapen.vampirism.api.entity.player.skills.ISkill;
import de.teamlapen.vampirism.api.entity.player.skills.ISkillHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.attachment.ModAttachments;
import net.ofatech.supernaturalbloodlines.core.skillmap.NodeIds;
import net.ofatech.supernaturalbloodlines.core.skillmap.NodeState;
import net.ofatech.supernaturalbloodlines.core.skillmap.NodeStatus;
import net.ofatech.supernaturalbloodlines.core.skillmap.Region;
import net.ofatech.supernaturalbloodlines.core.skillmap.ShowLocks;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.skillmap.vampirism.ForeignSource;
import net.ofatech.supernaturalbloodlines.parts.supernatural.showaccurate.ShowAccurateSync;
import net.ofatech.supernaturalbloodlines.parts.supernatural.skill.ModSkillService;
import net.ofatech.supernaturalbloodlines.parts.supernatural.skillmap.SkillMapService;

/**
 * R560-R563: {@code show_accurate_skills} on a plain Vampirism vampire. A locked skill is refused ON and bought OFF, through the map's route, the old route and Vampirism's own packet;
 * a child of a locked parent is bought ON and refused OFF (and a missing unlocked parent still blocks); the map shows the same states; an owned locked skill is suspended and its
 * points come back, then restored free, the list surviving a save, a load and a death; a locked action is cancelled on Vampirism's own key and a running one ends. Needs Vampirism.
 * The tests pin the setting with {@link ShowLocks#overrideForTest} and clear it before they end.
 */
@PrefixGameTestTemplate(false)
public final class ShowAccurateGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final String NV = "vampirism:night_vision";
    private static final String REGEN = "vampirism:vampire_regeneration";
    private static final String FLEDGLING = "vampirism:fledgling";
    private static final String SUNSCREEN = "vampirism:sunscreen";
    private static final String SPEED = "vampirism:vampire_speed";

    private record NoTarget() implements IAction.ActivationContext {
        @Override
        public java.util.Optional<net.minecraft.core.BlockPos> targetBlock() {
            return java.util.Optional.empty();
        }

        @Override
        public java.util.Optional<net.minecraft.world.entity.Entity> targetEntity() {
            return java.util.Optional.empty();
        }
    }

    private static final IAction.ActivationContext NO_TARGET = new NoTarget();

    private ShowAccurateGameTests() {}

    private static ServerPlayer vampire(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(VReference.VAMPIRE_FACTION, 14), "could not become a vampire");
        return p;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static ISkillHandler handler(ServerPlayer p) {
        return VampirismAPI.factionPlayerHandler(p).getCurrentFactionPlayer().orElseThrow().getSkillHandler();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static ISkill skill(String id) {
        return (ISkill) VampirismRegistries.SKILL.get().get(ResourceLocation.parse(id));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static boolean has(ServerPlayer p, String id) {
        return handler(p).isSkillEnabled(skill(id));
    }

    private static int left(ServerPlayer p) {
        return handler(p).getLeftSkillPoints();
    }

    private static String buy(ServerPlayer p, String id) {
        return ModSkillService.unlockAny(p, id).reason();
    }

    private static void own(GameTestHelper helper, ServerPlayer p, String... ids) {
        for (String id : ids) {
            helper.assertTrue(buy(p, id) == null, "setup: could not buy " + id);
        }
    }

    private static void on(boolean on) {
        ShowLocks.overrideForTest(on);
    }

    private static void off() {
        ShowLocks.overrideForTest(null);
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aLockedSkillIsRefusedWhenOnAndBoughtWhenOff(GameTestHelper helper) {
        try {
            ServerPlayer p = vampire(helper);
            own(helper, p, NV, REGEN, FLEDGLING);
            on(true);
            int points = left(p);
            helper.assertTrue("show_locked".equals(buy(p, SUNSCREEN)), "the old route did not refuse the locked skill");
            helper.assertTrue("show_locked".equals(SkillMapService.unlock(p, NodeIds.foreign(SUNSCREEN, Region.VAMPIRE))), "the map's route did not refuse the locked skill");
            helper.assertTrue(!has(p, SUNSCREEN) && left(p) == points, "a refused skill was bought or paid for");
            on(false);
            helper.assertTrue(buy(p, SUNSCREEN) == null && has(p, SUNSCREEN), "OFF: the skill could not be bought");
            helper.assertTrue(left(p) == points - skill(SUNSCREEN).getSkillPointCost(), "OFF: Vampirism's own price was not paid");
            helper.succeed();
        } finally {
            off();
        }
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aChildOfALockedParentIsBoughtWhenOnAndRefusedWhenOff(GameTestHelper helper) {
        try {
            ServerPlayer p = vampire(helper);
            own(helper, p, NV, REGEN, FLEDGLING);
            on(false);
            helper.assertTrue("parent_not_enabled".equals(buy(p, SPEED)), "OFF: the child of an unowned parent was not refused");
            on(true);
            int points = left(p);
            helper.assertTrue(buy(p, SPEED) == null, "ON: the child of a locked parent was refused");
            helper.assertTrue(has(p, SPEED) && !has(p, SUNSCREEN), "ON: the child is not owned, or the locked parent was bought");
            helper.assertTrue(left(p) == points - skill(SPEED).getSkillPointCost(), "ON: the child's own price was not paid");

            // a missing parent that is not locked still blocks the whole chain
            ServerPlayer q = vampire(helper);
            own(helper, q, NV);
            helper.assertTrue("parent_not_enabled".equals(buy(q, SPEED)), "ON: a child two nodes below an unowned free skill was bought");
            helper.succeed();
        } finally {
            off();
        }
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theMapShowsTheSameStatesTheServerAnswers(GameTestHelper helper) {
        try {
            ServerPlayer p = vampire(helper);
            own(helper, p, NV, REGEN, FLEDGLING);
            on(true);
            var status = ForeignSource.read(p).status();
            NodeStatus locked = status.get(NodeIds.foreign(SUNSCREEN, Region.VAMPIRE));
            helper.assertTrue(locked.equals(NodeStatus.SHOW_LOCKED), "the locked node: " + locked);
            NodeStatus child = status.get(NodeIds.foreign(SPEED, Region.VAMPIRE));
            helper.assertTrue(child.state() == NodeState.AVAILABLE, "the child of the locked node: " + child);
            helper.assertTrue(status.get(NodeIds.foreign(FLEDGLING, Region.VAMPIRE)).state() == NodeState.OWNED, "fledgling is owned");
            on(false);
            var plain = ForeignSource.read(p).status();
            helper.assertTrue(plain.get(NodeIds.foreign(SUNSCREEN, Region.VAMPIRE)).state() == NodeState.AVAILABLE, "OFF: the node is not available");
            helper.assertTrue(plain.get(NodeIds.foreign(SPEED, Region.VAMPIRE)).state() == NodeState.LOCKED, "OFF: the child is not locked behind its parent");
            helper.succeed();
        } finally {
            off();
        }
    }

    /** Vampirism's own packet, with a context that runs the queued work at once (as the server thread would). */
    private static void clickWithTheRealPacket(ServerPlayer p, String id) throws ReflectiveOperationException {
        Object packet = Class.forName("de.teamlapen.vampirism.network.ServerboundUnlockSkillPacket").getConstructor(ResourceLocation.class).newInstance(ResourceLocation.parse(id));
        Class<?> handlerClass = Class.forName("de.teamlapen.vampirism.server.ServerPayloadHandler");
        Object handler = handlerClass.getMethod("getInstance").invoke(null);
        IPayloadContext context = (IPayloadContext) Proxy.newProxyInstance(IPayloadContext.class.getClassLoader(), new Class<?>[] {IPayloadContext.class}, (proxy, m, args) -> {
            switch (m.getName()) {
                case "player":
                    return p;
                case "enqueueWork":
                    if (args[0] instanceof Runnable r) {
                        r.run();
                    } else if (args[0] instanceof java.util.function.Supplier<?> s) {
                        s.get();
                    }
                    return CompletableFuture.completedFuture(null);
                default:
                    return null;
            }
        });
        Method handle = null;
        for (Method m : handlerClass.getMethods()) {
            if (m.getName().equals("handleUnlockSkillPacket")) {
                handle = m;
            }
        }
        handle.invoke(handler, packet, context);
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void vampirismsOwnPacketCannotBuyALockedSkillButBuysTheChild(GameTestHelper helper) throws ReflectiveOperationException {
        try {
            ServerPlayer p = vampire(helper);
            own(helper, p, NV, REGEN, FLEDGLING);
            on(true);
            clickWithTheRealPacket(p, SUNSCREEN);
            helper.assertTrue(!has(p, SUNSCREEN), "Vampirism's own packet bought a locked skill");
            clickWithTheRealPacket(p, SPEED);
            helper.assertTrue(has(p, SPEED), "Vampirism's own packet could not buy the child of a locked skill");
            on(false);
            clickWithTheRealPacket(p, SUNSCREEN);
            helper.assertTrue(has(p, SUNSCREEN), "OFF: Vampirism's own packet no longer buys the skill");
            helper.succeed();
        } finally {
            off();
        }
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void anOwnedLockedSkillIsSuspendedWithItsPointsBackThenRestoredFree(GameTestHelper helper) {
        try {
            ServerPlayer p = vampire(helper);
            own(helper, p, NV, REGEN, FLEDGLING, SUNSCREEN, SPEED);
            int before = left(p);
            on(true);
            ShowAccurateSync.sync(p);
            helper.assertTrue(!has(p, SUNSCREEN), "the locked skill is still on");
            helper.assertTrue(has(p, SPEED) && has(p, FLEDGLING), "a skill that is not locked was taken");
            helper.assertTrue(left(p) == before + skill(SUNSCREEN).getSkillPointCost(), "the points did not come back: " + before + " -> " + left(p));
            helper.assertTrue(p.getData(ModAttachments.SHOW_SUSPENDED).equals(List.of("vampirism:vampire|" + SUNSCREEN)), "the list: " + p.getData(ModAttachments.SHOW_SUSPENDED));
            ShowAccurateSync.sync(p);
            helper.assertTrue(p.getData(ModAttachments.SHOW_SUSPENDED).size() == 1, "a second pass listed it again");
            on(false);
            ShowAccurateSync.sync(p);
            helper.assertTrue(has(p, SUNSCREEN), "the skill was not given back");
            helper.assertTrue(left(p) == before, "the restore was not free or not exact: " + before + " -> " + left(p));
            helper.assertTrue(p.getData(ModAttachments.SHOW_SUSPENDED).isEmpty(), "the list was not cleared");
            helper.succeed();
        } finally {
            off();
        }
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theSuspendedListSurvivesASaveALoadAndADeath(GameTestHelper helper) {
        try {
            ServerPlayer p = vampire(helper);
            own(helper, p, NV, REGEN, FLEDGLING, SUNSCREEN);
            on(true);
            ShowAccurateSync.sync(p);
            List<String> held = p.getData(ModAttachments.SHOW_SUSPENDED);
            helper.assertTrue(held.size() == 1, "setup: " + held);
            CompoundTag nbt = new CompoundTag();
            p.saveWithoutId(nbt);
            ServerPlayer loaded = TestPlayers.create(helper);
            loaded.load(nbt);
            helper.assertTrue(loaded.getData(ModAttachments.SHOW_SUSPENDED).equals(held), "a save and a load lost the list: " + loaded.getData(ModAttachments.SHOW_SUSPENDED));
            ServerPlayer reborn = TestPlayers.create(helper);
            reborn.restoreFrom(p, false);
            helper.assertTrue(reborn.getData(ModAttachments.SHOW_SUSPENDED).equals(held), "a death lost the list");
            // the loaded player is still a vampire with its other skills: switching off gives the skill back
            on(false);
            ShowAccurateSync.sync(loaded);
            helper.assertTrue(has(loaded, SUNSCREEN), "after a load the skill was not given back");
            helper.assertTrue(loaded.getData(ModAttachments.SHOW_SUSPENDED).isEmpty(), "after a load the list was not cleared");
            helper.succeed();
        } finally {
            off();
        }
    }

    /** The locked actions Vampirism lets this player toggle on now (setup for the tests of Vampirism's own key). */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static String toggleableLockedAction(GameTestHelper helper, boolean lasting) {
        for (String id : ShowLocks.current().actions()) {
            if (!id.startsWith("vampirism:")) {
                continue;
            }
            IAction action = VampirismRegistries.ACTION.get().get(ResourceLocation.parse(id));
            if (action == null || lasting != action instanceof ILastingAction) {
                continue;
            }
            ServerPlayer p = vampire(helper);
            IFactionPlayer<?> fp = VampirismAPI.factionPlayerHandler(p).getCurrentFactionPlayer().orElseThrow();
            IActionHandler actions = (IActionHandler) fp.getActionHandler();
            if (!action.matchesFaction(fp.getFaction())) {
                continue;
            }
            actions.unlockActions(List.of(action));
            if (actions.toggleAction(action, NO_TARGET) == IAction.PERM.ALLOWED) {
                return id;
            }
        }
        return null;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static IAction.PERM toggle(ServerPlayer p, String id) {
        IAction action = VampirismRegistries.ACTION.get().get(ResourceLocation.parse(id));
        IActionHandler actions = (IActionHandler) VampirismAPI.factionPlayerHandler(p).getCurrentFactionPlayer().orElseThrow().getActionHandler();
        actions.unlockActions(List.of(action));
        return actions.toggleAction(action, NO_TARGET);
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void vampirismsOwnActionKeyCannotStartALockedAction(GameTestHelper helper) {
        try {
            on(false);
            String id = toggleableLockedAction(helper, true);
            if (id == null) {
                id = toggleableLockedAction(helper, false);
            }
            helper.assertTrue(id != null, "setup: no locked action can be toggled on by a level 14 vampire even with the setting off");
            on(true);
            ServerPlayer p = vampire(helper);
            IAction.PERM perm = toggle(p, id);
            helper.assertTrue(perm != IAction.PERM.ALLOWED, id + " started through Vampirism's own toggle with the setting on");
            helper.succeed();
        } finally {
            off();
        }
    }

    @GameTest(template = "empty", templateNamespace = NS)
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void aRunningLockedActionEndsWhenTheSettingTurnsOn(GameTestHelper helper) {
        try {
            on(false);
            String id = toggleableLockedAction(helper, true);
            helper.assertTrue(id != null, "setup: no lasting locked action can be toggled on by a level 14 vampire");
            ServerPlayer p = vampire(helper);
            helper.assertTrue(toggle(p, id) == IAction.PERM.ALLOWED, "setup: the action did not start");
            IActionHandler actions = (IActionHandler) VampirismAPI.factionPlayerHandler(p).getCurrentFactionPlayer().orElseThrow().getActionHandler();
            helper.assertTrue(actions.isActionActive(ResourceLocation.parse(id)), "setup: the action is not running");
            on(true);
            ShowAccurateSync.sync(p);
            helper.assertTrue(!actions.isActionActive(ResourceLocation.parse(id)), id + " kept running after the setting turned on");
            helper.succeed();
        } finally {
            off();
        }
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void everyIdOnTheListNamesARealSkillOrActionOfALoadedMod(GameTestHelper helper) {
        for (String id : ShowLocks.current().skills()) {
            ResourceLocation rl = ResourceLocation.parse(id);
            if (ModList.get().isLoaded(rl.getNamespace())) {
                helper.assertTrue(VampirismRegistries.SKILL.get().containsKey(rl), id + " is locked but is no skill");
            }
        }
        for (String id : ShowLocks.current().actions()) {
            ResourceLocation rl = ResourceLocation.parse(id);
            if (ModList.get().isLoaded(rl.getNamespace())) {
                helper.assertTrue(VampirismRegistries.ACTION.get().containsKey(rl), id + " is locked but is no action");
            }
        }
        helper.succeed();
    }
}
