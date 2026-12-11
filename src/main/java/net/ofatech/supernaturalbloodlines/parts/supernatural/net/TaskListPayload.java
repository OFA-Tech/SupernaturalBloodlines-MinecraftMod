package net.ofatech.supernaturalbloodlines.parts.supernatural.net;

import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.shared.hub.RealTask;

/**
 * R609, server to client: the real Vampirism and Werewolves tasks of the player (taken, offered at a master, done), whole (a client replaces what it had). Sent with
 * the hub snapshot. Nothing about anybody else.
 */
public record TaskListPayload(List<RealTask> tasks) implements CustomPacketPayload {
    public static final Type<TaskListPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "task_list"));

    private static final StreamCodec<ByteBuf, RealTask> TASK = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(16), RealTask::side,
            ByteBufCodecs.stringUtf8(128), RealTask::id,
            ByteBufCodecs.fromCodec(ComponentSerialization.CODEC), RealTask::title,
            ByteBufCodecs.VAR_INT, RealTask::status,
            ByteBufCodecs.VAR_INT, RealTask::progress,
            ByteBufCodecs.VAR_INT, RealTask::target,
            RealTask::new);

    public static final StreamCodec<ByteBuf, TaskListPayload> STREAM_CODEC = TASK.apply(ByteBufCodecs.list(RealTask.MAX)).map(TaskListPayload::new, TaskListPayload::tasks);

    @Override
    public Type<TaskListPayload> type() {
        return TYPE;
    }
}
