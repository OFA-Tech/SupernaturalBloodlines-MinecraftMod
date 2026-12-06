package net.ofatech.supernaturalbloodlines.parts.artifacts.werewolves;

import java.util.function.Supplier;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.CropBlock;

/** A wolfsbane crop: a wheat-like crop on farmland; the loot table gives the plant when ripe and the seeds always. */
public class WolfsbaneCropBlock extends CropBlock {
    private final Supplier<? extends ItemLike> seeds;

    public WolfsbaneCropBlock(Properties properties, Supplier<? extends ItemLike> seeds) {
        super(properties);
        this.seeds = seeds;
    }

    @Override
    protected ItemLike getBaseSeedId() {
        return seeds.get();
    }

    /** Burnt's fire leaves the plant's ash (compat/burnt, only with Burnt). */
    @Override
    protected void onRemove(net.minecraft.world.level.block.state.BlockState state, net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos,
            net.minecraft.world.level.block.state.BlockState newState, boolean movedByPiston) {
        net.ofatech.supernaturalbloodlines.compat.burnt.BurntAsh.onReplaced(level, pos, state, newState);
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
