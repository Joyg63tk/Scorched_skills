package net.scorchedskills;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Per-world server settings: progression, respec and balance caps. */
public final class SkillsConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.IntValue STARTING_POINTS;
    public static final ModConfigSpec.IntValue POINTS_PER_LEVEL;
    public static final ModConfigSpec.IntValue MAX_LEVEL;
    public static final ModConfigSpec.IntValue XP_BASE;
    public static final ModConfigSpec.IntValue XP_PER_LEVEL;
    public static final ModConfigSpec.DoubleValue XP_PER_MAX_HEALTH;
    public static final ModConfigSpec.IntValue RESPEC_COST_LEVELS;
    public static final ModConfigSpec.BooleanValue RESPEC_CLEARS_CLASS;
    public static final ModConfigSpec.IntValue OFF_CLASS_EXTRA_COST;
    public static final ModConfigSpec.DoubleValue MAX_DAMAGE_REDUCTION;
    public static final ModConfigSpec.DoubleValue MAX_LIFESTEAL;
    public static final ModConfigSpec.IntValue MAX_ENCHANT_OVER_LIMIT;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.push("progression");
        STARTING_POINTS = b.comment("Skill points a new player starts with.").defineInRange("startingPoints", 1, 0, 1000);
        POINTS_PER_LEVEL = b.comment("Skill points granted per skill level gained.").defineInRange("pointsPerLevel", 1, 0, 100);
        MAX_LEVEL = b.comment("Highest skill level.").defineInRange("maxLevel", 50, 1, 1000);
        XP_BASE = b.comment("Skill XP needed to go from level 1 to 2.").defineInRange("xpBase", 100, 1, 1_000_000);
        XP_PER_LEVEL = b.comment("Extra skill XP needed for each level after that.").defineInRange("xpPerLevel", 40, 0, 1_000_000);
        XP_PER_MAX_HEALTH = b.comment("Skill XP per point of max health of a mob killed with a gun.").defineInRange("xpPerMaxHealth", 1.0, 0.0, 1000.0);
        b.pop();

        b.push("respec");
        RESPEC_COST_LEVELS = b.comment("Vanilla XP levels it costs to reset your skill points (0 = free).").defineInRange("respecCostLevels", 3, 0, 1000);
        RESPEC_CLEARS_CLASS = b.comment("Whether a reset also lets you pick a new class.").define("respecClearsClass", true);
        b.pop();

        b.push("balance");
        OFF_CLASS_EXTRA_COST = b.comment("Extra points per rank for nodes outside your chosen class's tree (0 = hybrids pay the same).").defineInRange("offClassExtraCost", 0, 0, 10);
        MAX_DAMAGE_REDUCTION = b.comment("Cap on total damage reduction from skills (0.6 = 60%).").defineInRange("maxDamageReduction", 0.6, 0.0, 1.0);
        MAX_LIFESTEAL = b.comment("Cap on total lifesteal from skills (0.25 = 25% of damage dealt).").defineInRange("maxLifesteal", 0.25, 0.0, 1.0);
        MAX_ENCHANT_OVER_LIMIT = b.comment("How many levels past an enchantment's normal maximum talents can raise it.").defineInRange("maxEnchantOverLimit", 2, 0, 100);
        b.pop();
        SPEC = b.build();
    }

    private SkillsConfig() {}
}
