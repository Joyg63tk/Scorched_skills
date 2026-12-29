package net.scorchedskills.defense;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.scorchedskills.machine.ArcanaGlow;
import net.scorchedskills.machine.ArcanaPort;
import net.scorchedskills.machine.DeviceBlockEntity;
import net.scorchedskills.machine.Turnable;

/** Three of these side by side make a Barrier Projector, which holds up a wall that stops shots from in front. */
public class BarrierBlock extends BaseEntityBlock implements ArcanaPort, Turnable {
    public static final MapCodec<BarrierBlock> CODEC = simpleCodec(BarrierBlock::new);

    public enum Part implements StringRepresentable {
        NONE("none"), LEFT("left"), MIDDLE("middle"), RIGHT("right");

        private final String name;

        Part(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    /** Where its wall goes. */
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    /** The way the three lie. Always level, and never along FACING. */
    public static final EnumProperty<Direction.Axis> ROW = BlockStateProperties.HORIZONTAL_AXIS;
    public static final EnumProperty<Part> PART = EnumProperty.create("part", Part.class);
    /** While a working Soul Core is connected. */
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    private static final VoxelShape[] SHAPES = {box(0, 6, 0, 16, 16, 16), box(0, 0, 0, 16, 10, 16),
            box(0, 0, 6, 16, 16, 16), box(0, 0, 0, 16, 16, 10), box(6, 0, 0, 16, 16, 16), box(0, 0, 0, 10, 16, 16)};

    public BarrierBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(ROW, Direction.Axis.X).setValue(PART, Part.NONE).setValue(LIT, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, ROW, PART, LIT);
    }

    /** Toward the left end, for someone behind the wall who looks out through it. */
    public static Direction left(BlockState state) {
        Direction facing = state.getValue(FACING);
        if (facing.getAxis().isHorizontal()) return facing.getCounterClockWise();
        return state.getValue(ROW) == Direction.Axis.X ? Direction.WEST : Direction.NORTH;
    }

    /** Facing this way, with a row that fits. */
    public static BlockState facing(BlockState state, Direction facing, Direction.Axis row) {
        return state.setValue(FACING, facing).setValue(ROW, facing.getAxis().isHorizontal() ? facing.getClockWise().getAxis() : row);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(FACING).get3DDataValue()];
    }

    /** The wall goes the way the player looks. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return facing(defaultBlockState(), context.getNearestLookingDirection(), context.getHorizontalDirection().getClockWise().getAxis());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        Direction.Axis row = state.getValue(ROW);
        if (rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90) row = row == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
        return facing(state, rotation.rotate(state.getValue(FACING)), row);
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    /** A whole projector turns around the line its three blocks lie in, so that they stay joined. */
    @Override
    public boolean turn(Level level, BlockPos pos, BlockState state, Direction clicked) {
        Direction facing = state.getValue(FACING);
        if (state.getValue(PART) == Part.NONE) {
            Direction row = Turnable.turned(Direction.fromAxisAndDirection(state.getValue(ROW), Direction.AxisDirection.POSITIVE), clicked);
            Direction to = Turnable.turned(facing, clicked);
            // The three never lie on top of each other.
            return level.setBlockAndUpdate(pos, facing(state, to, row.getAxis().isHorizontal() ? row.getAxis() : clicked.getAxis()));
        }
        Direction.Axis row = state.getValue(ROW);
        Direction to = facing.getClockWise(row), left = left(state);
        int place = switch (state.getValue(PART)) {
            case LEFT -> 0;
            case RIGHT -> 2;
            default -> 1;
        };
        for (int i = 0; i < 3; i++) {
            BlockPos at = pos.relative(left, place - i);
            BlockState there = level.getBlockState(at);
            if (there.is(this) && there.getValue(FACING) == facing && there.getValue(ROW) == row) level.setBlockAndUpdate(at, facing(there, to, row).setValue(PART, Part.NONE));
        }
        return true;
    }

    @Override
    public boolean hasArcanaPort(BlockState state, Direction side) {
        return side != state.getValue(FACING);
    }

    @Override
    public boolean carriesArcana() {
        return true;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!oldState.is(this)) ArcanaGlow.check(level, pos);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        ArcanaGlow.check(level, pos);
        return state;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return DefenseContent.barrierEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, DefenseContent.BARRIER_ENTITY.get(), (l, pos, s, barrier) -> barrier.tick(l));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return DeviceBlockEntity.read(level, pos, player);
    }
}
