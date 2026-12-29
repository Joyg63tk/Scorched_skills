package net.scorchedskills.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.core.SoulCoreBlockEntity;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Lights the pipes, and anything else that carries live Arcana, while a working Soul Core powers them. A change next to
 * a pipe asks for a look at everything connected to it, so a network where nothing changes costs nothing.
 */
@EventBusSubscriber(modid = ScorchedSkills.MODID)
public final class ArcanaGlow {
    /** Pipes looked at in one go. */
    private static final int MAX_PIPES = 2048;

    /** Where to look at the end of this tick. Only the server thread touches it. */
    private static final Map<ServerLevel, Set<BlockPos>> PENDING = new HashMap<>();

    private ArcanaGlow() {}

    /** Call when a block that carries Arcana is placed, and when something next to it changes. */
    public static void check(LevelAccessor level, BlockPos pos) {
        if (level instanceof ServerLevel s) PENDING.computeIfAbsent(s, l -> new HashSet<>()).add(pos.immutable());
    }

    @SubscribeEvent
    public static void onTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        Set<BlockPos> pending = PENDING.remove(level);
        if (pending == null) return;
        Set<BlockPos> seen = new HashSet<>();
        for (BlockPos pos : pending) {
            if (level.isLoaded(pos) && carries(level.getBlockState(pos)) && seen.add(pos)) light(level, pos, seen);
        }
    }

    @SubscribeEvent
    public static void onUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) PENDING.remove(level);
    }

    private static boolean carries(BlockState state) {
        return state.getBlock() instanceof ArcanaPort port && port.carriesArcana();
    }

    /** Turns everything connected to this pipe on or off together. */
    private static void light(ServerLevel level, BlockPos start, Set<BlockPos> seen) {
        List<BlockPos> run = new ArrayList<>();
        ArrayDeque<BlockPos> open = new ArrayDeque<>();
        open.add(start);
        boolean powered = false;
        while (!open.isEmpty()) {
            BlockPos at = open.poll();
            run.add(at);
            BlockState state = level.getBlockState(at);
            ArcanaPort from = (ArcanaPort) state.getBlock();
            for (Direction d : Direction.values()) {
                BlockPos next = at.relative(d);
                if (!from.hasArcanaPort(state, d) || !level.isLoaded(next)) continue;
                BlockState there = level.getBlockState(next);
                if (!(there.getBlock() instanceof ArcanaPort to) || !to.hasArcanaPort(there, d.getOpposite())) continue;
                if (to.carriesArcana()) {
                    if (run.size() + open.size() < MAX_PIPES && seen.add(next)) open.add(next);
                } else if (level.getBlockEntity(next) instanceof SoulCoreBlockEntity && there.getValue(BlockStateProperties.LIT)) {
                    powered = true;
                }
            }
        }
        for (BlockPos pos : run) {
            BlockState state = level.getBlockState(pos);
            // Neighbors do not care, so only clients hear of it.
            if (state.getValue(BlockStateProperties.LIT) != powered) {
                level.setBlock(pos, state.setValue(BlockStateProperties.LIT, powered), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
    }
}
