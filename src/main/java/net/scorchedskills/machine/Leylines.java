package net.scorchedskills.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** A leyline as a whole: every leyline block connected to one of them. Empty blocks still connect. */
public final class Leylines {
    private static final int MAX_BLOCKS = 128;
    /** Leylines follow the ground, so neighbors may be this much higher or lower. */
    static final int MAX_STEP = 3;

    private Leylines() {}

    /** The blocks of the leyline this block is part of, closest first. */
    private static List<LeylineBlockEntity> blocks(Level level, BlockPos start) {
        List<LeylineBlockEntity> found = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> open = new ArrayDeque<>();
        seen.add(start.immutable());
        open.add(start.immutable());
        while (!open.isEmpty() && found.size() < MAX_BLOCKS) {
            BlockPos at = open.poll();
            if (!level.isLoaded(at) || !(level.getBlockEntity(at) instanceof LeylineBlockEntity block)) continue;
            found.add(block);
            for (BlockPos next : BlockPos.betweenClosed(at.offset(-1, -MAX_STEP, -1), at.offset(1, MAX_STEP, 1))) {
                if (level.isLoaded(next) && level.getBlockState(next).getBlock() instanceof LeylineBlock && seen.add(next.immutable())) {
                    open.add(next.immutable());
                }
            }
        }
        return found;
    }

    /** What is left in the whole leyline, in mB. */
    public static int left(Level level, BlockPos start) {
        int sum = 0;
        for (LeylineBlockEntity block : blocks(level, start)) sum += block.left();
        return sum;
    }

    /** Takes liquid Arcana from the leyline, its far ends first, and returns how many mB there were. */
    public static int drain(Level level, BlockPos start, int mb) {
        int taken = 0;
        List<LeylineBlockEntity> blocks = blocks(level, start);
        for (int i = blocks.size() - 1; i >= 0 && taken < mb; i--) taken += blocks.get(i).take(mb - taken);
        return taken;
    }
}
