package net.scorchedskills.weapon;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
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
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.scorchedskills.machine.Turnable;

import java.util.List;

/** Four of these in a square make a Gravity Mortar. */
public class MortarBlock extends WeaponBlock implements Turnable {
    public static final MapCodec<MortarBlock> CODEC = simpleCodec(MortarBlock::new);

    public enum Part implements StringRepresentable {
        NONE("none"), BACK_LEFT("back_left"), BACK_RIGHT("back_right"), FRONT_LEFT("front_left"), FRONT_RIGHT("front_right");

        private final String name;

        Part(String name) {
            this.name = name;
        }

        boolean isFront() {
            return this == FRONT_LEFT || this == FRONT_RIGHT;
        }

        boolean isRight() {
            return this == BACK_RIGHT || this == FRONT_RIGHT;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    /** Where it shoots without a gunner. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<Part> PART = EnumProperty.create("part", Part.class);
    private static final VoxelShape SHAPE = box(0, 0, 0, 16, 10, 16);

    public MortarBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, Part.NONE).setValue(LIT, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART, LIT);
    }

    /** The back left block of the mortar this one is part of. A loose one is its own. */
    static BlockPos corner(BlockState state, BlockPos pos) {
        Direction front = state.getValue(FACING);
        Part part = state.getValue(PART);
        BlockPos back = part.isFront() ? pos.relative(front, -1) : pos;
        return part.isRight() ? back.relative(front.getCounterClockWise()) : back;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    /** Left and right change places, so a mirrored one has to join anew. */
    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING))).setValue(PART, mirror == Mirror.NONE ? state.getValue(PART) : Part.NONE);
    }

    /** Only underneath, and to the blocks it is joined to. */
    /** All four blocks of a whole one, which join anew at once. */
    @Override
    public boolean turn(Level level, BlockPos pos, BlockState state, Direction clicked) {
        Direction facing = state.getValue(FACING);
        BlockPos corner = corner(state, pos), right = corner.relative(facing.getClockWise());
        List<BlockPos> blocks = state.getValue(PART) == Part.NONE ? List.of(pos) : List.of(corner, right, corner.relative(facing), right.relative(facing));
        for (BlockPos at : blocks) {
            BlockState there = level.getBlockState(at);
            if (there.is(this) && there.getValue(FACING) == facing) level.setBlockAndUpdate(at, there.setValue(FACING, facing.getClockWise()).setValue(PART, Part.NONE));
        }
        return true;
    }

    @Override
    public boolean hasArcanaPort(BlockState state, Direction side) {
        if (side.getAxis().isVertical()) return side == Direction.DOWN;
        Part part = state.getValue(PART);
        if (part == Part.NONE) return false;
        Direction front = state.getValue(FACING);
        return side == (part.isFront() ? front.getOpposite() : front) || side == (part.isRight() ? front.getCounterClockWise() : front.getClockWise());
    }

    @Override
    public boolean carriesArcana() {
        return true;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return WeaponContent.mortarEntity(pos, state);
    }
}
