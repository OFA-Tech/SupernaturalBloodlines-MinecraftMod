package net.ofatech.supernaturalbloodlines.mixin.blackfire.client;

import net.ofatech.supernaturalbloodlines.compat.smouldered.BlackCinders;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.TextureSheetParticle;
import net.ofatech.supernaturalbloodlines.compat.smouldered.BlackFlameChar;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A Smouldered cinder made for a black-burning entity keeps BlackFlameChar's dark tint instead of Smouldered's orange, every time it recolours. */
@Mixin(targets = "dev.vitral.smouldered.Cinder", remap = false)
public abstract class SmoulderedCinderMixin extends TextureSheetParticle {
    @Shadow
    @Final
    private float hot;
    @Unique
    private boolean supernaturalbloodlines$black;

    protected SmoulderedCinderMixin(ClientLevel level, double x, double y, double z) {
        super(level, x, y, z);
    }

    @Inject(method = "<init>(Lnet/minecraft/client/multiplayer/ClientLevel;DDDLnet/minecraft/client/renderer/texture/TextureAtlasSprite;Lnet/minecraft/util/RandomSource;F)V",
            at = @At("TAIL"))
    private void supernaturalbloodlines$mark(CallbackInfo ci) {
        supernaturalbloodlines$black = BlackCinders.black;
        if (supernaturalbloodlines$black) {
            supernaturalbloodlines$tint(0.0F);
        }
    }

    @Inject(method = "colour", at = @At("TAIL"))
    private void supernaturalbloodlines$recolour(float t, CallbackInfo ci) {
        if (supernaturalbloodlines$black) {
            supernaturalbloodlines$tint(t);
        }
    }

    @Unique
    private void supernaturalbloodlines$tint(float t) {
        float[] c = BlackFlameChar.cinder(hot, t);
        setColor(c[0], c[1], c[2]);
    }
}
