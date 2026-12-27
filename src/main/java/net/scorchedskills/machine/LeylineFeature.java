package net.scorchedskills.machine;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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

import java.util.LinkedHashSet;
import java.util.Set;

/** Lays a winding leyline in the ground, both ways from its middle. On ice, crystallized Arcana grows around it. */
public class LeylineFeature extends Feature<NoneFeatureConfiguration> {
    /** Steps each way. Features may only reach one chunk past their own. */
    private static final int MIN_REACH = 7, MAX_REACH = 14;
    private static final float BEND = 0.45f;
    private static final int MIN_BLOCKS = 6;
    /** How far the crystals grow around a leyline. Together with MAX_REACH at most 16. */
    private static final int CRUST = 2;
    /** How deep under snow ice still counts. */
    private static final int ICE_DEPTH = 3;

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
        Set<BlockPos> crystals = crust(level, random, line);
        for (BlockPos pos : line) {
            // Whatever grows on it goes, top half first.
            for (int up = 2; up >= 1; up--) {
                if (!level.getBlockState(pos.above(up)).isAir()) level.setBlock(pos.above(up), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            level.setBlock(pos, MachineContent.LEYLINE.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        for (BlockPos pos : crystals) level.setBlock(pos, MachineContent.CRYSTALLIZED_ARCANA.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        return true;
    }

    /** Where crystals go: all around each block of the line that lies on ice, thinning out, with a few standing up. */
    private static Set<BlockPos> crust(WorldGenLevel level, RandomSource random, Set<BlockPos> line) {
        Set<BlockPos> crystals = new LinkedHashSet<>();
        for (BlockPos pos : line) {
            if (!onIce(level, pos)) continue;
            // The sides and underside, which show on a slope.
            for (Direction d : Direction.values()) {
                if (d != Direction.UP && isIceOrSnow(level.getBlockState(pos.relative(d)))) crystals.add(pos.relative(d));
            }
            for (int dx = -CRUST; dx <= CRUST; dx++) {
                for (int dz = -CRUST; dz <= CRUST; dz++) {
                    boolean outer = Math.max(Math.abs(dx), Math.abs(dz)) == CRUST;
                    if (outer && random.nextInt(3) != 0) continue;
                    BlockPos top = ground(level, pos.getX() + dx, pos.getZ() + dz);
                    if (top == null || line.contains(top) || Math.abs(top.getY() - pos.getY()) > Leylines.MAX_STEP || !isIceOrSnow(level.getBlockState(top))) continue;
                    if (!crystals.add(top)) continue;
                    int height = random.nextInt(6) == 0 ? 1 + random.nextInt(2) : 0;
                    for (int up = 1; up <= height && level.getBlockState(top.above(up)).canBeReplaced(); up++) crystals.add(top.above(up));
                }
            }
        }
        crystals.removeAll(line);
        return crystals;
    }

    private static boolean onIce(WorldGenLevel level, BlockPos pos) {
        for (int down = 0; down <= ICE_DEPTH; down++) {
            BlockState state = level.getBlockState(pos.below(down));
            if (state.is(BlockTags.ICE)) return true;
            if (!state.is(BlockTags.SNOW)) return false;
        }
        return false;
    }

    private static boolean isIceOrSnow(BlockState state) {
        return state.is(BlockTags.ICE) || state.is(BlockTags.SNOW) && !state.canBeReplaced();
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
