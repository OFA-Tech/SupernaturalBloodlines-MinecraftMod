package net.ofatech.supernaturalbloodlines.mixin.blackfire.client;

import dev.vitral.smouldered.Draw;
import io.github.manasmods.tensura.storage.TensuraStorages;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Smouldered's glowing orange embers on the charred skin are not drawn on a black-burning entity: only the dark char and the dark cinders show (BlackFlameChar). */
@Mixin(value = Draw.class, remap = false)
public abstract class SmoulderedDrawMixin {
    @Inject(method = "glow", at = @At("HEAD"), cancellable = true)
    private static void supernaturalbloodlines$noOrangeEmbers(LivingEntity e, Draw.Part part, CallbackInfoReturnable<Integer> cir) {
        if (TensuraStorages.getEffectFrom(e).isOnBlackFlame()) {
            cir.setReturnValue(0);
        }
    }
}
