package net.scorchedskills.machine;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.scorchedskills.ScorchedSkills;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Where the full leylines of a dimension are, block by block. It knows every chunk that was loaded at least once; what
 * was never generated has no leylines yet.
 */
@EventBusSubscriber(modid = ScorchedSkills.MODID)
public final class LeylineIndex extends SavedData {
    private static final String NAME = ScorchedSkills.MODID + "_leylines";
    private static final long[] NONE = {};
    private static final Factory<LeylineIndex> FACTORY = new Factory<>(LeylineIndex::new, LeylineIndex::load);

    /** Chunk to its leyline blocks in order, all packed. Two leylines can share a chunk. */
    private final Long2ObjectMap<long[]> blocks = new Long2ObjectOpenHashMap<>();

    private static LeylineIndex of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, NAME);
    }

    private static LeylineIndex load(CompoundTag tag, HolderLookup.Provider registries) {
        LeylineIndex index = new LeylineIndex();
        Arrays.stream(tag.getLongArray("blocks")).boxed().collect(Collectors.groupingBy(block -> ChunkPos.asLong(BlockPos.of(block))))
                .forEach((chunk, found) -> index.blocks.put(chunk.longValue(), found.stream().mapToLong(Long::longValue).sorted().toArray()));
        return index;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLongArray("blocks", blocks.values().stream().flatMapToLong(Arrays::stream).toArray());
        return tag;
    }

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level && event.getChunk() instanceof LevelChunk chunk) of(level).look(chunk);
    }

    /** Call when the leyline blocks in this block's chunk have changed. */
    static void update(ServerLevel level, BlockPos pos) {
        if (level.isLoaded(pos)) of(level).look(level.getChunkAt(pos));
    }

    private void look(LevelChunk chunk) {
        long key = chunk.getPos().toLong();
        // A copy, because looking at a block entity can create it.
        long[] found = Set.copyOf(chunk.getBlockEntitiesPos()).stream().filter(pos -> isFull(chunk, pos)).mapToLong(BlockPos::asLong).sorted().toArray();
        if (Arrays.equals(found, blocks.getOrDefault(key, NONE))) return;
        if (found.length == 0) blocks.remove(key);
        else blocks.put(key, found);
        setDirty();
    }

    private static boolean isFull(LevelChunk chunk, BlockPos pos) {
        return chunk.getBlockState(pos).getBlock() instanceof LeylineBlock && chunk.getBlockEntity(pos) instanceof LeylineBlockEntity block && !block.isTapped();
    }

    /** The closest leyline that nobody has tapped yet. */
    @Nullable
    public static BlockPos nearestFull(ServerLevel level, Vec3 from) {
        BlockPos nearest = null;
        double best = Double.MAX_VALUE;
        for (long[] chunk : of(level).blocks.values()) {
            for (long block : chunk) {
                BlockPos pos = BlockPos.of(block);
                double distance = pos.distToCenterSqr(from);
                if (distance < best) {
                    best = distance;
                    nearest = pos;
                }
            }
        }
        return nearest;
    }
}
