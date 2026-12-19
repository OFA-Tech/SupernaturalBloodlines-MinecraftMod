package net.ofatech.supernaturalbloodlines.mixin.blackfire;

import io.github.manasmods.tensura.block.BlackFireBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.pixelbank.burnt.procedures.GrassStartProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Burnt clears whatever thin block sits on grass it sets smouldering unless it is a vanilla FireBlock; Tensura's black fire is a plain block, so Burnt
 * wiped the very black fire that lit the grass. Black fire is left standing like fire. Applied only with Tensura and Burnt (BlackFireMixinPlugin).
 */
@Mixin(value = GrassStartProcedure.class, remap = false)
public abstract class BurntGrassKeepsBlackFireMixin {
    @Inject(method = "convertPlantsAbove", at = @At("HEAD"), cancellable = true)
    private static void supernaturalbloodlines$keepBlackFire(LevelAccessor world, double x, double y, double z, CallbackInfo ci) {
        if (world.getBlockState(BlockPos.containing(x, y + 1.0, z)).getBlock() instanceof BlackFireBlock) {
            ci.cancel();
        }
    }
}
