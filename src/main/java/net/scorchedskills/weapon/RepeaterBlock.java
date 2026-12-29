package net.scorchedskills.weapon;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.scorchedskills.machine.ArcanaPort;
import net.scorchedskills.machine.Turnable;

import java.util.Arrays;

/** Twin barrels on a swivel, on any side of a block. */
public class RepeaterBlock extends WeaponBlock implements Turnable {
    public static final MapCodec<RepeaterBlock> CODEC = simpleCodec(RepeaterBlock::new);
    /** Away from what it is mounted on. */
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    /** Straight ahead for one on a floor or ceiling. One on a wall points away from the wall. */
    public static final DirectionProperty FRONT = DirectionProperty.create("front", Direction.Plane.HORIZONTAL);
    private static final VoxelShape[] SHAPES = {
            Shapes.or(box(1, 12, 1, 15, 16, 15), box(4, 1, 4, 12, 12, 12)), Shapes.or(box(1, 0, 1, 15, 4, 15), box(4, 4, 4, 12, 15, 12)),
            Shapes.or(box(1, 1, 12, 15, 15, 16), box(4, 4, 1, 12, 12, 12)), Shapes.or(box(1, 1, 0, 15, 15, 4), box(4, 4, 4, 12, 12, 15)),
            Shapes.or(box(12, 1, 1, 16, 15, 15), box(1, 4, 4, 12, 12, 12)), Shapes.or(box(0, 1, 1, 4, 15, 15), box(4, 4, 4, 15, 12, 12))};

    /** With the ports, by where it faces and where its front is. */
    private static final VoxelShape[][] WITH_PORTS = new VoxelShape[6][4];

    static {
        for (Direction facing : Direction.values()) for (Direction front : Direction.Plane.HORIZONTAL) {
            Direction[] sides = Arrays.stream(Direction.values()).filter(d -> d.getAxis() != facing.getAxis() && (facing.getAxis().isHorizontal() || d != front)).toArray(Direction[]::new);
            WITH_PORTS[facing.get3DDataValue()][front.get2DDataValue()] = Shapes.or(SHAPES[facing.get3DDataValue()], ArcanaPort.ports(sides));
        }
    }

    public RepeaterBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP).setValue(FRONT, Direction.NORTH).setValue(LIT, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, FRONT, LIT);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return WITH_PORTS[state.getValue(FACING).get3DDataValue()][state.getValue(FRONT).get2DDataValue()];
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace()).setValue(FRONT, context.getHorizontalDirection());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING))).setValue(FRONT, rotation.rotate(state.getValue(FRONT)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING))).setValue(FRONT, mirror.mirror(state.getValue(FRONT)));
    }

    /** Not where its barrels are at rest. */
    /** From above or below its front turns, and from the sides the whole mount. */
    @Override
    public boolean turn(Level level, BlockPos pos, BlockState state, Direction clicked) {
        Direction facing = state.getValue(FACING);
        if (facing.getAxis() != clicked.getAxis()) return level.setBlockAndUpdate(pos, state.setValue(FACING, Turnable.turned(facing, clicked)));
        return facing.getAxis().isVertical() && level.setBlockAndUpdate(pos, state.setValue(FRONT, state.getValue(FRONT).getClockWise()));
    }

    @Override
    public boolean hasArcanaPort(BlockState state, Direction side) {
        Direction facing = state.getValue(FACING);
        return side != facing && (facing.getAxis().isHorizontal() || side != state.getValue(FRONT));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return WeaponContent.repeaterEntity(pos, state);
    }
}
