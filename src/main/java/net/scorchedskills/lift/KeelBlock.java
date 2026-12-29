package net.scorchedskills.lift;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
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
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.scorchedskills.arcana.ArcanaParticles;
import net.scorchedskills.machine.ArcanaGlow;
import net.scorchedskills.machine.ArcanaPort;
import net.scorchedskills.machine.Turnable;

/**
 * Three or more of these in a row make a Lift Keel, which brings a vehicle to the height that a redstone signal sets. Live
 * Arcana passes through all of them.
 */
public class KeelBlock extends BaseEntityBlock implements ArcanaPort, Turnable {
    public static final MapCodec<KeelBlock> CODEC = simpleCodec(KeelBlock::new);

    public enum Part implements StringRepresentable {
        NONE("none"), FRONT("front"), MIDDLE("middle"), BACK("back");

        private final String name;

        Part(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    /** Blocks in the shortest keel. */
    public static final int MIN_LENGTH = 3;
    /** Where the front is. The block there does the work for all of them. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<Part> PART = EnumProperty.create("part", Part.class);
    /** While a working Soul Core is connected. */
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    /** With the ports for pipes at its sides. */
    private static final VoxelShape ALONG_X = Shapes.or(box(0, 2, 2, 16, 16, 14), box(4.5, 4.5, 0, 11.5, 15.6, 16)),
            ALONG_Z = Shapes.or(box(2, 2, 0, 14, 16, 16), box(0, 4.5, 4.5, 16, 15.6, 11.5));

    public KeelBlock(Properties properties) {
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
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(FACING).getAxis() == Direction.Axis.X ? ALONG_X : ALONG_Z;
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
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    /** Only this block, since a whole keel could not turn in place. It joins the row it then lies in, and leaves the one it was in. */
    @Override
    public boolean turn(Level level, BlockPos pos, BlockState state, Direction clicked) {
        level.setBlockAndUpdate(pos, state.setValue(FACING, state.getValue(FACING).getClockWise()).setValue(PART, Part.NONE));
        ArcanaGlow.check(level, pos);
        return true;
    }

    @Override
    public boolean hasArcanaPort(BlockState state, Direction side) {
        return true;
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
        return LiftContent.keelEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, LiftContent.KEEL_ENTITY.get(), (l, pos, s, keel) -> keel.tick(l));
    }

    /** Blocks from the front of a keel to its back, both included. */
    public static int length(BlockGetter level, BlockPos front, BlockState frontState) {
        Direction back = frontState.getValue(FACING).getOpposite();
        for (int i = 1; i < KeelBlockEntity.MAX_LENGTH; i++) {
            BlockState state = level.getBlockState(front.relative(back, i));
            if (!(state.getBlock() instanceof KeelBlock) || state.getValue(PART) == Part.FRONT) return i;
            if (state.getValue(PART) == Part.BACK) return i + 1;
        }
        return KeelBlockEntity.MAX_LENGTH;
    }

    /** Motes that fall from the coil. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT) || state.getValue(PART) != Part.MIDDLE) return;
        ArcanaParticles.mote(level, pos.getX() + random.nextDouble(), pos.getY() + 0.15, pos.getZ() + random.nextDouble(), 0, -0.04, 0);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return LiftBlockEntity.read(level, pos, player);
    }
}
