package net.scorchedskills;

import net.neoforged.neoforge.common.ModConfigSpec;
import net.scorchedskills.element.Element;
import net.scorchedskills.xp.XpShare;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Per-world server settings: progression, respec and balance caps. */
public final class SkillsConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.IntValue STARTING_POINTS;
    public static final ModConfigSpec.IntValue POINTS_PER_LEVEL;
    public static final ModConfigSpec.IntValue MAX_LEVEL;
    public static final ModConfigSpec.IntValue XP_BASE;
    public static final ModConfigSpec.IntValue XP_PER_LEVEL;
    public static final ModConfigSpec.DoubleValue XP_PER_MAX_HEALTH;
    public static final ModConfigSpec.EnumValue<XpShare> XP_SHARE;
    public static final ModConfigSpec.DoubleValue XP_SHARE_RANGE;
    public static final ModConfigSpec.BooleanValue SHARE_VANILLA_XP;
    public static final ModConfigSpec.DoubleValue XP_GROUP_BONUS;
    public static final ModConfigSpec.DoubleValue XP_MINIMUM_SHARE;
    public static final ModConfigSpec.DoubleValue XP_HEALER_CAP;
    public static final ModConfigSpec.IntValue RESPEC_COST_LEVELS;
    public static final ModConfigSpec.DoubleValue MAX_DAMAGE_REDUCTION;
    public static final ModConfigSpec.DoubleValue MAX_LIFESTEAL;
    public static final ModConfigSpec.IntValue MAX_ENCHANT_OVER_LIMIT;
    public static final ModConfigSpec.DoubleValue MAX_FIRE_RATE_BONUS;

    public static final ModConfigSpec.BooleanValue GUNS_IGNORE_IMMUNE_FRAMES;

    public static final ModConfigSpec.DoubleValue STATUS_HEALTH_SHARE;
    public static final ModConfigSpec.DoubleValue STATUS_RESISTANCE;
    public static final ModConfigSpec.DoubleValue STATUS_RESISTANCE_SECONDS;
    public static final Map<Element, ModConfigSpec.DoubleValue> STATUS_SECONDS = new EnumMap<>(Element.class);
    public static final ModConfigSpec.DoubleValue BURN_SHARE;
    public static final ModConfigSpec.DoubleValue BLEED_SHARE;
    public static final ModConfigSpec.DoubleValue BLEED_MOVING;
    public static final ModConfigSpec.DoubleValue MELTDOWN_DAMAGE;
    public static final ModConfigSpec.DoubleValue CONCUSSION_WEAKENS;
    public static final ModConfigSpec.DoubleValue STRIKE_SHARE;
    public static final ModConfigSpec.DoubleValue STRIKE_MIN_DAMAGE;
    public static final ModConfigSpec.DoubleValue STRIKE_RADIUS;
    public static final ModConfigSpec.BooleanValue MOB_TRAITS;
    public static final ModConfigSpec.DoubleValue PLATED_ARMOR, SWIFT_SPEED, REGENERATING_SHARE, SHIELD_SHARE, SHIELD_SECONDS, BLINK_SECONDS,
            WARDED_REDUCTION, WARDED_RANGE, THICK_SKIN_REDUCTION, VOLATILE_DAMAGE, VOLATILE_RADIUS, COMMANDING_REDUCTION, COMMANDING_RANGE,
            ENRAGED_BELOW, ENRAGED_SPEED, ENRAGED_DAMAGE, LEECHING_SHARE;
    public static final ModConfigSpec.BooleanValue STATUS_ON_PLAYERS;
    public static final ModConfigSpec.DoubleValue HOLY_CRIT;
    public static final ModConfigSpec.BooleanValue HOLY_HEALS_PLAYERS;

    public static final ModConfigSpec.IntValue SOURCE_RANGE;
    public static final ModConfigSpec.DoubleValue MANA_DRAIN_HEALTH_CAP;
    public static final ModConfigSpec.DoubleValue MANA_DRAIN_SPAWNER;
    public static final ModConfigSpec.DoubleValue MANA_FEED_PER_DAMAGE;
    public static final ModConfigSpec.DoubleValue MANA_FEED_LESS_PER_LEVEL;
    public static final ModConfigSpec.DoubleValue REACTIVE_GUN_SECONDS;
    public static final ModConfigSpec.DoubleValue EXO_SUIT_ENERGY_PER_MANA;

    public static final ModConfigSpec.DoubleValue SEEKER_MANA;
    public static final ModConfigSpec.DoubleValue SEEKER_RANGE;
    public static final ModConfigSpec.BooleanValue SEEKER_THROUGH_WALLS;
    public static final ModConfigSpec.DoubleValue NIGHTWATCH_MANA;

    public static final ModConfigSpec.DoubleValue CORE_HEALTH, CORE_HEALTH_2, CORE_HEALTH_3;
    /** Source per second for each CoreTier. */
    public static final List<ModConfigSpec.DoubleValue> CORE_OUTPUT;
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
    public static final ModConfigSpec.IntValue SOURCE_PER_GEM;
    public static final ModConfigSpec.DoubleValue SOURCE_PER_MANA;
    public static final ModConfigSpec.BooleanValue CORE_FRIENDLY_FIRE;
    public static final ModConfigSpec.BooleanValue MOBS_TARGET_VEHICLES;
    public static final ModConfigSpec.DoubleValue FUEL_EFFICIENCY;

    public static final ModConfigSpec.DoubleValue DYNO_SPEED;
    public static final ModConfigSpec.DoubleValue DYNO_STRESS;
    public static final ModConfigSpec.DoubleValue DYNO_SOURCE;
    public static final ModConfigSpec.DoubleValue COMBUSTER_SOURCE;
    public static final ModConfigSpec.DoubleValue SUPERHEAT_SOURCE;
    public static final ModConfigSpec.DoubleValue EXTRACTOR_RATE;
    public static final ModConfigSpec.DoubleValue EXTRACTOR_STRESS;
    public static final ModConfigSpec.DoubleValue EXTRACTOR_SOURCE;
    public static final ModConfigSpec.DoubleValue EXTRACTOR_HEALTH;
    public static final ModConfigSpec.DoubleValue RIG_SIZE;
    public static final ModConfigSpec.DoubleValue REFINER_SOURCE;
    public static final ModConfigSpec.DoubleValue REFINER_RATE;
    public static final ModConfigSpec.DoubleValue REFINERY_SOURCE;
    public static final ModConfigSpec.DoubleValue REFINERY_INTAKE;
    public static final ModConfigSpec.DoubleValue REFINERY_RATE;
    public static final ModConfigSpec.DoubleValue KEEL_WEIGHT_PER_SOURCE;
    public static final ModConfigSpec.DoubleValue KEEL_CAPACITY;
    public static final ModConfigSpec.DoubleValue KEEL_SPEED;
    public static final ModConfigSpec.DoubleValue KEEL_HEIGHT;
    public static final ModConfigSpec.DoubleValue SKID_SOURCE;
    public static final ModConfigSpec.DoubleValue SKID_CAPACITY;
    public static final ModConfigSpec.DoubleValue SKID_HEIGHT;
    public static final ModConfigSpec.DoubleValue BARRIER_SOURCE;
    public static final ModConfigSpec.DoubleValue BARRIER_RECHARGE_SOURCE;
    public static final ModConfigSpec.DoubleValue BARRIER_RECHARGE;
    public static final ModConfigSpec.DoubleValue BARRIER_HEALTH;
    public static final ModConfigSpec.DoubleValue INTERCEPTOR_SOURCE;
    public static final ModConfigSpec.DoubleValue INTERCEPTOR_RANGE;
    public static final ModConfigSpec.DoubleValue VEIL_SOURCE;
    public static final ModConfigSpec.DoubleValue VEIL_NOTICE;
    public static final ModConfigSpec.DoubleValue REPEATER_SOURCE;
    public static final ModConfigSpec.DoubleValue REPEATER_DAMAGE;
    public static final ModConfigSpec.DoubleValue REPEATER_RANGE;
    public static final ModConfigSpec.DoubleValue LANCE_SOURCE;
    public static final ModConfigSpec.DoubleValue LANCE_DAMAGE;
    public static final ModConfigSpec.DoubleValue LANCE_RANGE;
    public static final ModConfigSpec.DoubleValue LANCE_CONE;
    public static final ModConfigSpec.DoubleValue MORTAR_SOURCE;
    public static final ModConfigSpec.DoubleValue MORTAR_POWER;
    public static final ModConfigSpec.DoubleValue FIRE_CONTROL_SOURCE;
    public static final ModConfigSpec.DoubleValue FIRE_CONTROL_RANGE;
    public static final ModConfigSpec.IntValue BARRIER_DOWN_SECONDS;
    public static final ModConfigSpec.IntValue VEIL_REVEALED_SECONDS;
    public static final ModConfigSpec.DoubleValue FRENZY_RADIUS;
    public static final ModConfigSpec.DoubleValue COLLECTOR_SHARE;
    public static final ModConfigSpec.DoubleValue COLLECTOR_RADIUS;
    public static final ModConfigSpec.DoubleValue PYLON_RADIUS;
    public static final ModConfigSpec.IntValue LEYLINE_CAPACITY;
    public static final ModConfigSpec.IntValue LEYLINE_SHARD_EVERY;

    public static final ModConfigSpec.BooleanValue MOB_GUNS_BY_WORLD_TIER;
    public static final ModConfigSpec.DoubleValue PREVIOUS_TIER_GUNS;
    public static final ModConfigSpec.DoubleValue INVADER_GUN_CHANCE;
    public static final ModConfigSpec.BooleanValue RAIDS_BY_WORLD_TIER;
    public static final ModConfigSpec.DoubleValue LOWEST_TIER_RANGE;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.push("progression");
        STARTING_POINTS = b.comment("Skill points a new player starts with.").defineInRange("startingPoints", 1, 0, 1000);
        POINTS_PER_LEVEL = b.comment("Skill points granted per skill level gained.").defineInRange("pointsPerLevel", 1, 0, 100);
        MAX_LEVEL = b.comment("Highest skill level.").defineInRange("levelCap", 100, 1, 1000);
        XP_BASE = b.comment("Skill XP needed to go from level 1 to 2.").defineInRange("xpBase", 100, 1, 1_000_000);
        XP_PER_LEVEL = b.comment("Extra skill XP needed for each level after that.").defineInRange("xpPerLevel", 40, 0, 1_000_000);
        XP_PER_MAX_HEALTH = b.comment("Skill XP per point of max health of a mob killed with a gun.").defineInRange("xpPerMaxHealth", 1.0, 0.0, 1000.0);
        b.pop();

        b.comment("Sharing the XP of kills with teammates nearby. Teams are the parties of FTB Teams. Without that mod they are the teams of /team, or all players if PvP is off.").push("xp_share");
        XP_SHARE = b.comment("OFF: only the killer gets XP.", "FULL: everyone gets all of it.", "SPLIT: everyone gets an equal part.",
                "CONTRIBUTION: everyone gets the part of the team's damage they dealt, and healers as much as those they healed.").defineEnum("mode", XpShare.CONTRIBUTION);
        XP_SHARE_RANGE = b.comment("How many blocks from the killer or the dead mob a teammate may be. Teammates who hurt the mob count from anywhere in the dimension.").defineInRange("range", 64.0, 0.0, 1024.0);
        SHARE_VANILLA_XP = b.comment("Whether Minecraft's own XP from kills is shared too. It then goes straight to the players instead of dropping as orbs.").define("shareVanillaXp", true);
        XP_GROUP_BONUS = b.comment("SPLIT: how much each teammate adds to the XP that is divided (0.1 = 10%).").defineInRange("splitGroupBonus", 0.1, 0.0, 1.0);
        XP_MINIMUM_SHARE = b.comment("CONTRIBUTION: the least that every teammate there gets (0.1 = 10% of the XP). What this adds is not taken from the others.").defineInRange("contributionMinimum", 0.1, 0.0, 1.0);
        XP_HEALER_CAP = b.comment("CONTRIBUTION: the most that all healers together get for healing (0.5 = 50% of the XP).").defineInRange("contributionHealerCap", 0.5, 0.0, 1.0);
        b.pop();

        b.push("respec");
        RESPEC_COST_LEVELS = b.comment("Vanilla XP levels it costs to reset your skill points (0 = free).").defineInRange("respecCostLevels", 3, 0, 1000);
        b.pop();

        b.push("balance");
        MAX_DAMAGE_REDUCTION = b.comment("Cap on total damage reduction from skills (0.6 = 60%).").defineInRange("maxDamageReduction", 0.6, 0.0, 1.0);
        MAX_LIFESTEAL = b.comment("Cap on total lifesteal from skills (0.25 = 25% of damage dealt).").defineInRange("maxLifesteal", 0.25, 0.0, 1.0);
        MAX_ENCHANT_OVER_LIMIT = b.comment("How many levels past an enchantment's normal maximum talents can raise it.").defineInRange("maxEnchantOverLimit", 2, 0, 100);
        MAX_FIRE_RATE_BONUS = b.comment("Cap on the fire rate bonus from skills (1.0 = twice as fast). Guns never fire faster than once per tick.").defineInRange("maxFireRateBonus", 1.0, 0.0, 10.0);
        GUNS_IGNORE_IMMUNE_FRAMES = b.comment("Whether damage of Scorched Guns and of this mod ignores the half second in which Minecraft protects a creature after a hit. Other damage keeps it. Turn it off if another mod already removes it.").define("gunsIgnoreImmuneFrames", true);
        b.pop();

        b.push("status");
        STATUS_HEALTH_SHARE = b.comment("Damage of one element that leaves its status, as a share of the target's max health (0.25 = 25%). For fire, the damage that makes ignition certain; less gives a chance.").defineInRange("healthShare", 0.25, 0.01, 100.0);
        STATUS_RESISTANCE = b.comment("How much more damage the same status needs right after it was applied (1 = twice as much). Not for fire.").defineInRange("resistanceAfterStatus", 1.0, 0.0, 100.0);
        STATUS_RESISTANCE_SECONDS = b.comment("Seconds until that extra resistance has faded.").defineInRange("resistanceSeconds", 14.0, 0.0, 600.0);
        seconds(b, Element.COLD, "slowSeconds", "Seconds of Slowness from cold damage.", 4);
        seconds(b, Element.FIRE, "igniteSeconds", "Seconds a target burns from fire damage.", 4);
        seconds(b, Element.HOLY, "glowSeconds", "Seconds of Glowing from holy damage.", 8);
        seconds(b, Element.TOXIC, "poisonSeconds", "Seconds of Poison from toxic damage.", 6);
        seconds(b, Element.MAGIC, "witherSeconds", "Seconds of Wither from magic damage.", 6);
        seconds(b, Element.LACERATION, "bleedSeconds", "Seconds of bleeding from lacerating damage.", 5);
        seconds(b, Element.PLASMA, "meltdownSeconds", "Seconds of Meltdown from plasma damage.", 6);
        seconds(b, Element.CONCUSSION, "concussionSeconds", "Seconds of concussion from explosions. Mobs can do nothing meanwhile; bosses and players are slowed.", 2);
        BURN_SHARE = b.comment("Damage per second of burning, as a share of the fire hit that ignited (0.2 = 20%). Never below 1, the damage of ordinary fire.").defineInRange("burnShare", 0.2, 0.0, 10.0);
        BLEED_SHARE = b.comment("Damage per second of bleeding, as a share of all the damage that filled the bar (0.05 = 5%). Never below 1.").defineInRange("bleedShare", 0.05, 0.0, 10.0);
        BLEED_MOVING = b.comment("What that damage is multiplied by while the target moves.").defineInRange("bleedMovingMultiplier", 2.0, 1.0, 100.0);
        MELTDOWN_DAMAGE = b.comment("How much more damage a melting target takes from everything, per level of Meltdown (0.15 = 15%). It also loses half its armor per level.").defineInRange("meltdownExtraDamage", 0.15, 0.0, 10.0);
        CONCUSSION_WEAKENS = b.comment("How much less damage a concussed creature deals (0.25 = 25%).").defineInRange("concussionWeakens", 0.25, 0.0, 1.0);
        STRIKE_SHARE = b.comment("Damage of the strike that lightning damage calls down, as a share of the hit that called it (0.5 = 50%).").defineInRange("strikeShare", 0.5, 0.0, 10.0);
        STRIKE_MIN_DAMAGE = b.comment("The least damage a strike deals. 5 is what a lightning bolt deals. With 0 here and in strikeShare there are no strikes.").defineInRange("strikeMinDamage", 5.0, 0.0, 1000.0);
        STRIKE_RADIUS = b.comment("Enemies within this many blocks of the target are struck too (0 = only the target).").defineInRange("strikeRadius", 3.0, 0.0, 32.0);
        STATUS_ON_PLAYERS = b.comment("Whether damage to players leaves statuses too.").define("affectsPlayers", true);
        HOLY_CRIT = b.comment("What holy damage to the undead is multiplied by. With Apothic Attributes, the attacker's critical damage counts if it is higher.").defineInRange("holyCritMultiplier", 1.5, 1.0, 100.0);
        HOLY_HEALS_PLAYERS = b.comment("Whether holy hits heal other players when neither is on a team. Turn it off for PvP. Players on teams heal only their own team.").define("holyHealsPlayers", true);
        b.pop();

        b.push("mana");
        MANA_DRAIN_HEALTH_CAP = b.comment("Drain talents count at most this much of a dead mob's max health, so bosses do not fill you at once.").defineInRange("drainHealthCap", 100.0, 0.0, 100_000.0);
        MANA_DRAIN_SPAWNER = b.comment("Mana and Source from mobs that came from a spawner, compared to others (0.25 = a quarter).").defineInRange("drainFromSpawnerMobs", 0.25, 0.0, 1.0);
        MANA_FEED_PER_DAMAGE = b.comment("Mana that Arcana Feed I takes per round for each point of the round's damage. The data map scorched_skills:arcana_ammo multiplies this for each type of ammo.").defineInRange("arcanaFeedManaPerDamage", 0.5, 0.0, 1000.0);
        MANA_FEED_LESS_PER_LEVEL = b.comment("How much less each further level of Arcana Feed costs (0.25 = 25% of the first level's cost). The cost never drops below a tenth.").defineInRange("arcanaFeedLessPerLevel", 0.25, 0.0, 1.0);
        REACTIVE_GUN_SECONDS = b.comment("Seconds a player waits between two spells cast by a gun with Ars Nouveau's Reactive I. Divided by the level, so Reactive IV waits a quarter of this.").defineInRange("reactiveGunSeconds", 4.0, 0.0, 600.0);
        EXO_SUIT_ENERGY_PER_MANA = b.comment("Energy (FE) that a Soul ExoSuit Core makes from each point of its wearer's mana. The jetpack uses 80 per second.").defineInRange("exoSuitEnergyPerMana", 10.0, 0.1, 10_000.0);
        b.pop();

        b.push("scopes");
        SEEKER_MANA = b.comment("Mana per second a Seeker Scope takes while its user aims. Ars Nouveau gives back about 5 per second without gear.").defineInRange("seekerMana", 10.0, 0.0, 10_000.0);
        SEEKER_RANGE = b.comment("How far, in blocks, a Seeker Scope highlights creatures.").defineInRange("seekerRange", 64.0, 1.0, 512.0);
        SEEKER_THROUGH_WALLS = b.comment("Whether a Seeker Scope also highlights creatures behind walls. Turn it off for PvP.").define("seekerThroughWalls", true);
        NIGHTWATCH_MANA = b.comment("Mana per second a Nightwatch Scope takes while its user aims.").defineInRange("nightwatchMana", 7.0, 0.0, 10_000.0);
        b.pop();

        b.push("soul_core");
        CORE_HEALTH = b.comment("Health of a Soul Core (Mark I) without upgrades.").defineInRange("health", 100.0, 1.0, 30000.0);
        CORE_HEALTH_2 = b.comment("Health of a Soul Core Mark II without upgrades.").defineInRange("healthMark2", 250.0, 1.0, 30000.0);
        CORE_HEALTH_3 = b.comment("Health of a Soul Core Mark III without upgrades.").defineInRange("healthMark3", 500.0, 1.0, 30000.0);
        CORE_OUTPUT = List.of(
                b.comment("Source per second a Soul Core (Mark I) can give to all its machines together (0 = no limit).").defineInRange("sourceOutputMark1", 100.0, 0.0, 30000.0),
                b.comment("The same for a Mark II.").defineInRange("sourceOutputMark2", 200.0, 0.0, 30000.0),
                b.comment("The same for a Mark III.").defineInRange("sourceOutputMark3", 400.0, 0.0, 30000.0));
        CORE_ARMOR_HEALTH = b.comment("Extra health from each Armor Upgrade.").defineInRange("healthPerArmorUpgrade", 50.0, 0.0, 5000.0);
        CORE_ARMOR = b.comment("Damage each Armor Upgrade takes off every hit.").defineInRange("armorPerArmorUpgrade", 1.0, 0.0, 1000.0);
        FUEL_EFFICIENCY = b.comment("Base efficiency of every Soul Core: multiplies the Source it gets from gems and liquid Source (2 = twice).").defineInRange("fuelEfficiency", 1.0, 0.01, 1000.0);
        CORE_EFFICIENCY = b.comment("Extra Source from fuel with an Efficiency Upgrade (0.25 = 25%).").defineInRange("efficiencyUpgradeBonus", 0.25, 0.0, 100.0);
        CORE_REPAIR = b.comment("Health each Repair Upgrade restores per second while the core works.").defineInRange("repairPerSecond", 1.0, 0.0, 1000.0);
        CORE_REPAIR_COST = b.comment("Source a Repair Upgrade spends per point of health.").defineInRange("repairSourcePerHealth", 10.0, 0.0, 10000.0);
        CORE_REPAIR_PER_GEM = b.comment("Health restored by using a source gem on a damaged core.").defineInRange("repairPerGem", 25.0, 0.0, 30000.0);
        SHIELD_UPKEEP = b.comment("Source per second a core spends to shield a vehicle. Cores that are not on a vehicle spend none.").defineInRange("shieldSourcePerSecond", 5.0, 0.0, 10000.0);
        LINK_RANGE = b.comment("How many blocks away a Soul Link still reaches its core.").defineInRange("linkRange", 64.0, 1.0, 1024.0);
        HULL_FLAT_PER_HARDNESS = b.comment("Damage taken off a hit on the hull for each point of the hit block's hardness. Hardness counts up to 10.").defineInRange("hitLessPerHardness", 0.7, 0.0, 100.0);
        HULL_SHARE_PER_HARDNESS = b.comment("Then, the share taken off for each point of hardness (0.05 = 5%).").defineInRange("hitShareLessPerHardness", 0.05, 0.0, 1.0);
        BLAST_ON_SOFT_HULL = b.comment("How much more explosions hurt a core through blocks of no hardness (2 = twice).").defineInRange("blastOnSoftHull", 2.0, 0.0, 100.0);
        BLAST_LESS_PER_HARDNESS = b.comment("How much that drops for each point of hardness.").defineInRange("blastLessPerHardness", 0.15, 0.0, 10.0);
        SOURCE_PER_GEM = b.comment("Source a Soul Core gets from one of Ars Nouveau's source gems. It takes 500 Source to make one there.").defineInRange("sourcePerSourceGem", 500, 1, 1_000_000);
        SOURCE_PER_MANA = b.comment("Source a Soul Core gets for each point of mana of the player linked to it.").defineInRange("sourcePerMana", 1.0, 0.01, 1000.0);
        CORE_FRIENDLY_FIRE = b.comment("Whether a core's owner, their team and the linked player can hurt it.").define("friendlyFire", false);
        MOBS_TARGET_VEHICLES = b.comment("Whether monsters attack vehicles with a working core.").define("mobsAttackVehicles", true);
        b.pop();

        b.push("machines");
        SOURCE_RANGE = b.comment("Blocks within which machines and weapons draw Source from Soul Cores and Source Jars. On a vehicle they reach all of them on board.").defineInRange("sourceRange", 10, 1, 32);
        DYNO_SPEED = b.comment("Speed of an Arcana Dyno, in RPM. Create's own limit is 256.").defineInRange("dynoSpeed", 64.0, 1.0, 256.0);
        DYNO_STRESS = b.comment("Stress capacity (SU) an Arcana Dyno provides at that speed.").defineInRange("dynoStress", 2048.0, 1.0, 1000000.0);
        DYNO_SOURCE = b.comment("Source per second a running Dyno uses.").defineInRange("dynoSourcePerSecond", 5.0, 0.0, 10000.0);
        COMBUSTER_SOURCE = b.comment("Source per second a burning Arcana Combuster uses.").defineInRange("combusterSourcePerSecond", 10.0, 0.0, 10000.0);
        SUPERHEAT_SOURCE = b.comment("Source per second it uses to superheat, when its Soul Core has a Superheat Upgrade.").defineInRange("superheatSourcePerSecond", 30.0, 0.0, 10000.0);
        EXTRACTOR_RATE = b.comment("Liquid Source (mB) an Arcana Extractor takes from a leyline per second, at 64 RPM or on Source.").defineInRange("extractorRate", 50.0, 1.0, 100000.0);
        EXTRACTOR_STRESS = b.comment("Stress impact of an Extractor per RPM (8 = 512 SU at 64 RPM).").defineInRange("extractorStress", 8.0, 0.0, 10000.0);
        EXTRACTOR_SOURCE = b.comment("Source per second an Extractor uses when no rotation drives it.").defineInRange("extractorSourcePerSecond", 10.0, 0.0, 10000.0);
        EXTRACTOR_HEALTH = b.comment("How much damage from monsters an Extractor takes before it breaks. On a vehicle with a working Soul Core the core takes it.").defineInRange("extractorHealth", 100.0, 1.0, 30000.0);
        RIG_SIZE = b.comment("How many Extractors an Extractor in a complete Soul Iron frame is worth: it does the work of this many, for the power of as many, with as much more tank and health.").defineInRange("rigSize", 4.0, 1.0, 64.0);
        FRENZY_RADIUS = b.comment("Monsters within this many blocks of a working Extractor go into a frenzy and attack it (0 = never).").defineInRange("frenzyRadius", 24.0, 0.0, 128.0);
        COLLECTOR_SHARE = b.comment("Liquid Source (mB) a Soul Collector makes from a death, for each point of the dead's max health. The limits in the mana section count too.").defineInRange("collectorSourcePerHealth", 2.0, 0.0, 100.0);
        COLLECTOR_RADIUS = b.comment("How many blocks away a Soul Collector reaches.").defineInRange("collectorRadius", 8.0, 1.0, 64.0);
        PYLON_RADIUS = b.comment("How many blocks away it reaches with four pylons around it.").defineInRange("pylonRadius", 16.0, 1.0, 128.0);
        REFINER_SOURCE = b.comment("Source per second a working Arcana Refiner uses.").defineInRange("refinerSourcePerSecond", 20.0, 0.0, 10000.0);
        REFINER_RATE = b.comment("Arcanojet (mB) an Arcana Refiner makes per second. A single thruster of Create Propulsion burns 16 at full throttle.").defineInRange("refinerRate", 20.0, 2.0, 10000.0);
        REFINERY_SOURCE = b.comment("Source per second a working Arcanojet Refinery uses.").defineInRange("refinerySourcePerSecond", 80.0, 0.0, 10000.0);
        REFINERY_INTAKE = b.comment("Arcanojet (mB) an Arcanojet Refinery turns into superheat Arcanojet per second.").defineInRange("refineryIntake", 40.0, 2.0, 10000.0);
        REFINERY_RATE = b.comment("Superheat Arcanojet (mB) it makes from that.").defineInRange("refineryRate", 30.0, 2.0, 10000.0);
        KEEL_WEIGHT_PER_SOURCE = b.comment("Weight a Lift Keel of three blocks holds up for 1 Source per second. Most blocks weigh 1. Each further keel block on the vehicle adds a third of the cost.").defineInRange("liftKeelWeightPerSource", 5.0, 0.01, 1000000.0);
        KEEL_CAPACITY = b.comment("The most weight each block of a Lift Keel carries. All on a vehicle share it.").defineInRange("liftKeelCapacityPerBlock", 100.0, 1.0, 1000000.0);
        KEEL_SPEED = b.comment("The most blocks per second at which a Lift Keel raises and lowers its vehicle.").defineInRange("liftKeelSpeed", 4.0, 0.1, 20.0);
        KEEL_HEIGHT = b.comment("Blocks above sea level that each Lift Keel block on a vehicle adds to the height it reaches with a full redstone signal.").defineInRange("liftKeelHeightPerBlock", 10.0, 0.1, 1000.0);
        SKID_SOURCE = b.comment("Source per second a Hover Skid uses.").defineInRange("hoverSkidSourcePerSecond", 5.0, 0.0, 10000.0);
        SKID_CAPACITY = b.comment("The most weight one Hover Skid carries. Several on a vehicle share it.").defineInRange("hoverSkidCapacity", 60.0, 1.0, 1000000.0);
        SKID_HEIGHT = b.comment("Blocks above the ground at which a Hover Skid floats without a redstone signal. A signal sets 1 to 4 blocks.").defineInRange("hoverSkidHeight", 2.0, 1.0, 4.0);
        BARRIER_SOURCE = b.comment("Source per second a Barrier Projector uses to hold up its wall.").defineInRange("barrierSourcePerSecond", 10.0, 0.0, 10000.0);
        BARRIER_RECHARGE_SOURCE = b.comment("Source per second it uses while its wall recovers health.").defineInRange("barrierRechargeSourcePerSecond", 40.0, 0.0, 10000.0);
        BARRIER_RECHARGE = b.comment("Health per second the wall recovers, starting 3 seconds after the last hit.").defineInRange("barrierRechargePerSecond", 5.0, 0.0, 10000.0);
        BARRIER_HEALTH = b.comment("Health of a Barrier Projector's wall.").defineInRange("barrierHealth", 100.0, 1.0, 1000000.0);
        BARRIER_DOWN_SECONDS = b.comment("Seconds the wall stays down after it broke. It comes back with a quarter of its health.").defineInRange("barrierDownSeconds", 10, 0, 3600);
        INTERCEPTOR_SOURCE = b.comment("Source an Interceptor uses per shot. It fires at most once a second.").defineInRange("interceptorSourcePerShot", 20.0, 0.0, 10000.0);
        INTERCEPTOR_RANGE = b.comment("Blocks within which an Interceptor shoots down rockets, grenades and fireballs.").defineInRange("interceptorRange", 16.0, 1.0, 64.0);
        REPEATER_SOURCE = b.comment("Source per second a Soul Repeater uses while it fires.").defineInRange("repeaterSourcePerSecond", 30.0, 0.0, 10000.0);
        REPEATER_DAMAGE = b.comment("Damage of each of a Soul Repeater's bolts. It fires five per second.").defineInRange("repeaterDamage", 5.0, 0.0, 10000.0);
        REPEATER_RANGE = b.comment("Blocks a Soul Repeater's bolts fly.").defineInRange("repeaterRange", 48.0, 1.0, 256.0);
        LANCE_SOURCE = b.comment("Source per second an Arcana Lance uses during the three seconds it charges.").defineInRange("lanceSourcePerSecond", 80.0, 0.0, 10000.0);
        LANCE_DAMAGE = b.comment("Damage of an Arcana Lance's beam. Armor doesn't lower it, nor does a hard hull. A Soul Core's armor does.").defineInRange("lanceDamage", 60.0, 0.0, 10000.0);
        LANCE_RANGE = b.comment("Blocks an Arcana Lance's beam reaches.").defineInRange("lanceRange", 96.0, 1.0, 256.0);
        LANCE_CONE = b.comment("Degrees a gunner can aim an Arcana Lance away from straight ahead.").defineInRange("lanceCone", 20.0, 0.0, 80.0);
        MORTAR_SOURCE = b.comment("Source per second a Gravity Mortar uses during the three seconds it loads a shell.").defineInRange("mortarSourcePerSecond", 40.0, 0.0, 10000.0);
        MORTAR_POWER = b.comment("Power of a Gravity Mortar's burst. TNT has 4.").defineInRange("mortarPower", 3.0, 0.0, 20.0);
        FIRE_CONTROL_SOURCE = b.comment("Source per second a Fire Control uses while someone sits at it.").defineInRange("fireControlSourcePerSecond", 5.0, 0.0, 10000.0);
        FIRE_CONTROL_RANGE = b.comment("Blocks within which a Fire Control reaches weapons that are not on a vehicle. On a vehicle it reaches all of them.").defineInRange("fireControlRange", 16.0, 1.0, 128.0);
        VEIL_SOURCE = b.comment("Source per second a Veil Projector uses.").defineInRange("veilSourcePerSecond", 20.0, 0.0, 10000.0);
        VEIL_NOTICE = b.comment("The share of the usual distance from which mobs notice a veiled vehicle and those on board.").defineInRange("veilNoticeDistance", 0.25, 0.0, 1.0);
        VEIL_REVEALED_SECONDS = b.comment("Seconds a veil drops for when someone on board fires or a thruster burns superheat fuel.").defineInRange("veilRevealedSeconds", 10, 0, 3600);
        b.pop();

        b.push("leylines");
        LEYLINE_CAPACITY = b.comment("Liquid Source (mB) in a whole leyline, however long it is. The default runs 9 Combusters without superheat, a full boiler, for 24 hours. A leyline that was already tapped keeps what it has. How often leylines appear is set by the placed features scorched_skills:arcane_leyline (surface) and scorched_skills:buried_leyline in a data pack.").defineInRange("capacity", 7_776_000, 1, 1_000_000_000);
        LEYLINE_SHARD_EVERY = b.comment("An Arcana Extractor gives a Leyline Shard each time it has drawn this much liquid Source, in mB (0 = never).").defineInRange("shardEvery", 90_000, 0, 1_000_000_000);
        b.pop();

        b.comment("With Apotheosis: what its world tiers decide. The guns of each tier are in data/scorched_skills/scorched_skills/mob_arsenal, and the extra health in data/scorched_skills/tier_augments, for data packs to change.").push("world_tiers");
        MOB_GUNS_BY_WORLD_TIER = b.comment("Whether the world tier of the nearest player decides which guns mobs carry. Otherwise it is that player's best gun so far, as in Scorched Guns. How many mobs carry guns is set in Scorched Guns' config.").define("mobGunsByWorldTier", true);
        PREVIOUS_TIER_GUNS = b.comment("The share of gun mobs that carry guns of the world tier below.").defineInRange("previousTierGuns", 0.25, 0.0, 1.0);
        INVADER_GUN_CHANCE = b.comment("Chance that an Invader of a kind that can use guns carries one of its world tier's best (1.0 = always).").defineInRange("invaderGunChance", 1.0, 0.0, 1.0);
        RAIDS_BY_WORLD_TIER = b.comment("Whether the world tier decides how strong the raids of Scorched Guns are that come at night. Otherwise it is the player's best gun so far.").define("raidsByWorldTier", true);
        LOWEST_TIER_RANGE = b.comment("Mobs and raids go by the player in the lowest world tier within this many blocks, to protect new players among experienced ones (0 = always by the nearest player, as in Apotheosis).").defineInRange("lowestTierRange", 48.0, 0.0, 512.0);
        b.pop();

        b.comment("Traits that some mobs have with Apotheosis, by world tier. How many mobs have them, and which, is in data/scorched_skills/tier_augments, for data packs to change.").push("mob_traits");
        MOB_TRAITS = b.comment("Whether new mobs can have traits.").define("enabled", true);
        PLATED_ARMOR = b.comment("Plated: extra armor. A Meltdown halves it.").defineInRange("platedArmor", 10.0, 0.0, 30.0);
        SWIFT_SPEED = b.comment("Swift: extra speed (0.3 = 30% faster). Slowness makes up for it.").defineInRange("swiftSpeed", 0.3, 0.0, 5.0);
        REGENERATING_SHARE = b.comment("Regenerating: the share of its max health a mob heals per second while it is not bleeding.").defineInRange("regeneratingShare", 0.02, 0.0, 1.0);
        SHIELD_SHARE = b.comment("Shielded: how strong the shield is, as a share of the mob's max health.").defineInRange("shieldShare", 0.25, 0.0, 10.0);
        SHIELD_SECONDS = b.comment("Shielded: seconds without damage until the shield is back.").defineInRange("shieldSeconds", 8.0, 0.0, 600.0);
        BLINK_SECONDS = b.comment("Blinking: seconds between two teleports.").defineInRange("blinkSeconds", 4.0, 0.0, 600.0);
        WARDED_REDUCTION = b.comment("Warded: how much less damage it takes from attackers that are far away (0.9 = 90% less).").defineInRange("wardedReduction", 0.9, 0.0, 1.0);
        WARDED_RANGE = b.comment("Warded: blocks within which attackers deal full damage.").defineInRange("wardedRange", 8.0, 0.0, 256.0);
        THICK_SKIN_REDUCTION = b.comment("Thick-Skinned: how much less damage it takes from projectiles that do not hit its head.").defineInRange("thickSkinReduction", 0.6, 0.0, 1.0);
        VOLATILE_DAMAGE = b.comment("Volatile: damage in the middle of the explosion after its death. At the edge it is half.").defineInRange("volatileDamage", 16.0, 0.0, 1000.0);
        VOLATILE_RADIUS = b.comment("Volatile: blocks the explosion reaches.").defineInRange("volatileRadius", 4.0, 0.5, 32.0);
        COMMANDING_REDUCTION = b.comment("Commanding: how much less damage the other enemies around it take.").defineInRange("commandingReduction", 0.5, 0.0, 1.0);
        COMMANDING_RANGE = b.comment("Commanding: blocks within which it protects them.").defineInRange("commandingRange", 8.0, 0.0, 64.0);
        ENRAGED_BELOW = b.comment("Enraged: the share of its health below which the rage starts.").defineInRange("enragedBelow", 0.5, 0.0, 1.0);
        ENRAGED_SPEED = b.comment("Enraged: extra speed during the rage.").defineInRange("enragedSpeed", 0.4, 0.0, 5.0);
        ENRAGED_DAMAGE = b.comment("Enraged: extra damage during the rage, with guns too.").defineInRange("enragedDamage", 0.5, 0.0, 10.0);
        LEECHING_SHARE = b.comment("Leeching: the share of its max health it heals when it hurts someone, at most once a second.").defineInRange("leechingShare", 0.1, 0.0, 1.0);
        b.pop();

        SPEC = b.build();
    }

    private static void seconds(ModConfigSpec.Builder b, Element element, String name, String comment, double seconds) {
        STATUS_SECONDS.put(element, b.comment(comment).defineInRange(name, seconds, 0.0, 600.0));
    }

    private SkillsConfig() {}
}
