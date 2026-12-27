package net.scorchedskills.core;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.scorchedskills.SkillsConfig;

/** How much a hit on a vehicle's hull costs its Soul Core, from the hardness of the block that was hit. */
public final class HullDamage {
    /** Blocks harder than this, such as obsidian, count as this hard. */
    public static final float MAX_HARDNESS = 10f;

    private HullDamage() {}

    /** The block's own hardness, unless the hull_hardness data map gives it another. */
    public static float hardness(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        Float mapped = state.getBlockHolder().getData(SoulCoreContent.HULL_HARDNESS);
        float hardness = mapped != null ? mapped : state.getDestroySpeed(level, pos);
        // Unbreakable blocks report a negative hardness.
        return hardness < 0 ? MAX_HARDNESS : Math.min(hardness, MAX_HARDNESS);
    }

    /** Bullets, arrows and melee. Weak hits on hard blocks do nothing. */
    public static float ofHit(float damage, float hardness, float armor) {
        float left = damage - SkillsConfig.HULL_FLAT_PER_HARDNESS.get().floatValue() * hardness - armor;
        return Math.max(0f, left * Math.max(0f, 1f - SkillsConfig.HULL_SHARE_PER_HARDNESS.get().floatValue() * hardness));
    }

    /** Explosions, which tear through soft hulls. */
    public static float ofBlast(float damage, float hardness, float armor) {
        float factor = SkillsConfig.BLAST_ON_SOFT_HULL.get().floatValue() - SkillsConfig.BLAST_LESS_PER_HARDNESS.get().floatValue() * hardness;
        return Math.max(0f, damage * Math.max(0f, factor) - armor);
    }
}
