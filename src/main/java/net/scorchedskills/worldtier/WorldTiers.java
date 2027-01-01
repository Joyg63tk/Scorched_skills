package net.scorchedskills.worldtier;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.EntityGetter;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.SkillsConfig;
import top.ribs.scguns.ScorchedGuns;
import top.ribs.scguns.config.GunMobValues;
import top.ribs.scguns.config.GunnerMobSpawner;
import top.ribs.scguns.config.RaidConfig;
import top.ribs.scguns.entity.player.PlayerGunProgression;
import top.ribs.scguns.entity.raid.ActiveRaid;
import top.ribs.scguns.entity.raid.RaidManager;
import top.ribs.scguns.init.ModTags;
import top.ribs.scguns.item.GunItem;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.ToIntFunction;

/**
 * Apotheosis' world tiers decide which guns mobs carry and which raids of Scorched Guns come at night.
 * Nothing here needs Apotheosis: without it there are no tiers, and Scorched Guns goes by the player's best gun.
 */
@EventBusSubscriber(modid = ScorchedSkills.MODID)
public final class WorldTiers {
    /** Illagers bring their own western guns in Haven and whatever the world tier gives other mobs after that. */
    public static final TagKey<EntityType<?>> FOLLOWS_WORLD_TIER = TagKey.create(Registries.ENTITY_TYPE, ScorchedSkills.id("follows_world_tier"));

    /** How Apotheosis marks an Invader. */
    public static final String INVADER = "apoth.boss";
    private static final String RAID_BOSS = "RaidBoss";
    private static final String GUNNER_CHECKED = "scguns:GunnerChecked";
    private static final double RAID_WIN_RANGE = 64;

    /** Set by the Apotheosis integration: a player's world tier, 0 (Haven) to 4 (Pinnacle). */
    private static ToIntFunction<Player> source;

    /** Set by the Apotheosis integration: what each winner of a raid gets besides the leader's loot. */
    private static Consumer<ServerPlayer> raidReward = player -> {};

    private WorldTiers() {}

    public static void raidReward(Consumer<ServerPlayer> reward) {
        raidReward = reward;
    }

    public static void source(ToIntFunction<Player> tierOf) {
        source = tierOf;
    }

    /** The player's world tier if it decides mob guns, or -1 if Scorched Guns decides. */
    public static int forMobGuns(Player player) {
        return source != null && SkillsConfig.MOB_GUNS_BY_WORLD_TIER.get() ? source.applyAsInt(player) : -1;
    }

    /**
     * Whose world tier counts for a mob at this place: of the players nearby the one in the lowest tier, so that a
     * friend in a high tier does not bring their enemies to a new player. The nearest player if nobody is in a lower one.
     */
    public static Player whoseTier(EntityGetter level, double x, double y, double z, Player nearest) {
        return lowestTier(level.players(), x, y, z, nearest);
    }

    public static Player lowestTier(List<? extends Player> players, double x, double y, double z, Player nearest) {
        // Mobs also spawn before a world's config is there.
        if (nearest == null || source == null || !SkillsConfig.SPEC.isLoaded()) return nearest;
        double range = SkillsConfig.LOWEST_TIER_RANGE.get();
        Player lowest = nearest;
        for (Player p : players) {
            if (p.isAlive() && !p.isSpectator() && p.distanceToSqr(x, y, z) <= range * range
                    && source.applyAsInt(p) < source.applyAsInt(lowest)) lowest = p;
        }
        return lowest;
    }

    /** The level of the raids that can come for the player. No raids come before their first gun. */
    public static int raidLevel(Player player, int byGuns) {
        if (byGuns <= 0 || source == null || !SkillsConfig.RAIDS_BY_WORLD_TIER.get()) return byGuns;
        return source.applyAsInt(whoseTier(player.level(), player.getX(), player.getY(), player.getZ(), player)) + 1;
    }

    /** Scorched Guns has no raids of level 5 yet, and would then pick any raid down to the Redcoats. */
    public static int highestRaidLevel(int level) {
        while (level > 1 && RaidConfig.getRaidsAtLevel(level).isEmpty()) level--;
        return level;
    }

    /** Invaders, and the leaders of Scorched Guns' raids. */
    public static boolean isLeader(LivingEntity mob) {
        return mob.getPersistentData().getBoolean(INVADER) || mob.getTags().contains(RAID_BOSS);
    }

    /** Gives a mob that Scorched Guns chose as a gunner a gun of the world tier. Returns whether that was decided here. */
    public static boolean armGunner(PathfinderMob mob, Player nearest) {
        Player player = whoseTier(mob.level(), mob.getX(), mob.getY(), mob.getZ(), nearest);
        int tier = forMobGuns(player);
        if (tier < 0) return false;
        RandomSource random = mob.getRandom();
        int from = tier > 0 && random.nextDouble() < SkillsConfig.PREVIOUS_TIER_GUNS.get() ? tier - 1 : tier;
        MobArsenal.Arsenal arsenal = MobArsenal.get(from);
        boolean elite = GunMobValues.elitesEnabled && random.nextDouble() < GunMobValues.getEliteChance(mob.level().getDifficulty());
        List<Item> guns = elite ? arsenal.eliteGuns() : arsenal.guns();
        if (tier == 0) {
            // A new player meets no gunners before their first gun, and no better guns than they have had.
            int best = PlayerGunProgression.get(player).getCurrentTier().ordinal();
            guns = guns.stream().filter(gun -> gunTier(gun) <= best).toList();
        }
        if (guns.isEmpty()) return true;
        giveGun(mob, guns.get(random.nextInt(guns.size())), arsenal.aiDifficulty() + (elite ? 1 : 0), arsenal.dropChance());
        if (elite) {
            arsenal.eliteArmor().forEach((slot, armor) -> {
                mob.setItemSlot(slot, new ItemStack(armor));
                mob.setDropChance(slot, arsenal.dropChance() / 2);
            });
        }
        GunnerMobSpawner.reassessWeaponGoal(mob);
        return true;
    }

    private static int gunTier(Item gun) {
        var tier = ScorchedGuns.TIERED_WEAPON_CONFIG.getTierForItem(BuiltInRegistries.ITEM.getKey(gun).toString());
        if (tier != null) return tier.ordinal();
        PlayerGunProgression owner = new PlayerGunProgression();
        owner.checkAndUpdateFromItem(new ItemStack(gun));
        return owner.getCurrentTier().ordinal();
    }

    /** Called while Apotheosis equips an Invader, so that the gun can get affixes like the rest of its gear. */
    public static void armInvader(Mob mob, int tier, RandomSource random) {
        if (!(mob instanceof PathfinderMob) || !mob.getType().is(ModTags.Entities.GUNNER) || !GunMobValues.enabled
                || random.nextDouble() >= SkillsConfig.INVADER_GUN_CHANCE.get()) return;
        MobArsenal.Arsenal arsenal = MobArsenal.get(tier);
        List<Item> guns = arsenal.eliteGuns().isEmpty() ? arsenal.guns() : arsenal.eliteGuns();
        if (guns.isEmpty()) return;
        giveGun(mob, guns.get(random.nextInt(guns.size())), arsenal.aiDifficulty() + 1, arsenal.dropChance());
    }

    /** The marks are the ones Scorched Guns leaves: its AI needs them, and mob guns hurt less than a player's. */
    private static void giveGun(Mob mob, Item item, int aiDifficulty, float dropChance) {
        ItemStack gun = new ItemStack(item);
        if (item instanceof GunItem gunItem) {
            CompoundTag tag = gun.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
            tag.putInt("AmmoCount", Math.max(1, gunItem.getModifiedGun(gun).getReloads().getMaxAmmo()));
            tag.putBoolean("scguns:MobGun", true);
            gun.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        }
        mob.setItemSlot(EquipmentSlot.MAINHAND, gun);
        mob.setDropChance(EquipmentSlot.MAINHAND, dropChance);
        mob.getPersistentData().putBoolean("scguns:GunnerMob", true);
        mob.getPersistentData().putInt("scguns:GunnerAiDifficulty", Math.max(1, aiDifficulty));
    }

    /** Scorched Guns arms mobs as they enter the world, and would take away what Invaders and raiders already hold. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide || !(event.getEntity() instanceof PathfinderMob mob)) return;
        if (isLeader(mob) || mob.getTags().contains("RaidHenchman")) mob.getPersistentData().putBoolean(GUNNER_CHECKED, true);
    }

    /** Winning a raid counts for everyone near its leader, and for whoever made the kill. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onDeath(LivingDeathEvent event) {
        LivingEntity boss = event.getEntity();
        if (!(boss.level() instanceof net.minecraft.server.level.ServerLevel level) || !boss.getTags().contains(RAID_BOSS)) return;
        for (ActiveRaid raid : RaidManager.get(level).getActiveRaids()) {
            if (!boss.getUUID().equals(raid.getBossUUID()) || raid.getRaidLevel() == null) continue;
            Set<ServerPlayer> winners = new HashSet<>(level.getPlayers(p -> !p.isSpectator() && p.distanceToSqr(boss) <= RAID_WIN_RANGE * RAID_WIN_RANGE));
            if (event.getSource().getEntity() instanceof ServerPlayer killer) winners.add(killer);
            winners.forEach(p -> {
                raidReward.accept(p);
                RaidWonTrigger.INSTANCE.get().trigger(p, raid.getRaidLevel());
            });
        }
    }
}
