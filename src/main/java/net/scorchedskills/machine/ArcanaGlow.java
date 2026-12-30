package net.scorchedskills.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.core.Vehicles;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Lights Conduit Plates and the parts of machines while there is Source for them. They are looked at when something next
 * to them changes, when a Soul Core starts or stops, and when a machine finds or loses its Source. In between they cost nothing.
 */
@EventBusSubscriber(modid = ScorchedSkills.MODID)
public final class ArcanaGlow {
    /** How far a core on a vehicle lights things on it. */
    private static final int VEHICLE_REACH = 64;

    /** Where to look at the end of this tick, and how far around it. Only the server thread touches it. */
    private static final Map<ServerLevel, Map<BlockPos, Integer>> PENDING = new HashMap<>();

    private ArcanaGlow() {}

    /** Call when a block that glows is placed, and when something next to it changes. */
    public static void check(LevelAccessor level, BlockPos pos) {
        checkAround(level, pos, 0);
    }

    /** Looks at every block that glows within this many blocks. */
    public static void checkAround(LevelAccessor level, BlockPos pos, int reach) {
        if (level instanceof ServerLevel s) PENDING.computeIfAbsent(s, l -> new HashMap<>()).merge(pos.immutable(), reach, Math::max);
    }

    /** Call when a Soul Core starts or stops working. */
    public static void coreChanged(ServerLevel level, BlockPos core) {
        checkAround(level, core, Vehicles.at(level, core) == null ? SkillsConfig.SOURCE_RANGE.get() : VEHICLE_REACH);
    }

    @SubscribeEvent
    public static void onTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        Map<BlockPos, Integer> pending = PENDING.remove(level);
        if (pending == null) return;
        Set<BlockPos> glowing = new HashSet<>();
        pending.forEach((pos, reach) -> {
            if (reach > 0) find(level, pos, reach, glowing);
            else if (level.isLoaded(pos) && glows(level.getBlockState(pos))) glowing.add(pos);
        });
        for (BlockPos pos : glowing) {
            BlockState state = level.getBlockState(pos);
            boolean powered = ArcanaInput.hasPower(level, pos);
            // Neighbors do not care, so only clients hear of it.
            if (state.getValue(BlockStateProperties.LIT) != powered) {
                level.setBlock(pos, state.setValue(BlockStateProperties.LIT, powered), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
    }

    @SubscribeEvent
    public static void onUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) PENDING.remove(level);
    }

    private static boolean glows(BlockState state) {
        return state.getBlock() instanceof SourceLit;
    }

    /** Sections know which blocks they hold, so those with nothing that glows are skipped as a whole. */
    private static void find(ServerLevel level, BlockPos around, int reach, Set<BlockPos> found) {
        BlockPos from = around.offset(-reach, -reach, -reach), to = around.offset(reach, reach, reach);
        SectionPos first = SectionPos.of(from), last = SectionPos.of(to);
        for (int x = first.x(); x <= last.x(); x++) for (int z = first.z(); z <= last.z(); z++) {
            if (!(level.getChunk(x, z, ChunkStatus.FULL, false) instanceof LevelChunk chunk)) continue;
            for (int y = Math.max(first.y(), chunk.getMinSection()); y <= Math.min(last.y(), chunk.getMaxSection() - 1); y++) {
                LevelChunkSection section = chunk.getSection(chunk.getSectionIndexFromSectionY(y));
                if (section.hasOnlyAir() || !section.maybeHas(ArcanaGlow::glows)) continue;
                BlockPos corner = SectionPos.of(x, y, z).origin();
                for (BlockPos pos : BlockPos.betweenClosed(corner, corner.offset(15, 15, 15))) {
                    if (pos.getX() >= from.getX() && pos.getX() <= to.getX() && pos.getY() >= from.getY() && pos.getY() <= to.getY()
                            && pos.getZ() >= from.getZ() && pos.getZ() <= to.getZ() && glows(level.getBlockState(pos))) found.add(pos.immutable());
                }
            }
        }
    }
}
