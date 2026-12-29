package net.scorchedskills.fuel;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.scorchedskills.machine.ArcanaGlow;
import net.scorchedskills.machine.ArcanaPort;

import java.util.List;

/**
 * A block of a complete Arcanojet Refinery other than its middle. Its place in the Refinery says what it was before
 * and where the middle is, so it needs no memory of its own.
 */
public class RefineryPartBlock extends Block implements ArcanaPort {
    public static final MapCodec<RefineryPartBlock> CODEC = simpleCodec(RefineryPartBlock::new);
    public static final IntegerProperty X = IntegerProperty.create("x", 0, RefineryShape.WIDTH - 1),
            Y = IntegerProperty.create("y", 0, RefineryShape.HEIGHT - 1), Z = IntegerProperty.create("z", 0, RefineryShape.WIDTH - 1);
    /** While a working Soul Core powers the bottom layer. */
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    private static final VoxelShape TANK = box(1.5, 0, 1.5, 14.5, 16, 14.5), PIPES = box(4, 0, 4, 12, 16, 12), COLUMN = box(0, 0, 0, 16, 16, 16),
            TOP = box(0, 0, 0, 16, 6, 16), DOME = box(1, 0, 1, 15, 16, 15);

    public RefineryPartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(X, 0).setValue(Y, 0).setValue(Z, 0).setValue(LIT, false));
    }

    BlockState at(int x, int y, int z) {
        return defaultBlockState().setValue(X, x).setValue(Y, y).setValue(Z, z);
    }

    /** Where the Refinery block is, seen from one of its parts. */
    public static BlockPos middle(BlockState part, BlockPos pos) {
        return pos.offset(1 - part.getValue(X), -part.getValue(Y), 1 - part.getValue(Z));
    }

    /** The block it was before. */
    public static Block original(BlockState part) {
        return RefineryShape.blockAt(part.getValue(X), part.getValue(Y), part.getValue(Z));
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
        builder.add(X, Y, Z, LIT);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        boolean column = state.getValue(X) == 1 && state.getValue(Z) == 1, corner = state.getValue(X) != 1 && state.getValue(Z) != 1;
        return switch (state.getValue(Y)) {
            case 0 -> COLUMN;
            case 3 -> column ? DOME : TOP;
            default -> column ? COLUMN : corner ? TANK : PIPES;
        };
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        int x = state.getValue(X), z = state.getValue(Z);
        return switch (rotation) {
            case NONE -> state;
            case CLOCKWISE_90 -> state.setValue(X, 2 - z).setValue(Z, x);
            case CLOCKWISE_180 -> state.setValue(X, 2 - x).setValue(Z, 2 - z);
            case COUNTERCLOCKWISE_90 -> state.setValue(X, z).setValue(Z, 2 - x);
        };
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return switch (mirror) {
            case NONE -> state;
            case LEFT_RIGHT -> state.setValue(Z, 2 - state.getValue(Z));
            case FRONT_BACK -> state.setValue(X, 2 - state.getValue(X));
        };
    }

    @Override
    public boolean hasArcanaPort(BlockState state, Direction side) {
        return RefineryShape.takesArcana(state.getValue(Y), side);
    }

    /** From the pipes at its bottom layer to the middle. */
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
        // The rest of the Refinery may still be on its way, so look a tick later.
        level.scheduleTick(pos, this, 1);
        return state;
    }

    /** Without its Refinery it is an ordinary block again. */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        BlockPos middle = middle(state, pos);
        if (!level.isLoaded(middle)) return;
        BlockState there = level.getBlockState(middle);
        if (!(there.getBlock() instanceof RefineryBlock) || !there.getValue(RefineryBlock.FORMED)) level.setBlockAndUpdate(pos, original(state).defaultBlockState());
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
        return FuelMachineBlockEntity.useBucket(stack, level, middle(state, pos), player, hand);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return FuelMachineBlockEntity.read(level, middle(state, pos), player);
    }
}
