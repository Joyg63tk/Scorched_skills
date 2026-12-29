package net.scorchedskills.machine;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.scorchedskills.arcana.ArcanaParticles;

/** Carries live Arcana from Soul Cores to machines. It holds none itself: machines look for cores along it. */
public class ArcanaPipeBlock extends PipeBlock implements ArcanaPort {
    public static final MapCodec<ArcanaPipeBlock> CODEC = simpleCodec(ArcanaPipeBlock::new);
    /** On while a working Soul Core powers it. ArcanaGlow sets this. */
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    /** Half the thickness of a pipe, in blocks. */
    private static final float HALF_WIDTH = 3f / 16f;

    public ArcanaPipeBlock(Properties properties) {
        super(HALF_WIDTH, properties);
        BlockState state = stateDefinition.any().setValue(LIT, false);
        for (Direction d : Direction.values()) state = state.setValue(PROPERTY_BY_DIRECTION.get(d), false);
        registerDefaultState(state);
    }

    @Override
    protected MapCodec<? extends PipeBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, EAST, SOUTH, WEST, UP, DOWN, LIT);
    }

    @Override
    public boolean hasArcanaPort(BlockState state, Direction side) {
        return true;
    }

    @Override
    public boolean carriesArcana() {
        return true;
    }

    private static boolean connects(BlockGetter level, BlockPos pos, Direction side) {
        BlockState other = level.getBlockState(pos.relative(side));
        return other.getBlock() instanceof ArcanaPort port && port.hasArcanaPort(other, side.getOpposite());
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState();
        for (Direction d : Direction.values()) {
            state = state.setValue(PROPERTY_BY_DIRECTION.get(d), connects(context.getLevel(), context.getClickedPos(), d));
        }
        return state;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        ArcanaGlow.check(level, pos);
        return state.setValue(PROPERTY_BY_DIRECTION.get(side), connects(level, pos, side));
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!oldState.is(this)) ArcanaGlow.check(level, pos);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        BlockState rotated = state;
        for (Direction d : Direction.values()) {
            rotated = rotated.setValue(PROPERTY_BY_DIRECTION.get(rotation.rotate(d)), state.getValue(PROPERTY_BY_DIRECTION.get(d)));
        }
        return rotated;
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        BlockState mirrored = state;
        for (Direction d : Direction.values()) {
            mirrored = mirrored.setValue(PROPERTY_BY_DIRECTION.get(mirror.mirror(d)), state.getValue(PROPERTY_BY_DIRECTION.get(d)));
        }
        return mirrored;
    }

    /** Motes that drift along one of its arms. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        Direction d = Direction.getRandom(random);
        if (!state.getValue(LIT) || !state.getValue(PROPERTY_BY_DIRECTION.get(d))) return;
        double along = random.nextDouble() * 0.5;
        ArcanaParticles.mote(level, pos.getX() + 0.5 + d.getStepX() * along + spread(random), pos.getY() + 0.5 + d.getStepY() * along + spread(random),
                pos.getZ() + 0.5 + d.getStepZ() * along + spread(random), d.getStepX() * 0.03, d.getStepY() * 0.03, d.getStepZ() * 0.03);
    }

    /** Enough to come out of the pipe on most sides. */
    private static double spread(RandomSource random) {
        return (random.nextDouble() - 0.5) * 0.6;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }
}
