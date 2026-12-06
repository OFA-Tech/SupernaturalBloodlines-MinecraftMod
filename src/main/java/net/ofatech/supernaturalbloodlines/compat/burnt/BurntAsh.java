package net.ofatech.supernaturalbloodlines.compat.burnt;

import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.compat.burnt.BurntAshRules.Verdict;

/**
 * The ash of a block Burnt burns. Burnt has no burn-out hook and no mod can name a block of its own as a destination, so our own blocks tell us when it
 * takes them ({@link #onReplaced}, called from their {@code onRemove}): the position goes in a saved ledger, and every two seconds the ledger is read; when
 * the Burnt block there is a burnt one (or the block is gone) the ash is dropped. Dropped at once it would burn up in the fire. No Burnt class is named:
 * the new block is known by its id, and without Burnt nothing is recorded.
 */
@EventBusSubscriber(modid = SupernaturalBloodlines.MODID)
public final class BurntAsh {
    private static final int POLL_TICKS = 40;

    private BurntAsh() {
    }

    private static boolean loaded() {
        return ModList.get().isLoaded("burnt");
    }

    private static ResourceLocation idOf(BlockState state) {
        return BuiltInRegistries.BLOCK.getKey(state.getBlock());
    }

    /** Called when {@code oldState} (one of our blocks) is replaced by {@code newState}. */
    public static void onReplaced(Level level, BlockPos pos, BlockState oldState, BlockState newState) {
        if (!(level instanceof ServerLevel server) || oldState.is(newState.getBlock()) || !loaded() || !BurntAshRules.isBurnt(idOf(newState))) {
            return;
        }
        Block block = oldState.getBlock();
        int max = block instanceof CropBlock crop ? crop.getMaxAge() : 0;
        int age = block instanceof CropBlock crop && crop.isMaxAge(oldState) ? max : 0;
        BurntAshRules.ash(idOf(oldState), age, max, level.random.nextDouble()).ifPresent(ash -> BurntAshLedger.get(server).add(pos, ash, server.getGameTime()));
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post e) {
        if (e.getLevel() instanceof ServerLevel level && level.getGameTime() % POLL_TICKS == 0 && loaded()) {
            poll(level);
        }
    }

    /** One look at every waiting position: public so a test can run it without waiting for the clock. */
    public static void poll(ServerLevel level) {
        BurntAshLedger ledger = BurntAshLedger.get(level);
        if (ledger.size() == 0) {
            return;
        }
        long now = level.getGameTime();
        for (Map.Entry<Long, BurntAshLedger.Entry> waiting : List.copyOf(ledger.entries().entrySet())) {
            BlockPos pos = BlockPos.of(waiting.getKey());
            if (!level.isLoaded(pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            Verdict verdict = BurntAshRules.judge(idOf(state), state.isAir(), waiting.getValue().since(), now);
            if (verdict == Verdict.WAIT) {
                continue;
            }
            ledger.remove(waiting.getKey());
            if (verdict == Verdict.DONE) {
                BurntAshRules.Ash ash = waiting.getValue().ash();
                BuiltInRegistries.ITEM.getOptional(ash.item()).ifPresent(item -> Block.popResource(level, pos, new ItemStack(item, ash.count())));
            }
        }
    }
}
