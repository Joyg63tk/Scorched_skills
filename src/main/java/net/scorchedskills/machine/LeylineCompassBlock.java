package net.scorchedskills.machine;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.scorchedskills.arcana.ArcanaParticles;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;

/** Its needle points to the nearest full leyline. The sides toward it give a redstone signal, which can steer a vehicle. */
public class LeylineCompassBlock extends BaseEntityBlock {
    public static final MapCodec<LeylineCompassBlock> CODEC = simpleCodec(LeylineCompassBlock::new);
    /** The way the dial looks: up on a floor, out from a wall. */
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    private static final int HEIGHT = 12;
    private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Map.of(
            Direction.UP, box(0, 0, 0, 16, HEIGHT, 16), Direction.DOWN, box(0, 16 - HEIGHT, 0, 16, 16, 16),
            Direction.SOUTH, box(0, 0, 0, 16, 16, HEIGHT), Direction.NORTH, box(0, 0, 16 - HEIGHT, 16, 16, 16),
            Direction.EAST, box(0, 0, 0, HEIGHT, 16, 16), Direction.WEST, box(16 - HEIGHT, 0, 0, 16, 16, 16)));

    public LeylineCompassBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return rotate(state, mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return MachineContent.compassEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, MachineContent.LEYLINE_COMPASS_ENTITY.get(),
                level.isClientSide ? (l, pos, s, compass) -> compass.clientTick() : (l, pos, s, compass) -> compass.serverTick());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!MachineContent.readsByHand(player)) return InteractionResult.PASS;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof LeylineCompassBlockEntity compass) player.displayClientMessage(compass.report(), true);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Motes that rise from the dial while it points somewhere. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!(level.getBlockEntity(pos) instanceof LeylineCompassBlockEntity compass) || compass.target() == null || random.nextInt(3) != 0) return;
        Vec3 out = Vec3.atLowerCornerOf(state.getValue(FACING).getNormal());
        Vec3 from = Vec3.atCenterOf(pos).offsetRandom(random, 0.6f).add(out.scale(0.5));
        ArcanaParticles.mote(level, from.x, from.y, from.z, out.x * 0.02, out.y * 0.02, out.z * 0.02);
    }

    // Redstone

    @Override
    protected boolean isSignalSource(BlockState state) {
        return true;
    }

    /** The direction is the one from the block that asks to this one. */
    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return level.getBlockEntity(pos) instanceof LeylineCompassBlockEntity compass ? compass.signal(direction.getOpposite()) : 0;
    }

    @Override
    public boolean canConnectRedstone(BlockState state, BlockGetter level, BlockPos pos, @Nullable Direction direction) {
        return direction != null && direction.getAxis() != state.getValue(FACING).getAxis();
    }
}
