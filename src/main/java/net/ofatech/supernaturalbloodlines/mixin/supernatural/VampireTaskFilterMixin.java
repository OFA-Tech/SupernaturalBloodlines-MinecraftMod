package net.ofatech.supernaturalbloodlines.mixin.supernatural;

import de.teamlapen.vampirism.api.entity.player.IFactionPlayer;
import de.teamlapen.vampirism.api.entity.player.task.Task;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.ofatech.supernaturalbloodlines.parts.supernatural.vampireside.VampireTasks;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * R602: Vampirism builds a task list from {@code TaskManager.isTaskUnlocked} (both overloads: the key is what completing and removing a task ask, the holder is
 * what building the list asks). For a hybrid type's {@code VampirePlayer} a task that needs vampire-only state (infecting creatures, capturing a village) is locked, so
 * it is never offered. Every other manager is Vampirism's, untouched.
 */
@Mixin(targets = "de.teamlapen.vampirism.entity.player.TaskManager")
public abstract class VampireTaskFilterMixin {
    @Shadow
    @Final
    private IFactionPlayer<?> factionPlayer;
    @Shadow
    @Final
    private Registry<Task> registry;

    @Inject(method = "isTaskUnlocked(Lnet/minecraft/resources/ResourceKey;)Z", at = @At("HEAD"), cancellable = true, require = 0)
    private void supernaturalbloodlines$hideByKey(ResourceKey<Task> key, CallbackInfoReturnable<Boolean> cir) {
        Task task = registry.get(key.location());
        if (task != null && VampireTasks.hidden(factionPlayer, task)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "isTaskUnlocked(Lnet/minecraft/core/Holder;)Z", at = @At("HEAD"), cancellable = true, require = 0)
    private void supernaturalbloodlines$hideByHolder(Holder<Task> task, CallbackInfoReturnable<Boolean> cir) {
        if (VampireTasks.hidden(factionPlayer, task.value())) {
            cir.setReturnValue(false);
        }
    }
}
