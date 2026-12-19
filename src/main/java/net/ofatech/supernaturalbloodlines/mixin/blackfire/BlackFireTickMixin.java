package net.ofatech.supernaturalbloodlines.mixin.blackfire;

import io.github.manasmods.tensura.block.BlackFireBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** After Tensura's black fire ticks, it may spread the way Burnt Additions' soul fire does (BlackFireSpread). Applied only with Tensura and Burnt Additions. */
@Mixin(BlackFireBlock.class)
public abstract class BlackFireTickMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void supernaturalbloodlines$spread(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        net.ofatech.supernaturalbloodlines.compat.burnt.BlackFireSpread.afterTick(state, level, pos);
    }
}
