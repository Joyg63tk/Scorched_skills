package net.scorchedskills.machine;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.neoforge.common.Tags;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/** A leyline deep in the ground, along the floor of a long geode that is closed on all sides. */
public class BuriedLeylineFeature extends Feature<NoneFeatureConfiguration> {
    /** Steps each way. Features may only reach one chunk past their own, and the shell adds to this. */
    private static final int MIN_REACH = 7, MAX_REACH = 11;
    private static final float BEND = 0.35f;
    /** The geode is a tube around a line this far above the leyline. */
    private static final int AXIS = 3;
    /** Where the hollow and each layer of the shell end, measured from that line. The hollow is five blocks wide and high. */
    private static final double HOLLOW = 2.9, CRYSTAL = 4.0, CALCITE = 4.9, BASALT = 5.8;
    private static final int SHELL = 5;
    /** Ground that stays between the geode and the open. */
    private static final int COVER = 4;
    /** One in this many spots in the hollow next to the shell grows amethyst. */
    private static final int CLUSTERS = 7;

    public BuriedLeylineFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos middle = context.origin();
        if (!isDeep(level, middle)) return false;
        Set<BlockPos> line = new LinkedHashSet<>();
        line.add(middle);
        float angle = random.nextFloat() * Mth.TWO_PI;
        follow(level, random, middle, angle, line);
        follow(level, random, middle, angle + Mth.PI, line);
        if (line.size() < MIN_REACH) return false;
        Map<BlockPos, BlockState> geode = geode(random, line);
        // Not through mineshafts, strongholds and the like, nor through the bottom of the world.
        for (BlockPos pos : geode.keySet()) if (!isNatural(level.getBlockState(pos))) return false;
        geode.forEach((pos, state) -> level.setBlock(pos, state, Block.UPDATE_CLIENTS));
        return true;
    }

    private static void follow(WorldGenLevel level, RandomSource random, BlockPos from, float angle, Set<BlockPos> line) {
        double x = from.getX() + 0.5, z = from.getZ() + 0.5;
        int y = from.getY(), reach = Mth.nextInt(random, MIN_REACH, MAX_REACH);
        for (int i = 0; i < reach; i++) {
            angle += (random.nextFloat() - 0.5f) * 2 * BEND;
            x += Mth.cos(angle);
            z += Mth.sin(angle);
            if (random.nextInt(5) == 0) y += random.nextBoolean() ? 1 : -1;
            BlockPos next = BlockPos.containing(x, y, z);
            if (!isDeep(level, next)) return;
            // One block to a column, so that none ends up in the hollow above another.
            if (line.stream().noneMatch(pos -> pos.getX() == next.getX() && pos.getZ() == next.getZ())) line.add(next);
        }
    }

    private static boolean isDeep(WorldGenLevel level, BlockPos pos) {
        int top = pos.getY() + AXIS + SHELL + COVER;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (level.getHeight(Heightmap.Types.OCEAN_FLOOR, pos.getX() + d.getStepX() * SHELL, pos.getZ() + d.getStepZ() * SHELL) <= top) return false;
        }
        return true;
    }

    private static Map<BlockPos, BlockState> geode(RandomSource random, Set<BlockPos> line) {
        Map<BlockPos, Double> distances = new LinkedHashMap<>();
        for (BlockPos pos : line) {
            BlockPos axis = pos.above(AXIS);
            for (BlockPos at : BlockPos.betweenClosed(axis.offset(-SHELL, -SHELL, -SHELL), axis.offset(SHELL, SHELL, SHELL))) {
                double distance = Math.sqrt(at.distSqr(axis));
                if (distance < BASALT) distances.merge(at.immutable(), distance, Math::min);
            }
        }
        Map<BlockPos, BlockState> geode = new LinkedHashMap<>();
        Set<BlockPos> hollow = new HashSet<>();
        distances.forEach((pos, distance) -> {
            if (distance < HOLLOW && !line.contains(pos)) hollow.add(pos);
            geode.put(pos, distance < HOLLOW ? Blocks.AIR.defaultBlockState() : distance < CRYSTAL ? LeylineFeature.crystal(random)
                    : (distance < CALCITE ? Blocks.CALCITE : Blocks.SMOOTH_BASALT).defaultBlockState());
        });
        for (BlockPos pos : line) geode.put(pos, MachineContent.LEYLINE.get().defaultBlockState());
        for (BlockPos pos : geode.keySet()) {
            if (!hollow.contains(pos) || random.nextInt(CLUSTERS) != 0) continue;
            // Out of the first wall next to it, but not out of the leyline itself.
            for (Direction out : Direction.values()) {
                BlockPos wall = pos.relative(out.getOpposite());
                if (hollow.contains(wall) || line.contains(wall)) continue;
                geode.put(pos, LeylineFeature.bud(random).setValue(AmethystClusterBlock.FACING, out));
                break;
            }
        }
        return geode;
    }

    private static boolean isNatural(BlockState state) {
        if (state.hasBlockEntity() || state.is(BlockTags.FEATURES_CANNOT_REPLACE)) return false;
        return !state.blocksMotion() || state.is(BlockTags.OVERWORLD_CARVER_REPLACEABLES) || state.is(Tags.Blocks.ORES) || state.is(BlockTags.ICE)
                || state.is(BlockTags.DIRT) || state.is(BlockTags.SCULK_REPLACEABLE_WORLD_GEN) || state.is(Blocks.DRIPSTONE_BLOCK)
                || state.is(Blocks.CLAY) || state.is(Blocks.OBSIDIAN) || state.is(Blocks.MAGMA_BLOCK) || state.is(Blocks.SCULK)
                || state.is(Blocks.RAW_IRON_BLOCK) || state.is(Blocks.RAW_COPPER_BLOCK)
                || state.is(Blocks.INFESTED_STONE) || state.is(Blocks.INFESTED_DEEPSLATE);
    }
}
