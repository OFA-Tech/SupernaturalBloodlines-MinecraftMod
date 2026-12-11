package net.ofatech.supernaturalbloodlines.parts.supernatural.gametest;

import com.mojang.authlib.GameProfile;
import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.entity.player.task.ITaskInstance;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.supernatural.vampireside.VampireSide;

/**
 * R600-R605: a hybrid type takes Vampirism's vampire tasks at a vampire task master through its VampirePlayer task manager, and each different vampire task it
 * completes pays one extra vampire skill point. Needs Vampirism and Werewolves. Task actions go through Vampirism's own packet handler (the mixin route), with the
 * packet built by reflection and a context that runs the work at once; the task master is opened the way the game does it (an interact event).
 */
@PrefixGameTestTemplate(false)
public final class VampireTaskGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final ResourceLocation MASTER = ResourceLocation.parse("vampirism:task_master_vampire");
    private static final ResourceLocation BOARD_MENU = ResourceLocation.parse("vampirism:task_master");
    private static final ResourceLocation KILL = ResourceLocation.parse("vampirism:v_kill1");
    private static final List<String> NEEDS_VAMPIRE_ONLY = List.of("vampirism:v_infect1", "vampirism:v_infect2", "vampirism:v_infect3", "vampirism:v_capture1",
            "vampirism:v_capture2");

    private VampireTaskGameTests() {}

    /** A FakePlayer answers openMenu with nothing; this one opens the menu like a ServerPlayer (the menu is made and held, nothing is sent). */
    private static ServerPlayer boardPlayer(GameTestHelper helper) {
        UUID id = UUID.randomUUID();
        return TestPlayers.noSpawnProtection(helper, new FakePlayer(helper.getLevel(), new GameProfile(id, "test-" + id.toString().substring(0, 8))) {
            @Override
            public OptionalInt openMenu(MenuProvider provider) {
                AbstractContainerMenu menu = provider.createMenu(1, getInventory(), this);
                if (menu == null) {
                    return OptionalInt.empty();
                }
                containerMenu = menu;
                return OptionalInt.of(1);
            }
        });
    }

    private static ServerPlayer wolf(GameTestHelper helper, Species species) {
        return wolfAt(helper, species, 14);
    }

    private static ServerPlayer wolfAt(GameTestHelper helper, Species species, int level) {
        ServerPlayer p = boardPlayer(helper);
        BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().species(species).turnedAt(1).build());
        helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(de.teamlapen.werewolves.api.WReference.WEREWOLF_FACTION, level), "could not join the werewolves");
        VampireSide.sync(p);
        return p;
    }

    private static ServerPlayer vampire(GameTestHelper helper) {
        ServerPlayer p = boardPlayer(helper);
        BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().species(Species.NONE).turnedAt(1).build());
        helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(VReference.VAMPIRE_FACTION, 14), "could not join the vampires");
        return p;
    }

    private static Entity master(GameTestHelper helper) {
        @SuppressWarnings({"unchecked", "rawtypes"})
        Entity e = helper.spawn((EntityType) BuiltInRegistries.ENTITY_TYPE.get(MASTER), 2, 1, 2);
        return e;
    }

    private static Object manager(ServerPlayer p) {
        return VampirismAPI.vampirePlayer(p).getTaskManager();
    }

    /** The task master's wrapper holds every task the manager offers (not a random few), so a test can pick one. */
    private static void offerEverything(ServerPlayer p, UUID board) throws ReflectiveOperationException {
        Object tm = manager(p);
        Class<?> wrapperClass = Class.forName("de.teamlapen.vampirism.entity.player.TaskManager$TaskWrapper");
        Object wrapper = wrapperClass.getConstructor(UUID.class).newInstance(board);
        Field amount = wrapperClass.getDeclaredField("taskAmount");
        amount.setAccessible(true);
        amount.setInt(wrapper, 100);
        Field map = tm.getClass().getDeclaredField("taskWrapperMap");
        map.setAccessible(true);
        @SuppressWarnings("unchecked")
        Map<UUID, Object> wrappers = (Map<UUID, Object>) map.get(tm);
        wrappers.put(board, wrapper);
    }

    @SuppressWarnings("unchecked")
    private static List<ITaskInstance> offered(ServerPlayer p, UUID board) throws ReflectiveOperationException {
        Object tm = manager(p);
        Field map = tm.getClass().getDeclaredField("taskWrapperMap");
        map.setAccessible(true);
        Object wrapper = ((Map<UUID, Object>) map.get(tm)).get(board);
        if (wrapper == null) {
            return List.of();
        }
        Field tasks = wrapper.getClass().getDeclaredField("tasks");
        tasks.setAccessible(true);
        return new ArrayList<>(((Map<UUID, ITaskInstance>) tasks.get(wrapper)).values());
    }

    private static ITaskInstance instance(ServerPlayer p, UUID board, ResourceLocation task) throws ReflectiveOperationException {
        return offered(p, board).stream().filter(i -> i.getTask().location().equals(task)).findFirst().orElse(null);
    }

    private static InteractionResult interact(ServerPlayer p, Entity master) {
        PlayerInteractEvent.EntityInteract event = new PlayerInteractEvent.EntityInteract(p, InteractionHand.MAIN_HAND, master);
        NeoForge.EVENT_BUS.post(event);
        return event.isCanceled() ? event.getCancellationResult() : null;
    }

    private static boolean boardOpen(ServerPlayer p) {
        MenuType<?> type = BuiltInRegistries.MENU.get(BOARD_MENU);
        return p.containerMenu != p.inventoryMenu && p.containerMenu.getType() == type;
    }

    /** Vampirism's own packet handler with a context that runs the queued work now, as the server thread would. */
    private static void send(ServerPlayer p, UUID task, UUID board, String action) throws ReflectiveOperationException {
        Class<?> actionClass = Class.forName("de.teamlapen.vampirism.inventory.TaskMenu$TaskAction");
        @SuppressWarnings({"unchecked", "rawtypes"})
        Object act = Enum.valueOf((Class) actionClass, action);
        Object packet = Class.forName("de.teamlapen.vampirism.network.ServerboundTaskActionPacket").getConstructor(UUID.class, UUID.class, actionClass)
                .newInstance(task, board, act);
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
            if (m.getName().equals("handleTaskActionPacket")) {
                handle = m;
            }
        }
        handle.invoke(handler, packet, context);
    }

    /** Ten more hunter kills in the player's statistics: what "kill hunters" counts (a FakePlayer's awardStat does nothing, so the counter is written). */
    private static void killHunters(ServerPlayer p) {
        TagKey<EntityType<?>> tag = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.parse("vampirism:hunter"));
        BuiltInRegistries.ENTITY_TYPE.getTag(tag).ifPresent(set -> set.forEach(h -> more(p, h.value())));
        BuiltInRegistries.ENTITY_TYPE.getOptional(ResourceLocation.parse("vampirism:hunter")).ifPresent(t -> more(p, t));
    }

    private static void more(ServerPlayer p, EntityType<?> type) {
        var stat = Stats.ENTITY_KILLED.get(type);
        p.getStats().setValue(p, stat, p.getStats().getValue(stat) + 10);
    }

    /** Opens the board, accepts "kill hunters", kills them and hands it in, through the real packets. Returns the vampire skill points left after. */
    private static void doKillTask(GameTestHelper helper, ServerPlayer p, Entity master) throws ReflectiveOperationException {
        UUID board = master.getUUID();
        offerEverything(p, board);
        helper.assertTrue(interact(p, master) == InteractionResult.SUCCESS, "the master did not open for the hybrid");
        ITaskInstance task = instance(p, board, KILL);
        helper.assertTrue(task != null, "v_kill1 is not on the hybrid's vampire list: " + offered(p, board).stream().map(i -> i.getTask().location().toString()).toList());
        send(p, task.getId(), board, "ACCEPT");
        helper.assertTrue(task.isAccepted(), "the accept went nowhere");
        killHunters(p);
        send(p, task.getId(), board, "COMPLETE");
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theTaskHooksLandedOnVampirism(GameTestHelper helper) throws ReflectiveOperationException {
        // Mixin applies on the first load of a target class, which can be later than this test: load both first
        Class.forName("de.teamlapen.vampirism.server.ServerPayloadHandler");
        Class.forName("de.teamlapen.vampirism.entity.player.TaskManager");
        Class<?> plugin = Class.forName("net.ofatech.supernaturalbloodlines.mixin.SupernaturalMixinPlugin");
        helper.assertTrue((Boolean) plugin.getMethod("taskActionHooked").invoke(null), "VampireTaskActionMixin did not land on ServerPayloadHandler.handleTaskActionPacket");
        helper.assertTrue((Boolean) plugin.getMethod("taskFilterHooked").invoke(null), "VampireTaskFilterMixin did not land on TaskManager.isTaskUnlocked");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHybridOpensAVampireTaskMasterAndGetsAVampireList(GameTestHelper helper) throws ReflectiveOperationException {
        for (Species s : new Species[] {Species.HYBRID, Species.ORIGINAL_HYBRID, Species.TRIBRID}) {
            ServerPlayer p = wolf(helper, s);
            Entity master = master(helper);
            offerEverything(p, master.getUUID());
            helper.assertTrue(interact(p, master) == InteractionResult.SUCCESS, s + ": the master did not open");
            helper.assertTrue(boardOpen(p), s + ": no task board is open");
            helper.assertTrue(instance(p, master.getUUID(), KILL) != null, s + ": the vampire list has no v_kill1");
            helper.assertTrue(VampirismAPI.factionPlayerHandler(p).getCurrentFaction() == de.teamlapen.werewolves.api.WReference.WEREWOLF_FACTION, s + ": the faction was touched");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHybridIsNotOfferedTasksThatNeedVampireOnlyState(GameTestHelper helper) throws ReflectiveOperationException {
        ServerPlayer p = wolf(helper, Species.HYBRID);
        Entity master = master(helper);
        offerEverything(p, master.getUUID());
        helper.assertTrue(interact(p, master) == InteractionResult.SUCCESS, "the master did not open");
        List<String> ids = offered(p, master.getUUID()).stream().map(i -> i.getTask().location().toString()).toList();
        for (String hidden : NEEDS_VAMPIRE_ONLY) {
            helper.assertTrue(!ids.contains(hidden), hidden + " is offered to a hybrid: " + ids);
        }
        helper.assertTrue(ids.contains(KILL.toString()), "the kept tasks are gone too: " + ids);
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void completingAVampireTaskGivesItsItemsAndOneExtraVampirePoint(GameTestHelper helper) throws ReflectiveOperationException {
        ServerPlayer p = wolf(helper, Species.HYBRID);
        Entity master = master(helper);
        int before = VampirismAPI.vampirePlayer(p).getSkillHandler().getLeftSkillPoints();
        int wolfBefore = VampirismAPI.factionPlayerHandler(p).getCurrentFactionPlayer().orElseThrow().getSkillHandler().getLeftSkillPoints();
        doKillTask(helper, p, master);
        Item heart = BuiltInRegistries.ITEM.get(ResourceLocation.parse("vampirism:human_heart"));
        helper.assertTrue(p.getInventory().countItem(heart) == 5, "the item reward was not given: " + p.getInventory().countItem(heart));
        helper.assertTrue(manager(p) instanceof de.teamlapen.vampirism.api.entity.player.task.ITaskManager tm && tm.wasTaskCompleted(
                net.minecraft.resources.ResourceKey.create(de.teamlapen.vampirism.api.VampirismRegistries.Keys.TASK, KILL)), "the task is not completed on the VampirePlayer manager");
        int after = VampirismAPI.vampirePlayer(p).getSkillHandler().getLeftSkillPoints();
        helper.assertTrue(after == before + 1, "the vampire pool went from " + before + " to " + after + ", not +1");
        helper.assertTrue(VampirismAPI.factionPlayerHandler(p).getCurrentFactionPlayer().orElseThrow().getSkillHandler().getLeftSkillPoints() == wolfBefore,
                "the Werewolves pool changed");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void doingTheSameVampireTaskAgainGivesItemsButNoMorePoints(GameTestHelper helper) throws ReflectiveOperationException {
        ServerPlayer p = wolf(helper, Species.HYBRID);
        Entity master = master(helper);
        doKillTask(helper, p, master);
        int once = VampirismAPI.vampirePlayer(p).getSkillHandler().getLeftSkillPoints();
        doKillTask(helper, p, master);
        Item heart = BuiltInRegistries.ITEM.get(ResourceLocation.parse("vampirism:human_heart"));
        helper.assertTrue(p.getInventory().countItem(heart) == 10, "the second reward was not given: " + p.getInventory().countItem(heart));
        helper.assertTrue(VampirismAPI.vampirePlayer(p).getSkillHandler().getLeftSkillPoints() == once, "a repeat paid points again");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theTaskPointsAndTheCompletedTaskSurviveASaveAndALoad(GameTestHelper helper) throws ReflectiveOperationException {
        ServerPlayer p = wolf(helper, Species.HYBRID);
        int before = VampirismAPI.vampirePlayer(p).getSkillHandler().getLeftSkillPoints();
        doKillTask(helper, p, master(helper));
        int pool = VampirismAPI.vampirePlayer(p).getSkillHandler().getLeftSkillPoints();
        helper.assertTrue(pool == before + 1, "setup: the task paid " + (pool - before));
        CompoundTag nbt = new CompoundTag();
        p.saveWithoutId(nbt);
        ServerPlayer loaded = TestPlayers.create(helper);
        loaded.load(nbt);
        helper.assertTrue(((de.teamlapen.vampirism.api.entity.player.task.ITaskManager) manager(loaded)).wasTaskCompleted(
                net.minecraft.resources.ResourceKey.create(de.teamlapen.vampirism.api.VampirismRegistries.Keys.TASK, KILL)), "the completed task is gone after a load");
        helper.assertTrue(loaded.getData(net.ofatech.supernaturalbloodlines.core.attachment.ModAttachments.VAMPIRE_TASK_POINTS) == 1, "the saved task points are gone after a load");
        helper.assertTrue(VampirismAPI.vampirePlayer(loaded).getSkillHandler().getLeftSkillPoints() == pool,
                "the pool was " + pool + " and is " + VampirismAPI.vampirePlayer(loaded).getSkillHandler().getLeftSkillPoints() + " after a load");
        VampireSide.sync(loaded);
        helper.assertTrue(VampirismAPI.vampirePlayer(loaded).getSkillHandler().getLeftSkillPoints() == pool, "the upkeep after a load changed the pool");
        helper.succeed();
    }

    private static boolean unlocked(Object manager, ResourceLocation task) throws ReflectiveOperationException {
        return (Boolean) manager.getClass().getMethod("isTaskUnlocked", net.minecraft.resources.ResourceKey.class)
                .invoke(manager, net.minecraft.resources.ResourceKey.create(de.teamlapen.vampirism.api.VampirismRegistries.Keys.TASK, task));
    }

    /** The manager's saved set of completed tasks, written as a finished task would (the packets are tested above). */
    @SuppressWarnings("unchecked")
    private static void completed(ServerPlayer p, String... tasks) throws ReflectiveOperationException {
        Object tm = manager(p);
        Field set = tm.getClass().getDeclaredField("completedTasks");
        set.setAccessible(true);
        for (String t : tasks) {
            ((java.util.Set<Object>) set.get(tm)).add(net.minecraft.resources.ResourceKey.create(de.teamlapen.vampirism.api.VampirismRegistries.Keys.TASK, ResourceLocation.parse(t)));
        }
        net.ofatech.supernaturalbloodlines.parts.supernatural.vampireside.VampireTasks.recount(p);
    }

    /** R606: the side level is half the different vampire tasks done, plus the altar's rituals. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void theSideLevelRisesWithCompletedVampireTasks(GameTestHelper helper) throws ReflectiveOperationException {
        ServerPlayer p = wolf(helper, Species.HYBRID);
        helper.assertTrue(VampireSide.level(p) == 0, "a fresh hybrid has side level " + VampireSide.level(p));
        doKillTask(helper, p, master(helper));
        helper.assertTrue(p.getData(net.ofatech.supernaturalbloodlines.core.attachment.ModAttachments.VAMPIRE_TASK_POINTS) == 1 && VampireSide.level(p) == 0,
                "one task gave side level " + VampireSide.level(p));
        completed(p, "vampirism:v_kill2");
        helper.assertTrue(VampireSide.level(p) == 1, "two different tasks gave side level " + VampireSide.level(p));
        completed(p, "vampirism:fire_resistance1", "vampirism:fire_resistance2");
        helper.assertTrue(VampireSide.level(p) == 2, "four different tasks gave side level " + VampireSide.level(p));
        helper.assertTrue(VampirismAPI.factionPlayerHandler(p).getCurrentFaction() == de.teamlapen.werewolves.api.WReference.WEREWOLF_FACTION, "the faction was touched");
        helper.assertTrue(VampirismAPI.vampirePlayer(p).getLevel() == 0, "the vampire level was given to Vampirism");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aPlainWerewolfHasNoSideLevel(GameTestHelper helper) {
        ServerPlayer p = wolf(helper, Species.NONE);
        p.setData(net.ofatech.supernaturalbloodlines.core.attachment.ModAttachments.VAMPIRE_ALTAR_RITUALS, 5);
        helper.assertTrue(VampireSide.level(p) == 0, "a plain werewolf has side level " + VampireSide.level(p));
        VampireSide.sync(p);
        helper.assertTrue(p.getData(net.ofatech.supernaturalbloodlines.core.attachment.ModAttachments.VAMPIRE_ALTAR_RITUALS) == 0, "the altar rituals of a non-hybrid were kept");
        helper.succeed();
    }

    /** R607: a hybrid's click on Vampirism's Altar of Inspiration is one ritual for the side level: it takes the blood that level asks and never joins the vampires. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void theAltarOfInspirationRaisesTheSideLevelAndTakesItsBlood(GameTestHelper helper) throws ReflectiveOperationException {
        ServerPlayer p = wolf(helper, Species.HYBRID);
        net.minecraft.core.BlockPos pos = helper.absolutePos(new net.minecraft.core.BlockPos(1, 1, 1));
        helper.getLevel().setBlockAndUpdate(pos, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("vampirism:altar_inspiration")).defaultBlockState());
        net.minecraft.world.level.block.entity.BlockEntity altar = helper.getLevel().getBlockEntity(pos);
        helper.assertTrue(altar != null, "the altar has no block entity");
        net.neoforged.neoforge.fluids.capability.templates.FluidTank tank = (net.neoforged.neoforge.fluids.capability.templates.FluidTank) altar.getClass().getMethod("getTank").invoke(altar);
        tank.setFluid(new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER, 10000));
        net.minecraft.world.phys.BlockHitResult hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos), net.minecraft.core.Direction.UP, pos, false);
        PlayerInteractEvent.RightClickBlock click = new PlayerInteractEvent.RightClickBlock(p, InteractionHand.MAIN_HAND, pos, hit);
        NeoForge.EVENT_BUS.post(click);
        helper.assertTrue(click.isCanceled(), "Vampirism's own ritual (which would join the vampires) was not stopped");
        helper.assertTrue(VampireSide.level(p) == 1 && tank.getFluidAmount() == 6000, "level " + VampireSide.level(p) + ", blood left " + tank.getFluidAmount() + " (first ritual asks 4000)");
        NeoForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickBlock(p, InteractionHand.MAIN_HAND, pos, hit));
        helper.assertTrue(VampireSide.level(p) == 2 && tank.getFluidAmount() == 2000, "second ritual: level " + VampireSide.level(p) + ", blood left " + tank.getFluidAmount());
        NeoForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickBlock(p, InteractionHand.MAIN_HAND, pos, hit));
        helper.assertTrue(VampireSide.level(p) == 2 && tank.getFluidAmount() == 2000, "a ritual with too little blood changed something: level " + VampireSide.level(p));
        helper.assertTrue(VampirismAPI.factionPlayerHandler(p).getCurrentFaction() == de.teamlapen.werewolves.api.WReference.WEREWOLF_FACTION, "the altar changed the faction");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aVampireMinionTaskOpensAtItsSideLevel(GameTestHelper helper) throws ReflectiveOperationException {
        ServerPlayer p = wolf(helper, Species.HYBRID);
        ResourceLocation binding = ResourceLocation.parse("vampirism:vampire_minion_binding");
        ResourceLocation simple = ResourceLocation.parse("vampirism:vampire_minion_upgrade_simple");
        ResourceLocation special = ResourceLocation.parse("vampirism:vampire_minion_upgrade_special");
        ResourceLocation lord = ResourceLocation.parse("vampirism:vampire_lord1");
        var rituals = net.ofatech.supernaturalbloodlines.core.attachment.ModAttachments.VAMPIRE_ALTAR_RITUALS;
        Object tm = manager(p);
        helper.assertTrue(!unlocked(tm, binding), "the binding task is open at side level 0");
        p.setData(rituals, 7);
        helper.assertTrue(!unlocked(tm, binding), "the binding task is open at side level 7");
        p.setData(rituals, 8);
        helper.assertTrue(unlocked(tm, binding) && !unlocked(tm, simple), "side level 8 opens binding, not the simple upgrade");
        p.setData(rituals, 10);
        helper.assertTrue(unlocked(tm, simple) && !unlocked(tm, special), "side level 10 opens the simple upgrade, not the special one");
        p.setData(rituals, 14);
        helper.assertTrue(unlocked(tm, special), "side level 14 does not open the special upgrade");
        helper.assertTrue(!unlocked(tm, lord), "a lord task opened for a hybrid");
        helper.assertTrue(!unlocked(manager(vampire(helper)), binding), "a real vampire with no lord level gets the binding task");
        helper.succeed();
    }

    /** R612: one vampire task finished is the first rung's alternative to werewolf level 3, and the step is claimable. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aVampireTaskCompletesAHybridLadderStep(GameTestHelper helper) throws ReflectiveOperationException {
        ServerPlayer p = wolfAt(helper, Species.HYBRID, 1);
        helper.assertTrue(!net.ofatech.supernaturalbloodlines.core.supernatural.SupernaturalAccess.get(p).done().contains("L-HYB-1b-t"), "setup: the step is done at the start");
        doKillTask(helper, p, master(helper));
        helper.assertTrue(net.ofatech.supernaturalbloodlines.core.supernatural.SupernaturalAccess.get(p).done().contains("L-HYB-1b-t"),
                "one vampire task did not complete L-HYB-1b: " + net.ofatech.supernaturalbloodlines.core.supernatural.SupernaturalAccess.get(p).done());
        var claim = net.ofatech.supernaturalbloodlines.parts.supernatural.LadderService.claim(p, "L-HYB-1b");
        helper.assertTrue(claim.ok(), "the step was not claimable: " + claim.refusal());
        helper.succeed();
    }

    /** R609: the player's real task list reads the manager: a taken task with its progress, then a done one. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void theHubListShowsTakenAndDoneVampireTasks(GameTestHelper helper) throws ReflectiveOperationException {
        ServerPlayer p = wolf(helper, Species.HYBRID);
        Entity master = master(helper);
        UUID board = master.getUUID();
        offerEverything(p, board);
        helper.assertTrue(interact(p, master) == InteractionResult.SUCCESS, "the master did not open");
        var before = net.ofatech.supernaturalbloodlines.parts.supernatural.vampireside.TaskLists.of(p);
        helper.assertTrue(before.stream().anyMatch(t -> t.id().equals(KILL.toString()) && t.status() == net.ofatech.supernaturalbloodlines.shared.hub.RealTask.AVAILABLE
                && t.side().equals("vampirism")), "v_kill1 is not offered in the list: " + before);
        helper.assertTrue(before.stream().noneMatch(t -> NEEDS_VAMPIRE_ONLY.contains(t.id())), "a hidden task is listed");
        ITaskInstance task = instance(p, board, KILL);
        send(p, task.getId(), board, "ACCEPT");
        var taken = net.ofatech.supernaturalbloodlines.parts.supernatural.vampireside.TaskLists.of(p);
        helper.assertTrue(taken.stream().anyMatch(t -> t.id().equals(KILL.toString()) && t.status() == net.ofatech.supernaturalbloodlines.shared.hub.RealTask.ACCEPTED
                && t.target() > 0 && t.progress() == 0), "the taken task is not listed with progress 0: " + taken);
        killHunters(p);
        send(p, task.getId(), board, "COMPLETE");
        var done = net.ofatech.supernaturalbloodlines.parts.supernatural.vampireside.TaskLists.of(p);
        helper.assertTrue(done.stream().anyMatch(t -> t.id().equals(KILL.toString()) && t.status() == net.ofatech.supernaturalbloodlines.shared.hub.RealTask.DONE),
                "the done task is not listed as done (it may be offered again too: it repeats): " + done);
        helper.assertTrue(done.stream().noneMatch(t -> t.side().equals("werewolves") && t.id().startsWith("vampirism:")), "a vampire task is under the Werewolf tab");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aPlainWerewolfSeesItsOwnFactionsTasksUnderTheWerewolfTab(GameTestHelper helper) {
        ServerPlayer p = wolf(helper, Species.NONE);
        helper.assertTrue(net.ofatech.supernaturalbloodlines.parts.supernatural.vampireside.TaskLists.of(p).stream().noneMatch(t -> t.side().equals("vampirism")),
                "a plain werewolf has a Vampire tab list");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aPlainWerewolfIsStillRefusedAtAVampireTaskMaster(GameTestHelper helper) {
        ServerPlayer p = wolf(helper, Species.NONE);
        Entity master = master(helper);
        helper.assertTrue(interact(p, master) == null, "the master's event was taken for a plain werewolf");
        helper.assertTrue(master.interact(p, InteractionHand.MAIN_HAND) == InteractionResult.PASS, "Vampirism's own master did not refuse a plain werewolf");
        helper.assertTrue(!boardOpen(p), "a plain werewolf has a vampire task board open");
        helper.assertTrue(VampirismAPI.vampirePlayer(p).getSkillHandler().getLeftSkillPoints() == 0, "a plain werewolf has vampire points");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aPlayerWhoStoppedBeingAHybridIsRefusedAgain(GameTestHelper helper) {
        ServerPlayer p = wolf(helper, Species.HYBRID);
        Entity master = master(helper);
        BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().species(Species.NONE).turnedAt(1).build());
        helper.assertTrue(interact(p, master) == null, "the master opened for a player who is no longer a hybrid type");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aRealVampireIsLeftToVampirism(GameTestHelper helper) throws ReflectiveOperationException {
        ServerPlayer p = vampire(helper);
        Entity master = master(helper);
        UUID board = master.getUUID();
        offerEverything(p, board);
        helper.assertTrue(interact(p, master) == null, "our listener took a real vampire's click over");
        helper.assertTrue(master.interact(p, InteractionHand.MAIN_HAND) == InteractionResult.SUCCESS, "Vampirism's own master no longer opens for a vampire");
        helper.assertTrue(boardOpen(p), "no board is open for the vampire");
        List<String> ids = offered(p, board).stream().map(i -> i.getTask().location().toString()).toList();
        for (String shown : List.of("vampirism:v_infect1", "vampirism:v_capture1", KILL.toString())) {
            helper.assertTrue(ids.contains(shown), "a real vampire lost " + shown + ": " + ids);
        }
        ITaskInstance task = instance(p, board, KILL);
        send(p, task.getId(), board, "ACCEPT");
        helper.assertTrue(task.isAccepted(), "a vampire's own packet no longer reaches its manager");
        int points = VampirismAPI.vampirePlayer(p).getSkillHandler().getLeftSkillPoints();
        killHunters(p);
        send(p, task.getId(), board, "COMPLETE");
        helper.assertTrue(((de.teamlapen.vampirism.api.entity.player.task.ITaskManager) manager(p)).wasTaskCompleted(
                net.minecraft.resources.ResourceKey.create(de.teamlapen.vampirism.api.VampirismRegistries.Keys.TASK, KILL)), "a vampire's own task was not completed");
        helper.assertTrue(VampirismAPI.vampirePlayer(p).getSkillHandler().getLeftSkillPoints() == points, "a real vampire's pool changed by doing a task");
        helper.succeed();
    }
}
