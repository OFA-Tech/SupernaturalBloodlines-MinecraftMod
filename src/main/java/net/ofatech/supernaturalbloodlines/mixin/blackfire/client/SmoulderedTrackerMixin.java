package net.ofatech.supernaturalbloodlines.mixin.blackfire.client;

import net.ofatech.supernaturalbloodlines.compat.smouldered.BlackCinders;
import dev.vitral.smouldered.Tracker;
import io.github.manasmods.tensura.storage.TensuraStorages;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.ofatech.supernaturalbloodlines.compat.smouldered.BlackFlameChar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Smouldered's Tracker with Tensura's black fire (BlackFlameChar): no doubled char from the black flame hit, and dark cinders on a black-burning entity. */
@Mixin(value = Tracker.class, remap = false)
public abstract class SmoulderedTrackerMixin {
    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private static void supernaturalbloodlines$noDoubleChar(LivingEntity e, DamageSource source, CallbackInfo ci) {
        if (source != null && !BlackFlameChar.countsAsHit(source.typeHolder().unwrapKey().map(k -> k.location()).orElse(null), e.isOnFire())) {
            ci.cancel();
        }
    }

    @Inject(method = "cinders", at = @At("HEAD"))
    private static void supernaturalbloodlines$blackCinders(Minecraft mc, ClientLevel level, LivingEntity e, dev.vitral.smouldered.core.Burn b, boolean burning,
            dev.vitral.smouldered.core.Config c, CallbackInfo ci) {
        BlackCinders.black = TensuraStorages.getEffectFrom(e).isOnBlackFlame();
    }

    @Inject(method = "cinders", at = @At("RETURN"))
    private static void supernaturalbloodlines$cindersDone(Minecraft mc, ClientLevel level, LivingEntity e, dev.vitral.smouldered.core.Burn b, boolean burning,
            dev.vitral.smouldered.core.Config c, CallbackInfo ci) {
        BlackCinders.black = false;
    }

    @Inject(method = "handSparks", at = @At("HEAD"))
    private static void supernaturalbloodlines$blackSparks(Minecraft mc, ClientLevel level, LivingEntity me, dev.vitral.smouldered.core.Burn b,
            dev.vitral.smouldered.core.Config c, CallbackInfo ci) {
        BlackCinders.black = TensuraStorages.getEffectFrom(me).isOnBlackFlame();
    }

    @Inject(method = "handSparks", at = @At("RETURN"))
    private static void supernaturalbloodlines$sparksDone(Minecraft mc, ClientLevel level, LivingEntity me, dev.vitral.smouldered.core.Burn b,
            dev.vitral.smouldered.core.Config c, CallbackInfo ci) {
        BlackCinders.black = false;
    }
}
