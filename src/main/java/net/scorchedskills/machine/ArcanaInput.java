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
import java.util.function.Predicate;

/** How one machine gets live Arcana: from the Soul Cores that touch it or that its pipes lead to. */
public final class ArcanaInput {
    private static final int LOOK_AGAIN_TICKS = 20;
    private static final int MAX_PIPES = 512;

    /** A share this close to all counts as all, to allow for rounding. */
    private static final float ENOUGH = 0.99f;

    private final PowerPriority priority;
    private List<BlockPos> cores = List.of();
    private long lookAgainAt = Long.MIN_VALUE;

    public ArcanaInput() {
        this(PowerPriority.MACHINES);
    }

    public ArcanaInput(PowerPriority priority) {
        this.priority = priority;
    }

    /**
     * Takes up to this much from the connected cores, nearest first, to run the machine for this many ticks. Returns
     * how much they had to give.
     */
    public float draw(Level level, BlockPos machine, float amount, int ticks) {
        float drawn = 0f;
        for (SoulCoreBlockEntity core : cores(level, machine)) {
            if (drawn >= amount) break;
            drawn += core.supply(machine, amount - drawn, ticks, priority, false);
        }
        return drawn;
    }

    /** Takes this much from the working cores that pass, or nothing at all if together they can give less. */
    public boolean drawAll(Level level, BlockPos machine, float amount, int ticks, Predicate<SoulCoreBlockEntity> from) {
        List<SoulCoreBlockEntity> usable = usable(level, machine, from);
        if (!isEnough(usable, machine, amount, ticks)) return false;
        float drawn = 0f;
        for (SoulCoreBlockEntity core : usable) {
            if (drawn >= amount) break;
            drawn += core.supply(machine, amount - drawn, ticks, priority, false);
        }
        return true;
    }

    /** Whether the working cores could give this much, without taking it. */
    public boolean canDraw(Level level, BlockPos machine, float amount, int ticks) {
        return isEnough(usable(level, machine, core -> true), machine, amount, ticks);
    }

    private List<SoulCoreBlockEntity> usable(Level level, BlockPos machine, Predicate<SoulCoreBlockEntity> from) {
        List<SoulCoreBlockEntity> usable = new ArrayList<>();
        for (SoulCoreBlockEntity core : cores(level, machine)) if (core.isWorking() && from.test(core)) usable.add(core);
        return usable;
    }

    private boolean isEnough(List<SoulCoreBlockEntity> usable, BlockPos machine, float amount, int ticks) {
        float there = 0f;
        for (SoulCoreBlockEntity core : usable) there += core.supply(machine, amount, ticks, priority, true);
        return !usable.isEmpty() && there >= amount * ENOUGH;
    }

    private List<SoulCoreBlockEntity> cores(Level level, BlockPos machine) {
        long now = level.getGameTime();
        // A clock that ran backwards means the time was changed.
        if (now >= lookAgainAt || lookAgainAt > now + LOOK_AGAIN_TICKS) {
            cores = findCores(level, machine);
            lookAgainAt = now + LOOK_AGAIN_TICKS;
        }
        List<SoulCoreBlockEntity> found = new ArrayList<>();
        for (BlockPos pos : cores) {
            if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof SoulCoreBlockEntity core) found.add(core);
        }
        return found;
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
                else if ((to.carriesArcana() || from.sharesArcana(state, d) && to.sharesArcana(there, d.getOpposite())) && pipes++ < MAX_PIPES) open.add(next);
            }
        }
        return found;
    }
}
