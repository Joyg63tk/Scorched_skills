package net.scorchedskills.fuel;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.scorchedskills.material.MagitekContent;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiConsumer;

/**
 * The blocks that make up an Arcanojet Refinery: 3x3, 4 high, with the Refinery block itself in the middle of the
 * bottom layer. It looks the same from all four sides.
 */
public final class RefineryShape {
    public static final int WIDTH = 3, HEIGHT = 4;

    private RefineryShape() {}

    static boolean isMiddle(int x, int y, int z) {
        return x == 1 && y == 0 && z == 1;
    }

    /** What belongs in a place other than the middle of the bottom layer, counted from the lowest north-west corner. */
    public static Block blockAt(int x, int y, int z) {
        boolean column = x == 1 && z == 1, corner = x != 1 && z != 1;
        if (y == 0) return MagitekContent.SOUL_IRON_CASING.get();
        if (y == HEIGHT - 1) return column || corner ? MagitekContent.SOUL_IRON_CASING.get() : MagitekContent.SOUL_IRON_GRATE.get();
        return column ? MagitekContent.CONDUIT_PLATE.get() : corner ? MagitekContent.ARCANA_GLASS.get() : MagitekContent.SOUL_IRON_GRATE.get();
    }

    /** Goes through every place around the middle, with the part that stands there once it is complete. */
    public static void forEach(BlockPos middle, BiConsumer<BlockPos, BlockState> action) {
        for (int y = 0; y < HEIGHT; y++) {
            for (int x = 0; x < WIDTH; x++) {
                for (int z = 0; z < WIDTH; z++) {
                    if (!isMiddle(x, y, z)) action.accept(middle.offset(x - 1, y, z - 1), FuelContent.REFINERY_PART.get().at(x, y, z));
                }
            }
        }
    }

    static boolean isLoaded(Level level, BlockPos middle) {
        return level.isLoaded(middle.offset(-1, 0, -1)) && level.isLoaded(middle.offset(1, 0, -1))
                && level.isLoaded(middle.offset(-1, 0, 1)) && level.isLoaded(middle.offset(1, 0, 1));
    }

    /** The blocks still to be placed, and how many of each. */
    public static Map<Block, Integer> missing(Level level, BlockPos middle) {
        Map<Block, Integer> missing = new LinkedHashMap<>();
        forEach(middle, (pos, part) -> {
            Block wanted = RefineryPartBlock.original(part);
            if (!level.getBlockState(pos).is(wanted)) missing.merge(wanted, 1, Integer::sum);
        });
        return missing;
    }

    /** Whether every part is still where it was put. */
    static boolean isWhole(Level level, BlockPos middle) {
        boolean[] whole = {true};
        forEach(middle, (pos, part) -> whole[0] &= RefineryPartBlock.samePlace(level.getBlockState(pos), part));
        return whole[0];
    }

    static void join(Level level, BlockPos middle) {
        forEach(middle, (pos, part) -> level.setBlockAndUpdate(pos, part));
        level.invalidateCapabilities(middle);
    }

    /** Turns the parts that are left back into the blocks they were. */
    static void comeApart(Level level, BlockPos middle) {
        forEach(middle, (pos, part) -> {
            if (RefineryPartBlock.samePlace(level.getBlockState(pos), part)) level.setBlockAndUpdate(pos, RefineryPartBlock.original(part).defaultBlockState());
        });
        level.invalidateCapabilities(middle);
    }

    /** Whether a redstone signal reaches its bottom layer. */
    static boolean hasSignal(Level level, BlockPos middle) {
        for (BlockPos pos : bottom(middle)) if (level.hasNeighborSignal(pos)) return true;
        return false;
    }

    static Iterable<BlockPos> bottom(BlockPos middle) {
        return BlockPos.betweenClosed(middle.offset(-1, 0, -1), middle.offset(1, 0, 1));
    }

    /** Live Arcana and signals only come in at the bottom. */
    static boolean takesArcana(int y, Direction side) {
        return y == 0 && side != Direction.UP;
    }
}
