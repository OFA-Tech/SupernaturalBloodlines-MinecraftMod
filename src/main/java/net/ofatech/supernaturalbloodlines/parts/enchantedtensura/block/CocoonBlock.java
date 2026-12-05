package net.ofatech.supernaturalbloodlines.parts.enchantedtensura.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.PartBlocks;
import net.ofatech.supernaturalbloodlines.parts.raceforms.FormService;

/**
 * The Cocoon the Cocoon rite sets on its circle: a low, bed-like block. Sleeping in it through a whole night, until morning, opens an insect's human form
 * (once: the cocoon is spent). Being woken early opens nothing. It sets no spawn point (it has no facing, so vanilla's bed rules do not apply to it).
 */
public class CocoonBlock extends Block {
    public static final String OPENED = "supernaturalbloodlines.raceform.cocoon_opened";
    public static final String ROUTE = "rite:cocoon";
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 8, 16);

    public CocoonBlock(Properties properties) {
        super(properties);
    }

    /** Listens for the wake-up of a sleeper. */
    public static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerWakeUpEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                wake(p, e.wakeImmediately());
            }
        });
    }

    /** What waking does: after a full night in a cocoon, an insect gets its form and the cocoon is spent. */
    public static void wake(ServerPlayer p, boolean wakeImmediately) {
        if (wakeImmediately) {
            return;
        }
        BlockPos at = p.getSleepingPos().orElse(null);
        if (at == null || !p.level().getBlockState(at).is(PartBlocks.COCOON.get())) {
            return;
        }
        if (FormService.state(p).humanUnlocked().contains(ROUTE)) {
            return;
        }
        if (FormService.unlock(p, ROUTE)) {
            p.level().removeBlock(at, false);
            p.sendSystemMessage(Component.translatable(OPENED));
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (player instanceof ServerPlayer sp) {
            if (!level.dimensionType().natural() || level.isDay()) {
                sp.displayClientMessage(Player.BedSleepingProblem.NOT_POSSIBLE_NOW.getMessage(), true);
            } else {
                sp.startSleepInBed(pos).ifLeft(problem -> {
                    if (problem.getMessage() != null) {
                        sp.displayClientMessage(problem.getMessage(), true);
                    }
                });
            }
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean isBed(BlockState state, BlockGetter level, BlockPos pos, LivingEntity sleeper) {
        return true;
    }

    @Override
    public Direction getBedDirection(BlockState state, LevelReader level, BlockPos pos) {
        return Direction.SOUTH;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
