package net.scorchedskills.machine;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.UnaryOperator;

/**
 * A block in the frame of an Extractor rig. Its place in the frame says what it was before and where the Extractor is,
 * so it needs no memory of its own.
 */
public class RigPartBlock extends Block implements ArcanaPort {
    public static final MapCodec<RigPartBlock> CODEC = simpleCodec(RigPartBlock::new);
    /** Where the Extractor points. */
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    /** See RigShape. */
    public static final IntegerProperty X = IntegerProperty.create("x", 0, 2), Y = IntegerProperty.create("y", 0, 2), Z = IntegerProperty.create("z", 0, 2);
    /** While a working Soul Core powers it, like a pipe. */
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    /** How thick the beams are, in pixels. */
    private static final int BEAM = 6;

    private final Map<BlockState, VoxelShape> shapes = new ConcurrentHashMap<>();

    public RigPartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(X, 0).setValue(Y, 0).setValue(Z, 0).setValue(LIT, false));
    }

    BlockState at(Direction facing, int x, int y, int z) {
        return defaultBlockState().setValue(FACING, facing).setValue(X, x).setValue(Y, y).setValue(Z, z);
    }

    /** From the Extractor to this part. */
    private static Vec3i offset(BlockState part) {
        return RigShape.turn(part.getValue(FACING), new Vec3i(part.getValue(X) - 1, part.getValue(Y) - 1, part.getValue(Z) - 1));
    }

    /** Where the Extractor is, seen from a part of its frame. */
    public static BlockPos middle(BlockState part, BlockPos pos) {
        return pos.subtract(offset(part));
    }

    /** The block it was before. */
    public static Block original(BlockState part) {
        return RigShape.blockAt(part.getValue(X), part.getValue(Y), part.getValue(Z));
    }

    static boolean samePlace(BlockState state, BlockState part) {
        return state.is(part.getBlock()) && state.setValue(LIT, false) == part.setValue(LIT, false);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, X, Y, Z, LIT);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes.computeIfAbsent(state.setValue(LIT, false), RigPartBlock::beams);
    }

    /** The beams that run through this place: along all edges of the frame, around its middle, and from there to the Extractor. */
    private static VoxelShape beams(BlockState state) {
        int x = state.getValue(X), y = state.getValue(Y), z = state.getValue(Z);
        Direction facing = state.getValue(FACING);
        VoxelShape shape = Shapes.empty();
        if (x != 1 && y != 1) shape = Shapes.or(shape, beam(facing, x, y, -1));
        if (y != 1) shape = Shapes.or(shape, beam(facing, -1, y, z));
        if (x != 1) shape = Shapes.or(shape, beam(facing, x, -1, z));
        if (RigShape.isSide(x, y, z)) shape = Shapes.or(shape, x == 1 ? beam(facing, 1, -1, 1) : beam(facing, -1, 1, 1));
        return shape;
    }

    /** A beam at this place of the frame, along the axis that is -1. */
    private static VoxelShape beam(Direction facing, int x, int y, int z) {
        // Twice the distance from the middle of the block, so that everything is a whole number.
        Vec3i a = RigShape.turn(facing, new Vec3i(edge(x, false), edge(y, false), edge(z, false)));
        Vec3i b = RigShape.turn(facing, new Vec3i(edge(x, true), edge(y, true), edge(z, true)));
        return box(8 + Math.min(a.getX(), b.getX()) / 2.0, 8 + Math.min(a.getY(), b.getY()) / 2.0, 8 + Math.min(a.getZ(), b.getZ()) / 2.0,
                8 + Math.max(a.getX(), b.getX()) / 2.0, 8 + Math.max(a.getY(), b.getY()) / 2.0, 8 + Math.max(a.getZ(), b.getZ()) / 2.0);
    }

    private static int edge(int place, boolean far) {
        return switch (place) {
            case 0 -> far ? 2 * BEAM - 16 : -16;
            case 1 -> far ? BEAM : -BEAM;
            case 2 -> far ? 16 : 16 - 2 * BEAM;
            default -> far ? 16 : -16;
        };
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return moved(state, rotation.rotate(state.getValue(FACING)), v -> new BlockPos(v).rotate(rotation));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return moved(state, mirror.mirror(state.getValue(FACING)), v -> switch (mirror) {
            case NONE -> v;
            case LEFT_RIGHT -> new Vec3i(v.getX(), v.getY(), -v.getZ());
            case FRONT_BACK -> new Vec3i(-v.getX(), v.getY(), v.getZ());
        });
    }

    /** The part it is after the whole frame was turned or mirrored. */
    private static BlockState moved(BlockState state, Direction facing, UnaryOperator<Vec3i> move) {
        Vec3i place = RigShape.turnBack(facing, move.apply(offset(state)));
        return state.setValue(FACING, facing).setValue(X, place.getX() + 1).setValue(Y, place.getY() + 1).setValue(Z, place.getZ() + 1);
    }

    @Override
    public boolean hasArcanaPort(BlockState state, Direction side) {
        return true;
    }

    /** From pipes at any side to the Extractor. */
    @Override
    public boolean carriesArcana() {
        return true;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (oldState.is(this)) return;
        level.invalidateCapabilities(pos);
        ArcanaGlow.check(level, pos);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        super.onRemove(state, level, pos, newState, movedByPiston);
        if (!newState.is(this)) level.invalidateCapabilities(pos);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        ArcanaGlow.check(level, pos);
        // The rest of the rig may still be on its way, so look a tick later.
        level.scheduleTick(pos, this, 1);
        return state;
    }

    /** Without its Extractor it is an ordinary block again. */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        BlockPos middle = middle(state, pos);
        if (!level.isLoaded(middle)) return;
        BlockState there = level.getBlockState(middle);
        if (!RigShape.isRig(there) || RigShape.facing(there) != state.getValue(FACING)) level.setBlockAndUpdate(pos, original(state).defaultBlockState());
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        return List.of(new ItemStack(original(state)));
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return new ItemStack(original(state));
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        return Extractor.useBucket(stack, level, pos, player, hand);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!MachineContent.readsByHand(player)) return InteractionResult.PASS;
        Extractor.report(level, pos, player);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
