package net.scorchedskills.machine;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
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
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.scorchedskills.material.MagitekContent;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Half of a pylon that widens a Soul Collector's reach. Four stand around it, at the corners of a 5x5 area. A Soul
 * Iron Casing with a Soul Iron Lamp on top turns into one once all four are there. Its state says which corner it is
 * at, so it needs no memory of its own.
 */
public class PylonBlock extends Block {
    public static final MapCodec<PylonBlock> CODEC = simpleCodec(PylonBlock::new);
    /** Whether the pylon is to the east, and to the south, of its Collector. */
    public static final BooleanProperty EAST = BlockStateProperties.EAST, SOUTH = BlockStateProperties.SOUTH;
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
    /** From the Collector, along both sides. */
    public static final int DISTANCE = 2;
    private static final VoxelShape LOWER = box(3, 0, 3, 13, 16, 13), UPPER = box(4, 0, 4, 12, 16, 12);

    public PylonBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(EAST, false).setValue(SOUTH, false).setValue(HALF, DoubleBlockHalf.LOWER));
    }

    /** Every place around a Collector that belongs to a pylon, with the half that stands there once all are complete. */
    public static Map<BlockPos, BlockState> around(BlockPos collector) {
        Map<BlockPos, BlockState> places = new LinkedHashMap<>();
        for (DoubleBlockHalf half : DoubleBlockHalf.values()) {
            for (boolean east : new boolean[]{false, true}) {
                for (boolean south : new boolean[]{false, true}) {
                    BlockState state = MachineContent.PYLON.get().defaultBlockState().setValue(EAST, east).setValue(SOUTH, south).setValue(HALF, half);
                    places.put(collector.offset(offset(state)), state);
                }
            }
        }
        return places;
    }

    /** What to build around a Collector. */
    public static Map<BlockPos, Block> plan(BlockPos collector) {
        Map<BlockPos, Block> plan = new LinkedHashMap<>();
        around(collector).forEach((pos, state) -> plan.put(pos, original(state)));
        return plan;
    }

    private static Vec3i offset(BlockState state) {
        return new Vec3i(state.getValue(EAST) ? DISTANCE : -DISTANCE, state.getValue(HALF) == DoubleBlockHalf.UPPER ? 1 : 0, state.getValue(SOUTH) ? DISTANCE : -DISTANCE);
    }

    public static BlockPos collector(BlockState state, BlockPos pos) {
        return pos.subtract(offset(state));
    }

    /** The block it was before. */
    public static Block original(BlockState state) {
        return state.getValue(HALF) == DoubleBlockHalf.UPPER ? MagitekContent.SOUL_IRON_LAMP.get() : MagitekContent.SOUL_IRON_CASING.get();
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(EAST, SOUTH, HALF);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(HALF) == DoubleBlockHalf.UPPER ? UPPER : LOWER;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return toward(state, new BlockPos(offset(state)).rotate(rotation));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        Vec3i at = offset(state);
        return switch (mirror) {
            case NONE -> state;
            case LEFT_RIGHT -> toward(state, new Vec3i(at.getX(), 0, -at.getZ()));
            case FRONT_BACK -> toward(state, new Vec3i(-at.getX(), 0, at.getZ()));
        };
    }

    private static BlockState toward(BlockState state, Vec3i offset) {
        return state.setValue(EAST, offset.getX() > 0).setValue(SOUTH, offset.getZ() > 0);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        // The other blocks may still be on their way, so look a tick later.
        level.scheduleTick(pos, this, 1);
        return state;
    }

    /** Without its Collector it is an ordinary block again. */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        BlockPos collector = collector(state, pos);
        if (!level.isLoaded(collector)) return;
        BlockState there = level.getBlockState(collector);
        if (!(there.getBlock() instanceof SoulCollectorBlock) || !there.getValue(SoulCollectorBlock.FORMED)) restore(level, pos, state);
    }

    static void restore(Level level, BlockPos pos, BlockState state) {
        level.setBlockAndUpdate(pos, original(state).defaultBlockState());
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        return List.of(new ItemStack(original(state)));
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return new ItemStack(original(state));
    }
}
