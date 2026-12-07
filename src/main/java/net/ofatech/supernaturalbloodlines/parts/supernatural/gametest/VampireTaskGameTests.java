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
        ServerPlayer p = boardPlayer(helper);
        BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().species(species).turnedAt(1).build());
        helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(de.teamlapen.werewolves.api.WReference.WEREWOLF_FACTION, 14), "could not join the werewolves");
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
