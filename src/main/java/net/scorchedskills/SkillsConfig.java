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
    public static final ModConfigSpec.DoubleValue MAX_DAMAGE_REDUCTION;
    public static final ModConfigSpec.DoubleValue MAX_LIFESTEAL;
    public static final ModConfigSpec.IntValue MAX_ENCHANT_OVER_LIMIT;
    public static final ModConfigSpec.DoubleValue MAX_FIRE_RATE_BONUS;

    public static final ModConfigSpec.IntValue ARCANA_PER_GEM;
    public static final ModConfigSpec.DoubleValue ARCANA_AFTER_DEATH;
    public static final ModConfigSpec.DoubleValue ARCANA_DRAIN_HEALTH_CAP;
    public static final ModConfigSpec.DoubleValue ARCANA_DRAIN_SPAWNER;

    public static final ModConfigSpec.DoubleValue CORE_HEALTH;
    public static final ModConfigSpec.DoubleValue CORE_ARMOR_HEALTH;
    public static final ModConfigSpec.DoubleValue CORE_ARMOR;
    public static final ModConfigSpec.DoubleValue CORE_EFFICIENCY;
    public static final ModConfigSpec.DoubleValue CORE_REPAIR;
    public static final ModConfigSpec.DoubleValue CORE_REPAIR_COST;
    public static final ModConfigSpec.DoubleValue CORE_REPAIR_PER_GEM;
    public static final ModConfigSpec.DoubleValue SHIELD_UPKEEP;
    public static final ModConfigSpec.DoubleValue LINK_RANGE;
    public static final ModConfigSpec.DoubleValue HULL_FLAT_PER_HARDNESS;
    public static final ModConfigSpec.DoubleValue HULL_SHARE_PER_HARDNESS;
    public static final ModConfigSpec.DoubleValue BLAST_ON_SOFT_HULL;
    public static final ModConfigSpec.DoubleValue BLAST_LESS_PER_HARDNESS;
    public static final ModConfigSpec.IntValue ARCANA_PER_BUCKET;
    public static final ModConfigSpec.BooleanValue CORE_FRIENDLY_FIRE;
    public static final ModConfigSpec.BooleanValue MOBS_TARGET_VEHICLES;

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
        b.pop();

        b.push("balance");
        MAX_DAMAGE_REDUCTION = b.comment("Cap on total damage reduction from skills (0.6 = 60%).").defineInRange("maxDamageReduction", 0.6, 0.0, 1.0);
        MAX_LIFESTEAL = b.comment("Cap on total lifesteal from skills (0.25 = 25% of damage dealt).").defineInRange("maxLifesteal", 0.25, 0.0, 1.0);
        MAX_ENCHANT_OVER_LIMIT = b.comment("How many levels past an enchantment's normal maximum talents can raise it.").defineInRange("maxEnchantOverLimit", 2, 0, 100);
        MAX_FIRE_RATE_BONUS = b.comment("Cap on the fire rate bonus from skills (1.0 = twice as fast). Guns never fire faster than once per tick.").defineInRange("maxFireRateBonus", 1.0, 0.0, 10.0);
        b.pop();

        b.push("arcana");
        ARCANA_PER_GEM = b.comment("Arcana restored by one Arcana Gem.").defineInRange("arcanaPerGem", 100, 1, 100_000);
        ARCANA_AFTER_DEATH = b.comment("Share of your maximum Arcana you respawn with (0.5 = half).").defineInRange("arcanaAfterDeath", 0.5, 0.0, 1.0);
        ARCANA_DRAIN_HEALTH_CAP = b.comment("Drain talents count at most this much of a dead mob's max health, so bosses do not fill you at once.").defineInRange("drainHealthCap", 100.0, 0.0, 100_000.0);
        ARCANA_DRAIN_SPAWNER = b.comment("Arcana drained from mobs that came from a spawner, compared to others (0.25 = a quarter).").defineInRange("drainFromSpawnerMobs", 0.25, 0.0, 1.0);
        b.pop();

        b.push("soul_core");
        CORE_HEALTH = b.comment("Health of a Soul Core without upgrades.").defineInRange("health", 100.0, 1.0, 30000.0);
        CORE_ARMOR_HEALTH = b.comment("Extra health from each Armor Upgrade.").defineInRange("healthPerArmorUpgrade", 50.0, 0.0, 5000.0);
        CORE_ARMOR = b.comment("Damage each Armor Upgrade takes off every hit.").defineInRange("armorPerArmorUpgrade", 1.0, 0.0, 1000.0);
        CORE_EFFICIENCY = b.comment("Extra Arcana from fuel with an Efficiency Upgrade (0.25 = 25%).").defineInRange("efficiencyUpgradeBonus", 0.25, 0.0, 100.0);
        CORE_REPAIR = b.comment("Health each Repair Upgrade restores per second while the core works.").defineInRange("repairPerSecond", 1.0, 0.0, 1000.0);
        CORE_REPAIR_COST = b.comment("Arcana a Repair Upgrade spends per point of health.").defineInRange("repairCost", 1.0, 0.0, 1000.0);
        CORE_REPAIR_PER_GEM = b.comment("Health restored by using an Arcana Gem on a damaged core.").defineInRange("repairPerGem", 25.0, 0.0, 30000.0);
        SHIELD_UPKEEP = b.comment("Arcana per second a core spends to shield a vehicle. Cores that are not on a vehicle spend none.").defineInRange("shieldUpkeep", 0.5, 0.0, 1000.0);
        LINK_RANGE = b.comment("How many blocks away a Soul Link still reaches its core.").defineInRange("linkRange", 64.0, 1.0, 1024.0);
        HULL_FLAT_PER_HARDNESS = b.comment("Damage taken off a hit on the hull for each point of the hit block's hardness. Hardness counts up to 10.").defineInRange("hitLessPerHardness", 0.7, 0.0, 100.0);
        HULL_SHARE_PER_HARDNESS = b.comment("Then, the share taken off for each point of hardness (0.05 = 5%).").defineInRange("hitShareLessPerHardness", 0.05, 0.0, 1.0);
        BLAST_ON_SOFT_HULL = b.comment("How much more explosions hurt a core through blocks of no hardness (2 = twice).").defineInRange("blastOnSoftHull", 2.0, 0.0, 100.0);
        BLAST_LESS_PER_HARDNESS = b.comment("How much that drops for each point of hardness.").defineInRange("blastLessPerHardness", 0.15, 0.0, 10.0);
        ARCANA_PER_BUCKET = b.comment("Arcana in one bucket of liquid Arcana.").defineInRange("arcanaPerBucket", 100, 1, 100_000);
        CORE_FRIENDLY_FIRE = b.comment("Whether a core's owner, their team and the linked player can hurt it.").define("friendlyFire", false);
        MOBS_TARGET_VEHICLES = b.comment("Whether monsters attack vehicles with a working core.").define("mobsAttackVehicles", true);
        b.pop();
        SPEC = b.build();
    }

    private SkillsConfig() {}
}
