package net.scorchedskills.machine;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/** Lays a winding leyline in the surface, both ways from its middle. A geode of Sourcestone and amethyst opens around it. */
public class LeylineFeature extends Feature<NoneFeatureConfiguration> {
    /** Steps each way. Features may only reach one chunk past their own. */
    private static final int MIN_REACH = 7, MAX_REACH = 13;
    private static final float BEND = 0.45f;
    private static final int MIN_BLOCKS = 6;
    /** How far the geode reaches from the line. Together with MAX_REACH at most 16. */
    private static final int GEODE = 3;
    /** Its floor, slope and rim end at these distances, squared. */
    private static final int INNER = 2, MIDDLE = 5, OUTER = 10;

    public LeylineFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos middle = ground(level, context.origin().getX(), context.origin().getZ());
        if (middle == null) return false;
        Set<BlockPos> line = new LinkedHashSet<>();
        line.add(middle);
        float angle = random.nextFloat() * Mth.TWO_PI;
        follow(level, random, middle, angle, line);
        follow(level, random, middle, angle + Mth.PI, line);
        if (line.size() < MIN_BLOCKS) return false;
        // Planned as a whole first, because the ground is looked at before anything changes.
        geode(level, random, line).forEach((pos, state) -> level.setBlock(pos, state, Block.UPDATE_CLIENTS));
        return true;
    }

    /** An open geode with the line on its floor, one block below the ground. */
    private static Map<BlockPos, BlockState> geode(WorldGenLevel level, RandomSource random, Set<BlockPos> line) {
        // Each column goes by the closest block of the line.
        Map<BlockPos, BlockPos> closest = new LinkedHashMap<>();
        for (BlockPos pos : line) {
            for (int dx = -GEODE; dx <= GEODE; dx++) {
                for (int dz = -GEODE; dz <= GEODE; dz++) {
                    if (dx * dx + dz * dz > OUTER) continue;
                    BlockPos column = new BlockPos(pos.getX() + dx, 0, pos.getZ() + dz);
                    closest.merge(column, pos, (old, now) -> distance(column, now) < distance(column, old) ? now : old);
                }
            }
        }
        Map<BlockPos, BlockState> plan = new LinkedHashMap<>();
        closest.forEach((column, pos) -> column(level, random, column, pos, plan));
        return plan;
    }

    private static void column(WorldGenLevel level, RandomSource random, BlockPos column, BlockPos pos, Map<BlockPos, BlockState> plan) {
        int away = distance(column, pos), surface = pos.getY();
        BlockPos ground = ground(level, column.getX(), column.getZ());
        if (ground == null) {
            // Water may be next to it: a wall keeps it out.
            for (int y = surface - 2; y <= surface; y++) {
                if (!level.getFluidState(column.atY(y)).isEmpty()) plan.put(column.atY(y), shell(random));
            }
            return;
        }
        int height = ground.getY();
        if (height > surface + Leylines.MAX_STEP) return;
        boolean cliff = height < surface - Leylines.MAX_STEP;
        boolean outer = away > MIDDLE;
        if (outer && (cliff || random.nextInt(6) == 0)) return;
        int top = away <= INNER ? surface - 1 : surface;
        // The rim rises here and there, and lines the ground where that is higher.
        if (outer) top = Math.max(height, random.nextInt(3) == 0 ? surface + 1 : surface);
        int bottom = cliff ? surface - 3 : Math.min(surface - 3, height);
        for (int y = top; y >= bottom; y--) {
            BlockState state;
            if (away == 0 && y == top) state = MachineContent.LEYLINE.get().defaultBlockState();
            else if (outer && y >= surface) state = rim(random);
            else if (y >= surface - 1 || away == 0 && y == surface - 2) state = shell(random);
            else state = (y == surface - 2 ? Blocks.CALCITE : Blocks.SMOOTH_BASALT).defaultBlockState();
            put(level, plan, column.atY(y), state);
        }
        // Whatever stood on it goes, top half first.
        for (int y = Math.max(top, height) + 2; y > top; y--) {
            BlockState there = level.getBlockState(column.atY(y));
            if (!there.isAir() && !there.is(BlockTags.LOGS) && !there.is(BlockTags.LEAVES)) plan.put(column.atY(y), Blocks.AIR.defaultBlockState());
        }
        if (away > 0 && random.nextInt(5) == 0 && plan.containsKey(column.atY(top))) {
            if (level.getBlockState(column.atY(top + 1)).isAir() || plan.containsKey(column.atY(top + 1))) plan.put(column.atY(top + 1), bud(random));
        }
    }

    /** Leaves alone what is not natural ground, such as buildings. */
    private static void put(WorldGenLevel level, Map<BlockPos, BlockState> plan, BlockPos pos, BlockState state) {
        BlockState there = level.getBlockState(pos);
        if (!there.blocksMotion() || there.is(BlockTags.OVERWORLD_CARVER_REPLACEABLES) || there.is(BlockTags.ICE)) plan.put(pos, state);
    }

    /** Amethyst at any stage of growth but the smallest, growing up. */
    static BlockState bud(RandomSource random) {
        Block bud = random.nextInt(3) == 0 ? Blocks.MEDIUM_AMETHYST_BUD : random.nextBoolean() ? Blocks.LARGE_AMETHYST_BUD : Blocks.AMETHYST_CLUSTER;
        return bud.defaultBlockState();
    }

    static BlockState shell(RandomSource random) {
        return random.nextInt(4) == 0 ? Blocks.AMETHYST_BLOCK.defaultBlockState() : BuiltInRegistries.BLOCK.get(MachineContent.SOURCESTONE).defaultBlockState();
    }

    private static BlockState rim(RandomSource random) {
        return switch (random.nextInt(4)) {
            case 0 -> Blocks.CALCITE.defaultBlockState();
            case 1 -> Blocks.SMOOTH_BASALT.defaultBlockState();
            default -> shell(random);
        };
    }

    /** Horizontal distance, squared. */
    private static int distance(BlockPos a, BlockPos b) {
        int dx = a.getX() - b.getX(), dz = a.getZ() - b.getZ();
        return dx * dx + dz * dz;
    }

    private static void follow(WorldGenLevel level, RandomSource random, BlockPos from, float angle, Set<BlockPos> line) {
        double x = from.getX() + 0.5, z = from.getZ() + 0.5;
        BlockPos last = from;
        int reach = Mth.nextInt(random, MIN_REACH, MAX_REACH);
        for (int i = 0; i < reach; i++) {
            angle += (random.nextFloat() - 0.5f) * 2 * BEND;
            x += Mth.cos(angle);
            z += Mth.sin(angle);
            BlockPos next = ground(level, Mth.floor(x), Mth.floor(z));
            if (next == null || Math.abs(next.getY() - last.getY()) > Leylines.MAX_STEP) return;
            line.add(next);
            last = next;
        }
    }

    /** The top block of the ground there, or null where a leyline cannot lie, such as under water. */
    @Nullable
    private static BlockPos ground(WorldGenLevel level, int x, int z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1, z);
        // Down through plants, leaves and trunks.
        while (pos.getY() > level.getMinBuildHeight()) {
            BlockState state = level.getBlockState(pos);
            if (!state.getFluidState().isEmpty()) return null;
            if (state.is(BlockTags.OVERWORLD_CARVER_REPLACEABLES) && !state.canBeReplaced()) break;
            if (!state.isAir() && !state.canBeReplaced() && !state.is(BlockTags.LEAVES) && !state.is(BlockTags.LOGS) && state.blocksMotion()) return null;
            pos.move(0, -1, 0);
        }
        BlockState above = level.getBlockState(pos.above());
        if (!above.isAir() && (above.is(BlockTags.LOGS) || above.is(BlockTags.LEAVES))) return null;
        return pos.immutable();
    }
}
