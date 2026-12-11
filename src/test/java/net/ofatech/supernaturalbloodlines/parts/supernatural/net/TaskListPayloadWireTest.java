package net.ofatech.supernaturalbloodlines.parts.supernatural.net;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.ofatech.supernaturalbloodlines.shared.hub.RealTask;
import org.junit.jupiter.api.Test;

/** R609: the real task list survives the wire, titles included. */
class TaskListPayloadWireTest {
    private static TaskListPayload roundTrip(TaskListPayload p) {
        ByteBuf buf = Unpooled.buffer();
        TaskListPayload.STREAM_CODEC.encode(buf, p);
        TaskListPayload back = TaskListPayload.STREAM_CODEC.decode(buf);
        assertEquals(0, buf.readableBytes(), "bytes left over");
        return back;
    }

    @Test
    void anEmptyListSurvives() {
        assertEquals(List.of(), roundTrip(new TaskListPayload(List.of())).tasks());
    }

    @Test
    void everyKindOfTaskSurvivesWithItsTitleAndProgress() {
        List<RealTask> tasks = List.of(
                new RealTask("vampirism", "vampirism:v_kill1", Component.translatable("task.vampirism.v_kill1"), RealTask.ACCEPTED, 3, 10),
                new RealTask("werewolves", "werewolves:w_kill1", Component.literal("Hunt"), RealTask.AVAILABLE, 0, 1),
                new RealTask("vampirism", "vampirism:feeding_adapter", Component.translatable("task.vampirism.feeding_adapter"), RealTask.DONE, 1, 1));
        assertEquals(tasks, roundTrip(new TaskListPayload(tasks)).tasks());
    }

    @Test
    void theTypeIsOurs() {
        assertTrue(TaskListPayload.TYPE.id().getPath().equals("task_list"));
    }
}
