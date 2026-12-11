package net.ofatech.supernaturalbloodlines.parts.supernatural.client;

import java.util.List;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.ofatech.supernaturalbloodlines.parts.supernatural.net.TaskListPayload;
import net.ofatech.supernaturalbloodlines.shared.hub.RealTask;

/** Client only (R609): the real Vampirism and Werewolves tasks the server last sent. The Quests page reads it; nothing here draws. */
public final class TaskListClient {
    private static volatile List<RealTask> tasks = List.of();

    private TaskListClient() {}

    public static void receive(TaskListPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> tasks = payload.tasks());
    }

    public static List<RealTask> tasks() {
        return tasks;
    }

    public static void clear() {
        tasks = List.of();
    }
}
