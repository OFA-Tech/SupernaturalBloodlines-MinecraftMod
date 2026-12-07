package net.ofatech.supernaturalbloodlines.mixin.supernatural;

import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.ofatech.supernaturalbloodlines.parts.supernatural.vampireside.VampireTasks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * R603: Vampirism's task button ({@code ServerboundTaskActionPacket}: the task, the board's entity and the action) always lands on the sender's current faction
 * player's manager. A hybrid type is in the Werewolves faction, so a press on a vampire board would find no such board there. This takes that one case over: a hybrid
 * type with a vampire task board open has its action done on its {@code VampirePlayer}'s manager ({@link VampireTasks#handle}); every other packet is Vampirism's,
 * untouched. The packet class is not in the API jar, so it is read through its record accessors.
 */
@Mixin(targets = "de.teamlapen.vampirism.server.ServerPayloadHandler")
public abstract class VampireTaskActionMixin {
    @Inject(method = "handleTaskActionPacket", at = @At("HEAD"), cancellable = true, require = 0)
    private void supernaturalbloodlines$vampireBoard(@Coerce Object packet, IPayloadContext context, CallbackInfo ci) {
        if (!(context.player() instanceof ServerPlayer player) || !VampireTasks.routes(player)) {
            return;
        }
        try {
            UUID task = (UUID) packet.getClass().getMethod("task").invoke(packet);
            UUID board = (UUID) packet.getClass().getMethod("entityId").invoke(packet);
            String action = ((Enum<?>) packet.getClass().getMethod("action").invoke(packet)).name();
            context.enqueueWork(() -> VampireTasks.handle(player, task, board, action));
            ci.cancel();
        } catch (ReflectiveOperationException | RuntimeException e) {
            // not a packet we know: Vampirism handles it
        }
    }
}
