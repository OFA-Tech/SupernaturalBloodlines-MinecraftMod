package net.ofatech.supernaturalbloodlines.parts.artifacts.block;


import com.mojang.serialization.MapCodec;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.RedstoneSide;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.ofatech.supernaturalbloodlines.core.Supernatural;
import net.ofatech.supernaturalbloodlines.parts.artifacts.AshBarrier;
import net.ofatech.supernaturalbloodlines.parts.artifacts.MountainAsh;
import net.ofatech.supernaturalbloodlines.shared.werewolves.EmissaryLines;

/**
 * A line of mountain ash (R95), carrying no power. Walkers that are {@link Supernatural#isPrey}
 * (vampire and werewolf types; witches and siphoners pass) meet a wall 2 blocks high; everyone else walks through, and so
 * do their arrows... except that a projectile whose owner is prey hits the wall. A line laid by a pack Emissary (the block
 * entity flag) also stops the mobs in {@code #supernaturalbloodlines:supernatural_mobs}. What the shape cannot do (a jump over it,
 * everything about a closed ring) is {@link AshBarrier}'s.
 *
 * <p>One cell holds ash on any of its six faces (like glow lichen): {@link #FLOOR} is the line that looks like redstone dust and
 * joins its neighbours (the {@code north/east/south/west} states are vanilla's {@link RedstoneSide}: connected on the level, up a
 * wall, or not), {@link #CEILING} and the four {@code wall_*} states are a coat on the face of the solid block on that side. A
 * cell with ash on any face is the same wall for prey. Vanilla's wire shape logic is copied without its power, not extended.
 */
public class MountainAshLineBlock extends BaseEntityBlock {
    public static final MapCodec<MountainAshLineBlock> CODEC = simpleCodec(MountainAshLineBlock::new);
    /** The ash on the block below; an old line (saved with no properties) is this alone. */
    public static final BooleanProperty FLOOR = BooleanProperty.create("floor");
    public static final BooleanProperty CEILING = BooleanProperty.create("ceiling");
    private static final Map<Direction, BooleanProperty> WALLS = Map.of(
            Direction.NORTH, BooleanProperty.create("wall_north"), Direction.EAST, BooleanProperty.create("wall_east"),
            Direction.SOUTH, BooleanProperty.create("wall_south"), Direction.WEST, BooleanProperty.create("wall_west"));
    private static final Map<Direction, EnumProperty<RedstoneSide>> CONNECTIONS = Map.of(
            Direction.NORTH, BlockStateProperties.NORTH_REDSTONE, Direction.EAST, BlockStateProperties.EAST_REDSTONE,
            Direction.SOUTH, BlockStateProperties.SOUTH_REDSTONE, Direction.WEST, BlockStateProperties.WEST_REDSTONE);
    private static final Map<Direction, VoxelShape> FACE_SHAPES = Map.of(
            Direction.DOWN, Block.box(0, 0, 0, 16, 1, 16), Direction.UP, Block.box(0, 15, 0, 16, 16, 16),
            Direction.NORTH, Block.box(0, 0, 0, 16, 16, 1), Direction.EAST, Block.box(15, 0, 0, 16, 16, 16),
            Direction.SOUTH, Block.box(0, 0, 15, 16, 16, 16), Direction.WEST, Block.box(0, 0, 0, 1, 16, 16));
    /** The tallest wall the collision code can see: it looks one block below the feet, so a shape over 2 high would never be met. */
    private static final VoxelShape WALL = Shapes.box(0, 0, 0, 1, 2.0, 1);

    public MountainAshLineBlock(Properties properties) {
        super(properties);
        BlockState state = stateDefinition.any().setValue(FLOOR, true).setValue(CEILING, false);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            state = state.setValue(WALLS.get(d), false).setValue(CONNECTIONS.get(d), RedstoneSide.NONE);
        }
        registerDefaultState(state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FLOOR, CEILING);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            builder.add(WALLS.get(d), CONNECTIONS.get(d));
        }
    }

    /** The state property of the ash on the face of the solid block in direction {@code face} of the cell (DOWN is the floor). */
    public static BooleanProperty faceProperty(Direction face) {
        return face == Direction.DOWN ? FLOOR : face == Direction.UP ? CEILING : WALLS.get(face);
    }

    public static EnumProperty<RedstoneSide> connection(Direction side) {
        return CONNECTIONS.get(side);
    }

    public static boolean hasFace(BlockState state, Direction face) {
        return state.getValue(faceProperty(face));
    }

    private static boolean hasAnyFace(BlockState state) {
        for (Direction d : Direction.values()) {
            if (hasFace(state, d)) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasVacantFace(BlockState state) {
        for (Direction d : Direction.values()) {
            if (!hasFace(state, d)) {
                return true;
            }
        }
        return false;
    }

    /** A cell with no ash on any face, the start of a placement. */
    private BlockState bare() {
        return defaultBlockState().setValue(FLOOR, false);
    }

    private static boolean supported(BlockGetter level, BlockPos pos, Direction face) {
        BlockPos support = pos.relative(face);
        return level.getBlockState(support).isFaceSturdy(level, support, face.getOpposite());
    }

    private boolean joins(BlockState state) {
        return state.is(this) && state.getValue(FLOOR);
    }

    /** Vanilla's RedStoneWireBlock#getConnectingSide without power: level, up a wall, down a step, or nothing. */
    private RedstoneSide sideOf(BlockGetter level, BlockPos pos, Direction side, boolean openAbove) {
        BlockPos next = pos.relative(side);
        BlockState nextState = level.getBlockState(next);
        if (openAbove && nextState.isFaceSturdy(level, next, Direction.UP) && joins(level.getBlockState(next.above()))) {
            return nextState.isFaceSturdy(level, next, side.getOpposite()) ? RedstoneSide.UP : RedstoneSide.SIDE;
        }
        if (joins(nextState) || !nextState.isRedstoneConductor(level, next) && joins(level.getBlockState(next.below()))) {
            return RedstoneSide.SIDE;
        }
        return RedstoneSide.NONE;
    }

    /**
     * The connection states of a cell (vanilla's getConnectionState): a floor line joins the lines around it, climbs a wall that
     * has ash on its top or a wall coat laid on it, and a lone connection continues straight through the cell; with none it stays
     * a dot. A cell with no floor line has no connections.
     */
    public BlockState connections(BlockGetter level, BlockState state, BlockPos pos) {
        BlockState result = state;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            result = result.setValue(CONNECTIONS.get(d), RedstoneSide.NONE);
        }
        if (!state.getValue(FLOOR)) {
            return result;
        }
        boolean openAbove = !level.getBlockState(pos.above()).isRedstoneConductor(level, pos.above());
        for (Direction d : Direction.Plane.HORIZONTAL) {
            result = result.setValue(CONNECTIONS.get(d), state.getValue(WALLS.get(d)) ? RedstoneSide.UP : sideOf(level, pos, d, openAbove));
        }
        boolean north = result.getValue(CONNECTIONS.get(Direction.NORTH)).isConnected();
        boolean east = result.getValue(CONNECTIONS.get(Direction.EAST)).isConnected();
        boolean south = result.getValue(CONNECTIONS.get(Direction.SOUTH)).isConnected();
        boolean west = result.getValue(CONNECTIONS.get(Direction.WEST)).isConnected();
        if (!(north || east || south || west)) {
            return result;
        }
        boolean noNorthSouth = !north && !south;
        boolean noEastWest = !east && !west;
        if (!west && noNorthSouth) {
            result = result.setValue(CONNECTIONS.get(Direction.WEST), RedstoneSide.SIDE);
        }
        if (!east && noNorthSouth) {
            result = result.setValue(CONNECTIONS.get(Direction.EAST), RedstoneSide.SIDE);
        }
        if (!north && noEastWest) {
            result = result.setValue(CONNECTIONS.get(Direction.NORTH), RedstoneSide.SIDE);
        }
        if (!south && noEastWest) {
            result = result.setValue(CONNECTIONS.get(Direction.SOUTH), RedstoneSide.SIDE);
        }
        return result;
    }

    /**
     * Dust clicked on the face of a solid block coats that face (a floor when it is the top of the block). Clicked on a cell that
     * already holds ash it adds the face the player is looking at, like glow lichen.
     */
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState here = level.getBlockState(pos);
        BlockState base = here.is(this) ? here : bare();
        Direction[] candidates = context.replacingClickedOnBlock() ? context.getNearestLookingDirections()
                : new Direction[] {context.getClickedFace().getOpposite()};
        for (Direction face : candidates) {
            if (!hasFace(base, face) && supported(level, pos, face)) {
                return connections(level, base.setValue(faceProperty(face), true), pos);
            }
        }
        return null;
    }

    @Override
    protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        return context.getItemInHand().is(MountainAsh.DUST.get()) && hasVacantFace(state);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        BlockState result = state;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            Direction to = rotation.rotate(d);
            result = result.setValue(WALLS.get(to), state.getValue(WALLS.get(d))).setValue(CONNECTIONS.get(to), state.getValue(CONNECTIONS.get(d)));
        }
        return result;
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        BlockState result = state;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            Direction to = mirror.mirror(d);
            result = result.setValue(WALLS.get(to), state.getValue(WALLS.get(d))).setValue(CONNECTIONS.get(to), state.getValue(CONNECTIONS.get(d)));
        }
        return result;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MountainAshLineBlockEntity(pos, state);
    }

    /**
     * A line laid by a pack Emissary (the species part says who that is) is the stronger one. The placer is written down for
     * Ashwarden; a face added to a cell that already has a placer leaves it as it was.
     */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide && placer instanceof Player p && level.getBlockEntity(pos) instanceof MountainAshLineBlockEntity line
                && line.owner() == null) {
            line.setOwner(p.getUUID());
            if (EmissaryLines.isEmissary(p)) {
                line.setEmissary(true);
            }
        }
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    /** The outline is one pixel thick on every face that holds ash. */
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        VoxelShape shape = Shapes.empty();
        for (Direction d : Direction.values()) {
            if (hasFace(state, d)) {
                shape = Shapes.or(shape, FACE_SHAPES.get(d));
            }
        }
        return shape;
    }

    /** Who this line stops. A projectile counts as its owner, a mount as its passengers. */
    public static boolean blocks(@Nullable Entity entity, BlockGetter level, BlockPos pos) {
        if (entity == null) {
            return false;
        }
        if (entity instanceof Projectile p) {
            return p.getOwner() != null && Supernatural.isAshBound(p.getOwner());
        }
        if (Supernatural.isAshBound(entity)) {
            return true;
        }
        if (entity.isVehicle()) {
            for (Entity passenger : entity.getIndirectPassengers()) {
                if (Supernatural.isAshBound(passenger)) {
                    return true;
                }
            }
        }
        // the block entity is only read for the few mobs an emissary line adds
        return entity.getType().is(MountainAsh.SUPERNATURAL_MOBS)
                && level.getBlockEntity(pos) instanceof MountainAshLineBlockEntity line && line.isEmissary();
    }

    /**
     * Vanilla caches {@code hasLargeCollisionShape} from this method called with {@link EmptyBlockGetter} and an empty
     * context, and {@code BlockCollisions} skips the cells in the one block margin of a mover's box unless that flag is
     * set. A line that answers "nothing" there is never seen by an entity whose feet are above the line's own cell (a
     * jump), so that one call gets the wall; it only feeds the cache (not a full block, so nothing suffocates).
     */
    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        if (level == EmptyBlockGetter.INSTANCE) {
            return WALL;
        }
        // an unknown walker (no entity) and non-entity contexts pass
        return ctx instanceof EntityCollisionContext e && blocks(e.getEntity(), level, pos) ? WALL : Shapes.empty();
    }

    /**
     * The support shape defaults to the collision shape, and the cached one (the {@code EmptyBlockGetter} call above) is the
     * wall, so without this the line would count as a sturdy full face: torches, more dust and spawns would sit on it.
     */
    @Override
    protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
        return Shapes.empty();
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        boolean any = false;
        for (Direction d : Direction.values()) {
            if (hasFace(state, d)) {
                any = true;
                if (!supported(level, pos, d)) {
                    return false;
                }
            }
        }
        return any;
    }

    /** A face whose block went is lost (a line with no face left pops off; only the neighbour that changed is asked), and the connections follow the neighbours. */
    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        BlockState result = state;
        if (hasFace(result, direction) && !supported(level, pos, direction)) {
            result = result.setValue(faceProperty(direction), false);
        }
        return hasAnyFace(result) ? connections(level, result, pos) : Blocks.AIR.defaultBlockState();
    }

    /** Vanilla's updateNeighbourShapes only reaches the six neighbours; a line one step up or down the side needs a nudge. */
    private void refreshSteps(Level level, BlockPos pos) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            for (int dy = -1; dy <= 1; dy += 2) {
                BlockPos other = pos.relative(d).above(dy);
                BlockState state = level.getBlockState(other);
                if (joins(state)) {
                    BlockState updated = connections(level, state, other);
                    if (updated != state) {
                        level.setBlock(other, updated, Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide) {
            AshBarrier.add(level, pos);
            refreshSteps(level, pos);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        super.onRemove(state, level, pos, newState, movedByPiston);
        if (!level.isClientSide && !state.is(newState.getBlock())) {
            AshBarrier.remove(level, pos);
            refreshSteps(level, pos);
        }
    }

    /** A line saved before the connections existed loads as a dot; the tick its block entity asks for at load joins it up. */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        BlockState updated = connections(level, state, pos);
        if (updated != state) {
            level.setBlock(pos, updated, Block.UPDATE_CLIENTS);
        }
    }
}
