package net.scorchedskills.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.scorchedskills.core.SoulCoreBlockEntity;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** How one machine gets live Arcana: from the Soul Cores that touch it or that its pipes lead to. */
public final class ArcanaInput {
    private static final int LOOK_AGAIN_TICKS = 20;
    private static final int MAX_PIPES = 512;

    private List<BlockPos> cores = List.of();
    private long lookAgainAt = Long.MIN_VALUE;

    /** Takes up to this much from the connected cores, nearest first, and returns how much there was. */
    public float draw(Level level, BlockPos machine, float amount) {
        long now = level.getGameTime();
        // A clock that ran backwards means the time was changed.
        if (now >= lookAgainAt || lookAgainAt > now + LOOK_AGAIN_TICKS) {
            cores = findCores(level, machine);
            lookAgainAt = now + LOOK_AGAIN_TICKS;
        }
        float drawn = 0f;
        for (BlockPos pos : cores) {
            if (drawn >= amount) break;
            if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof SoulCoreBlockEntity core) drawn += core.draw(amount - drawn, false);
        }
        return drawn;
    }

    /** Every core this machine is connected to, nearest first. */
    public static List<BlockPos> findCores(Level level, BlockPos machine) {
        List<BlockPos> found = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> open = new ArrayDeque<>();
        seen.add(machine);
        open.add(machine);
        int pipes = 0;
        while (!open.isEmpty()) {
            BlockPos at = open.poll();
            BlockState state = level.getBlockState(at);
            for (Direction d : Direction.values()) {
                BlockPos next = at.relative(d);
                if (!(state.getBlock() instanceof ArcanaPort from) || !from.hasArcanaPort(state, d) || !level.isLoaded(next)) continue;
                BlockState there = level.getBlockState(next);
                if (!(there.getBlock() instanceof ArcanaPort to) || !to.hasArcanaPort(there, d.getOpposite()) || !seen.add(next)) continue;
                if (level.getBlockEntity(next) instanceof SoulCoreBlockEntity) found.add(next);
                else if (there.getBlock() instanceof ArcanaPipeBlock && pipes++ < MAX_PIPES) open.add(next);
            }
        }
        return found;
    }
}
