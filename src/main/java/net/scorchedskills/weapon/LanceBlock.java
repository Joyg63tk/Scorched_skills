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
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.scorchedskills.machine.ArcanaPort;
import net.scorchedskills.machine.Turnable;

/** Five of these in a row make an Arcana Lance: a breech, three coils and a muzzle. */
public class LanceBlock extends WeaponBlock implements Turnable {
    public static final MapCodec<LanceBlock> CODEC = simpleCodec(LanceBlock::new);

    /** In order, from the back. */
    public enum Part implements StringRepresentable {
        NONE("none"), BREECH("breech"), COIL_1("coil_1"), COIL_2("coil_2"), COIL_3("coil_3"), MUZZLE("muzzle");

        private final String name;

        Part(String name) {
            this.name = name;
        }

        /** The first is 1. */
        int place() {
            return ordinal();
        }

        static Part at(int place) {
            return values()[place];
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    /** Where it shoots. */
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final EnumProperty<Part> PART = EnumProperty.create("part", Part.class);
    private static final VoxelShape[] SHAPES = {box(1, 0, 1, 15, 16, 15), Shapes.or(box(1, 1, 0, 15, 15, 16), ArcanaPort.ports(Direction.DOWN)),
            Shapes.or(box(0, 1, 1, 16, 15, 15), ArcanaPort.ports(Direction.DOWN))};

    public LanceBlock(Properties properties) {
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

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING).getAxis()) {
            case Y -> SHAPES[0];
            case Z -> SHAPES[1];
            case X -> SHAPES[2];
        };
    }

    /** It shoots the way the player looks. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getNearestLookingDirection());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    /** A whole lance swaps its ends, the only way it can turn in place. */
    @Override
    public boolean turn(Level level, BlockPos pos, BlockState state, Direction clicked) {
        Direction facing = state.getValue(FACING);
        if (state.getValue(PART) == Part.NONE) return level.setBlockAndUpdate(pos, state.setValue(FACING, Turnable.turned(facing, clicked)));
        BlockPos breech = pos.relative(facing, Part.BREECH.place() - state.getValue(PART).place());
        for (int i = 0; i < LanceBlockEntity.LENGTH; i++) {
            BlockState there = level.getBlockState(breech.relative(facing, i));
            if (there.is(this) && there.getValue(FACING) == facing) {
                level.setBlockAndUpdate(breech.relative(facing, i), there.setValue(FACING, facing.getOpposite()).setValue(PART, Part.NONE));
            }
        }
        return true;
    }

    /** Only underneath, which is the back of one that stands upright, and to the blocks it is joined to. */
    @Override
    public boolean hasArcanaPort(BlockState state, Direction side) {
        Direction facing = state.getValue(FACING);
        Part part = state.getValue(PART);
        if (side == facing) return part != Part.NONE && part != Part.MUZZLE;
        if (side == facing.getOpposite() && part != Part.NONE && part != Part.BREECH) return true;
        return side == (facing.getAxis().isVertical() ? facing.getOpposite() : Direction.DOWN);
    }

    @Override
    public boolean carriesArcana() {
        return true;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return WeaponContent.lanceEntity(pos, state);
    }
}
