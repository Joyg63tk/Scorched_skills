package net.scorchedskills.defense;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.scorchedskills.machine.ArcanaPort;
import net.scorchedskills.machine.DeviceBlockEntity;
import net.scorchedskills.machine.Turnable;
import org.jetbrains.annotations.Nullable;

/** A tracking head on a mount, on any side of a block. It shoots down rockets, grenades and fireballs. */
public class InterceptorBlock extends BaseEntityBlock implements ArcanaPort, Turnable {
    public static final MapCodec<InterceptorBlock> CODEC = simpleCodec(InterceptorBlock::new);
    /** Away from what it is mounted on. */
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    /** While it has power. */
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    private static final VoxelShape[] SHAPES = {
            mounted(Direction.Axis.Y, box(1, 11, 1, 15, 16, 15), box(4, 2, 4, 12, 11, 12)), mounted(Direction.Axis.Y, box(1, 0, 1, 15, 5, 15), box(4, 5, 4, 12, 14, 12)),
            mounted(Direction.Axis.Z, box(1, 1, 11, 15, 15, 16), box(4, 4, 2, 12, 12, 11)), mounted(Direction.Axis.Z, box(1, 1, 0, 15, 15, 5), box(4, 4, 5, 12, 12, 14)),
            mounted(Direction.Axis.X, box(11, 1, 1, 16, 15, 15), box(2, 4, 4, 11, 12, 12)), mounted(Direction.Axis.X, box(0, 1, 1, 5, 15, 15), box(5, 4, 4, 14, 12, 12))};

    private static VoxelShape mounted(Direction.Axis axis, VoxelShape base, VoxelShape head) {
        return Shapes.or(base, head, ArcanaPort.portsAround(axis));
    }

    public InterceptorBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP).setValue(LIT, false));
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
        return SHAPES[state.getValue(FACING).get3DDataValue()];
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace());
    }

    /** It leaves the shots of whoever placed it alone. */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (placer instanceof Player player && level.getBlockEntity(pos) instanceof InterceptorBlockEntity interceptor) interceptor.setOwner(player.getUUID());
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
        return level.setBlockAndUpdate(pos, state.setValue(FACING, Turnable.turned(state.getValue(FACING), clicked)));
    }

    @Override
    public boolean hasArcanaPort(BlockState state, Direction side) {
        return side != state.getValue(FACING);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return DefenseContent.interceptorEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, DefenseContent.INTERCEPTOR_ENTITY.get(), (l, pos, s, interceptor) -> interceptor.tick(l));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return DeviceBlockEntity.read(level, pos, player);
    }
}
