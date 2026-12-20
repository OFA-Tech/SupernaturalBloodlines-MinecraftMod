package net.ofatech.supernaturalbloodlines.parts.supernatural.vampireside;

import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.VampirismRegistries;
import de.teamlapen.vampirism.api.entity.player.IFactionPlayer;
import de.teamlapen.vampirism.api.entity.player.task.ITaskInstance;
import de.teamlapen.vampirism.api.entity.player.task.ITaskManager;
import de.teamlapen.vampirism.api.entity.player.task.Task;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.ofatech.supernaturalbloodlines.shared.hub.RealTask;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * R609: the real tasks of Vampirism and Werewolves, for the hub's Quests page. The API tells whether a task was completed ({@code wasTaskCompleted}) and the
 * requirements of a task, but not which tasks are taken or offered at a master: those are read from the task manager's own saved lists
 * ({@code TaskManager.taskWrapperMap}) and its {@code getCompletedRequirements}, by reflection, and any failure gives an empty list (nothing shown, nothing
 * broken). A hybrid type's Vampire tab reads its {@code VampirePlayer}'s manager and its Werewolf tab the current faction's; every other player reads their own
 * faction's manager under the tab of the faction's mod (a hunter's under the Hunter tab). Needs Vampirism: loaded only after {@code isLoaded("vampirism")}.
 */
public final class TaskLists {
    private static final Logger LOG = LoggerFactory.getLogger(TaskLists.class);

    private TaskLists() {
    }

    /** The player's tasks, accepted ones first, then those offered at a master, then the done ones. Empty when nothing can be read. */
    public static List<RealTask> of(ServerPlayer p) {
        List<RealTask> out = new ArrayList<>();
        try {
            IFactionPlayer<?> current = VampirismAPI.factionPlayerHandler(p).getCurrentFactionPlayer().orElse(null);
            if (VampireSide.eligible(p)) {
                add(out, "vampirism", VampirismAPI.vampirePlayer(p), p);
                if (current != null) {
                    add(out, "werewolves", current, p);
                }
            } else if (current != null) {
                add(out, sideOf(current.getFaction().getID().toString()), current, p);
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            LOG.warn("Could not read the tasks of {}: {}", p.getGameProfile().getName(), e.toString());
            return List.of();
        }
        return out.size() > RealTask.MAX ? List.copyOf(out.subList(0, RealTask.MAX)) : List.copyOf(out);
    }

    /** The Quests tab of a faction's tasks: Werewolves' under WW, Vampirism's hunters under HNT, its vampires under VMP. */
    static String sideOf(String faction) {
        return faction.startsWith("werewolves:") ? "werewolves" : "vampirism:hunter".equals(faction) ? "hunter" : "vampirism";
    }

    @SuppressWarnings("unchecked")
    private static void add(List<RealTask> out, String side, IFactionPlayer<?> fp, ServerPlayer p) throws ReflectiveOperationException {
        ITaskManager tasks = fp.getTaskManager();
        Registry<Task> registry = p.level().registryAccess().registryOrThrow(VampirismRegistries.Keys.TASK);
        Field wrappers = tasks.getClass().getDeclaredField("taskWrapperMap");
        wrappers.setAccessible(true);
        List<ITaskInstance> taken = new ArrayList<>();
        List<ITaskInstance> offered = new ArrayList<>();
        for (Object wrapper : ((Map<UUID, Object>) wrappers.get(tasks)).values()) {
            for (ITaskInstance i : (Collection<ITaskInstance>) wrapper.getClass().getMethod("getTaskInstances").invoke(wrapper)) {
                if (!i.isCompleted()) {
                    (i.isAccepted() ? taken : offered).add(i);
                }
            }
        }
        Map<UUID, Map<ResourceLocation, Integer>> met = taken.isEmpty() ? Map.of()
                : (Map<UUID, Map<ResourceLocation, Integer>>) tasks.getClass().getMethod("getCompletedRequirements", Collection.class).invoke(tasks, taken);
        Set<ResourceLocation> listed = new HashSet<>();
        for (ITaskInstance i : taken) {
            registry.getHolder(i.getTask()).filter(h -> !VampireTasks.hidden(fp, h.value())).ifPresent(h -> {
                int target = 0;
                int got = 0;
                for (var r : h.value().getRequirement().getAll()) {
                    int amount = Math.max(1, r.getAmount(fp));
                    target += amount;
                    got += Math.min(amount, met.getOrDefault(i.getId(), Map.of()).getOrDefault(r.id(), 0));
                }
                out.add(new RealTask(side, i.getTask().location().toString(), h.value().getTitle(), RealTask.ACCEPTED, got, Math.max(1, target)));
                listed.add(i.getTask().location());
            });
        }
        for (ITaskInstance i : offered) {
            registry.getHolder(i.getTask()).filter(h -> !VampireTasks.hidden(fp, h.value()) && listed.add(i.getTask().location()))
                    .ifPresent(h -> out.add(new RealTask(side, i.getTask().location().toString(), h.value().getTitle(), RealTask.AVAILABLE, 0, 1)));
        }
        fp.getFaction().getTag(VampirismRegistries.Keys.TASK).ifPresent(tag -> registry.holders().filter(h -> h.is(tag)).filter(h -> tasks.wasTaskCompleted(h.key()))
                .filter(h -> !VampireTasks.hidden(fp, h.value())) // a task that repeats is done and offered again at once: both are listed
                .forEach((Holder.Reference<Task> h) -> out.add(new RealTask(side, h.key().location().toString(), h.value().getTitle(), RealTask.DONE, 1, 1))));
    }
}
