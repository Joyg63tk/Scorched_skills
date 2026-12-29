package net.scorchedskills.weapon;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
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
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.scorchedskills.machine.ArcanaPort;
import net.scorchedskills.machine.DeviceBlockEntity;
import net.scorchedskills.machine.Turnable;

/** A seat with a sight and two grips. Whoever sits on it aims and fires the weapons nearby. */
public class FireControlBlock extends BaseEntityBlock implements ArcanaPort, Turnable {
    public static final MapCodec<FireControlBlock> CODEC = simpleCodec(FireControlBlock::new);
    /** Where the gunner looks at first. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** While it has power. */
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    /** The seat, and the sight in front of it, by the way it faces: south, west, north, east. */
    private static final VoxelShape[] SHAPES = {station(box(1, 0, 1, 15, 8, 15), box(4, 8, 12, 12, 15, 16)), station(box(1, 0, 1, 15, 8, 15), box(0, 8, 4, 4, 15, 12)),
            station(box(1, 0, 1, 15, 8, 15), box(4, 8, 0, 12, 15, 4)), station(box(1, 0, 1, 15, 8, 15), box(12, 8, 4, 16, 15, 12))};

    private static VoxelShape station(VoxelShape seat, VoxelShape sight) {
        return Shapes.or(seat, sight, ArcanaPort.portsAround(Direction.Axis.Y));
    }

    public FireControlBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(FACING).get2DDataValue()];
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    @Override
    public boolean turn(Level level, BlockPos pos, BlockState state, Direction clicked) {
        return level.setBlockAndUpdate(pos, state.setValue(FACING, state.getValue(FACING).getClockWise()));
    }

    @Override
    public boolean hasArcanaPort(BlockState state, Direction side) {
        return side != Direction.UP;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, WeaponContent.FIRE_CONTROL_ENTITY.get(), (l, pos, s, station) -> station.tick(l));
    }

    /** With an empty hand, so that wrenches and blocks keep their own use. Sneaking reads it instead. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player.isSecondaryUseActive()) return DeviceBlockEntity.read(level, pos, player);
        if (!player.getMainHandItem().isEmpty() || player.isPassenger()) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        return level.getBlockEntity(pos) instanceof FireControlBlockEntity station && station.sit(player) ? InteractionResult.SUCCESS : InteractionResult.FAIL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return WeaponContent.fireControlEntity(pos, state);
    }
}
