package net.ofatech.supernaturalbloodlines.compat.burnt;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/** A log that tells {@link BurntAsh} when it is replaced, so Burnt's fire can leave ash. Behaves as a plain log otherwise. */
public class AshLogBlock extends RotatedPillarBlock {
    public AshLogBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        BurntAsh.onReplaced(level, pos, state, newState);
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
