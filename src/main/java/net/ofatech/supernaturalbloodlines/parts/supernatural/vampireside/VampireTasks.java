package net.ofatech.supernaturalbloodlines.parts.supernatural.vampireside;

import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.VampirismRegistries;
import de.teamlapen.vampirism.api.entity.player.IFactionPlayer;
import de.teamlapen.vampirism.api.entity.player.task.ITaskManager;
import de.teamlapen.vampirism.api.entity.player.task.Task;
import de.teamlapen.vampirism.api.entity.player.vampire.IVampirePlayer;
import java.util.Map;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.ofatech.supernaturalbloodlines.core.attachment.ModAttachments;
import net.ofatech.supernaturalbloodlines.core.supernatural.VampireTaskRules;
import net.ofatech.supernaturalbloodlines.parts.supernatural.task.TaskTracker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * R600-R605: a hybrid type (R520) takes Vampirism's vampire tasks at a vampire task master. Vampirism lists, accepts and completes tasks through the manager of the
 * player's <em>current</em> faction player ({@code IFactionPlayer.getTaskManager()}), and a vampire master only talks to a current-faction vampire. Nothing is swapped:
 * a listener opens Vampirism's own task board for the hybrid and asks its {@code VampirePlayer} manager (the API) for the list; the one packet that would land on the
 * wrong manager is routed by {@code VampireTaskActionMixin}, and {@code VampireTaskFilterMixin} keeps the tasks that need vampire-only state off the list. Needs
 * Vampirism: loaded only after {@code isLoaded("vampirism")}.
 */
public final class VampireTasks {
    private static final Logger LOG = LoggerFactory.getLogger(VampireTasks.class);
    private static final ResourceLocation MASTER = ResourceLocation.parse("vampirism:task_master_vampire");
    private static final ResourceLocation BOARD_MENU = ResourceLocation.parse("vampirism:task_master");
    /** The vampire task master each hybrid has a board open at (R603): the packet route needs to know the board in front of the player is a vampire's. */
    private static final Map<UUID, UUID> OPEN = new ConcurrentHashMap<>();

    private VampireTasks() {
    }

    /** Registers the interact listener. Call once, only with Vampirism loaded. */
    public static void register() {
        NeoForge.EVENT_BUS.addListener(VampireTasks::onInteract);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> OPEN.remove(e.getEntity().getUUID()));
    }

    private static void onInteract(PlayerInteractEvent.EntityInteract e) {
        if (e.getHand() != InteractionHand.MAIN_HAND || !(e.getEntity() instanceof ServerPlayer p) || !MASTER.equals(BuiltInRegistries.ENTITY_TYPE.getKey(e.getTarget().getType()))
                || !VampireSide.eligible(p)) {
            return;
        }
        open(p, e.getTarget());
        e.setCancellationResult(InteractionResult.SUCCESS);
        e.setCanceled(true);
    }

    /** What Vampirism's {@code IDefaultTaskMasterEntity.processInteraction} does, with the VampirePlayer's manager in place of the current faction's. */
    private static void open(ServerPlayer p, Entity master) {
        ITaskManager tasks = VampirismAPI.vampirePlayer(p).getTaskManager();
        MenuType<?> type = boardMenu();
        if (!tasks.hasAvailableTasks(master.getUUID())) {
            p.displayClientMessage(Component.translatable("text.vampirism.taskmaster.no_tasks"), true);
        } else if (type != null) {
            OptionalInt opened = p.openMenu(new SimpleMenuProvider((id, inventory, player) -> type.create(id, inventory), master.getDisplayName().plainCopy()));
            if (opened.isPresent()) {
                OPEN.put(p.getUUID(), master.getUUID());
                tasks.openTaskMasterScreen(master.getUUID());
            }
        }
    }

    private static MenuType<?> boardMenu() {
        return BuiltInRegistries.MENU.getOptional(BOARD_MENU).orElse(null);
    }

    private static boolean boardOpen(ServerPlayer p) {
        MenuType<?> type = boardMenu();
        try {
            return type != null && p.containerMenu != p.inventoryMenu && p.containerMenu.getType() == type;
        } catch (UnsupportedOperationException e) {
            return false; // a menu without a type
        }
    }

    /** R603: whether this player's task packet belongs to its VampirePlayer's manager: a hybrid type with a vampire task board open. */
    public static boolean routes(ServerPlayer p) {
        if (!OPEN.containsKey(p.getUUID())) {
            return false;
        }
        boolean open = boardOpen(p);
        if (!open) {
            OPEN.remove(p.getUUID());
        }
        return VampireTaskRules.routes(VampireSide.eligible(p), open);
    }

    /** What Vampirism's {@code TaskManager.handleTaskActionMessage} does for each action, through the API, on the VampirePlayer's manager. */
    public static void handle(ServerPlayer p, UUID task, UUID board, String action) {
        ITaskManager tasks = VampirismAPI.vampirePlayer(p).getTaskManager();
        try {
            switch (action) {
                case "COMPLETE" -> {
                    tasks.completeTask(board, task);
                    recount(p);
                }
                case "ACCEPT" -> tasks.acceptTask(board, task);
                default -> tasks.abortTask(board, task, "REMOVE".equals(action));
            }
        } catch (RuntimeException e) {
            LOG.warn("A vampire task action {} of {} failed: {}", action, p.getGameProfile().getName(), e.toString());
        }
    }

    /** R601: the extra points are the number of different vampire-faction tasks the VampirePlayer's manager has completed; a changed number is saved and sent to the owner. */
    public static void recount(ServerPlayer p) {
        ITaskManager tasks = VampirismAPI.vampirePlayer(p).getTaskManager();
        Registry<Task> registry = p.level().registryAccess().registryOrThrow(VampirismRegistries.Keys.TASK);
        int done = VReference.VAMPIRE_FACTION.getTag(VampirismRegistries.Keys.TASK)
                .map((TagKey<Task> tag) -> (int) registry.holders().filter(h -> h.is(tag) && tasks.wasTaskCompleted(h.key())).count()).orElse(0);
        int points = VampireTaskRules.points(done);
        if (p.getData(ModAttachments.VAMPIRE_TASK_POINTS) != points) {
            p.setData(ModAttachments.VAMPIRE_TASK_POINTS, points);
            VampireSide.pushToOwner(p);
            TaskTracker.recheck(p); // R612: the side level and the task count are ladder steps
        }
    }

    /**
     * R608: whether a vampire minion task is open to this faction player: for a hybrid type's {@code VampirePlayer} the vampire side level decides (Vampirism's own
     * lord level is 0 for it); null for every other task and every other player, which stay Vampirism's own call.
     */
    public static Boolean minionOpen(IFactionPlayer<?> fp, ResourceLocation task) {
        if (!(fp instanceof IVampirePlayer) || !VampireSide.eligible(fp.getRepresentingPlayer())) {
            return null;
        }
        OptionalInt need = VampireTaskRules.minionLevel(task.toString());
        return need.isEmpty() ? null : VampireSide.level(fp.getRepresentingPlayer()) >= need.getAsInt();
    }

    /** R602: whether a task is kept from this faction player's list: a hybrid type's VampirePlayer, and a task that needs vampire-only state. */
    public static boolean hidden(IFactionPlayer<?> fp, Task task) {
        return fp instanceof IVampirePlayer && VampireSide.eligible(fp.getRepresentingPlayer())
                && VampireTaskRules.hidden(task.getRequirement().getAll().stream().map(r -> r.id().toString()).toList());
    }
}
