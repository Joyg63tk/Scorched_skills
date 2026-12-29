package net.scorchedskills.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.scorchedskills.material.MagitekContent;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiConsumer;

/**
 * The frame that makes a rig out of an Arcana Extractor: 3x3x3 blocks with the Extractor in the middle. The places in
 * front of it and behind it stay free, for its claw and for a shaft or pipe. Places are counted from 0 to 2 as if the
 * Extractor faced north, which is the way its models face.
 */
public final class RigShape {
    /** Blocks in the frame. */
    public static final int BLOCKS = 24;

    private RigShape() {}

    /** Whether the frame has a block here. */
    static boolean isPart(int x, int y, int z) {
        return x != 1 || y != 1;
    }

    /** Beside the Extractor, touching it. */
    static boolean isSide(int x, int y, int z) {
        return z == 1 && (x == 1) != (y == 1);
    }

    public static Block blockAt(int x, int y, int z) {
        return isSide(x, y, z) ? MagitekContent.SOUL_IRON_GRATE.get() : MagitekContent.SOUL_IRON_CASING.get();
    }

    /** Turns an offset as seen from an Extractor that faces north into the real one. Block models turn the same way. */
    static Vec3i turn(Direction facing, Vec3i v) {
        int x = v.getX(), y = v.getY(), z = v.getZ();
        return switch (facing) {
            case NORTH -> v;
            case SOUTH -> new Vec3i(-x, y, -z);
            case EAST -> new Vec3i(-z, y, x);
            case WEST -> new Vec3i(z, y, -x);
            case DOWN -> new Vec3i(x, z, -y);
            case UP -> new Vec3i(x, -z, y);
        };
    }

    static Vec3i turnBack(Direction facing, Vec3i v) {
        return turn(switch (facing) {
            case EAST -> Direction.WEST;
            case WEST -> Direction.EAST;
            case DOWN -> Direction.UP;
            case UP -> Direction.DOWN;
            default -> facing;
        }, v);
    }

    /** Goes through every place in the frame, with the part that stands there once it is complete. */
    public static void forEach(BlockPos middle, Direction facing, BiConsumer<BlockPos, BlockState> action) {
        for (int z = 0; z < 3; z++) {
            for (int y = 0; y < 3; y++) {
                for (int x = 0; x < 3; x++) {
                    if (isPart(x, y, z)) action.accept(middle.offset(turn(facing, new Vec3i(x - 1, y - 1, z - 1))), MachineContent.RIG_PART.get().at(facing, x, y, z));
                }
            }
        }
    }

    static boolean isLoaded(Level level, BlockPos middle) {
        return level.isLoaded(middle.offset(-1, 0, -1)) && level.isLoaded(middle.offset(1, 0, -1))
                && level.isLoaded(middle.offset(-1, 0, 1)) && level.isLoaded(middle.offset(1, 0, 1));
    }

    /** The blocks still to be placed, and how many of each. */
    public static Map<Block, Integer> missing(Level level, BlockPos middle, Direction facing) {
        Map<Block, Integer> missing = new LinkedHashMap<>();
        forEach(middle, facing, (pos, part) -> {
            Block wanted = RigPartBlock.original(part);
            if (!level.getBlockState(pos).is(wanted)) missing.merge(wanted, 1, Integer::sum);
        });
        return missing;
    }

    /** Whether every part is still where it was put. */
    static boolean isWhole(Level level, BlockPos middle, Direction facing) {
        boolean[] whole = {true};
        forEach(middle, facing, (pos, part) -> whole[0] &= RigPartBlock.samePlace(level.getBlockState(pos), part));
        return whole[0];
    }

    static void join(Level level, BlockPos middle, Direction facing) {
        forEach(middle, facing, level::setBlockAndUpdate);
    }

    /** Turns the parts that are left back into the blocks they were, also if the Extractor was turned since. */
    static void comeApart(Level level, BlockPos middle) {
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-1, -1, -1), middle.offset(1, 1, 1))) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof RigPartBlock && RigPartBlock.middle(state, pos).equals(middle)) {
                level.setBlockAndUpdate(pos, RigPartBlock.original(state).defaultBlockState());
            }
        }
    }

    /** Whether this is an Extractor in a complete frame. */
    static boolean isRig(BlockState state) {
        return state.hasProperty(Extractor.FORMED) && state.getValue(Extractor.FORMED);
    }

    static Direction facing(BlockState extractor) {
        return extractor.getValue(BlockStateProperties.FACING);
    }
}
