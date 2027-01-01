package net.scorchedskills.gametest;

import com.mojang.authlib.GameProfile;
import dev.shadowsoffire.apotheosis.Apoth;
import dev.shadowsoffire.apotheosis.affix.AffixHelper;
import dev.shadowsoffire.apotheosis.mobs.registries.InvaderRegistry;
import dev.shadowsoffire.apotheosis.tiers.GenContext;
import dev.shadowsoffire.apotheosis.tiers.WorldTier;
import dev.shadowsoffire.apotheosis.tiers.augments.TierAugment;
import dev.shadowsoffire.apotheosis.tiers.augments.TierAugmentRegistry;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.scorchedskills.compat.apotheosis.EnemyHealthAugment;
import net.scorchedskills.compat.apotheosis.MobTraitsAugment;
import net.scorchedskills.worldtier.MobArsenal;
import net.scorchedskills.worldtier.MobTrait;
import net.scorchedskills.worldtier.MobTraits;
import net.scorchedskills.worldtier.WorldTiers;
import top.ribs.scguns.config.GunnerMobSpawner;
import top.ribs.scguns.config.RaidConfig;
import top.ribs.scguns.entity.player.PlayerGunProgression;
import top.ribs.scguns.entity.raid.ActiveRaid;
import top.ribs.scguns.entity.raid.RaidManager;
import top.ribs.scguns.item.GunItem;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** The world tier checks that need Apotheosis (see WorldTierGameTests). */
final class WorldTierChecks {
    private WorldTierChecks() {}

    private static void none(GameTestHelper t, List<String> problems) {
        t.assertTrue(problems.isEmpty(), String.join("; ", problems));
        t.succeed();
    }

    private static FakePlayer inTier(GameTestHelper t, WorldTier tier) {
        FakePlayer p = new FakePlayer(t.getLevel(), new GameProfile(UUID.randomUUID(), "tester"));
        p.setPos(t.absoluteVec(new Vec3(2, 2, 2)));
        p.setData(Apoth.Attachments.WORLD_TIER, tier);
        return p;
    }

    private static Set<Item> arsenal(int tier) {
        Set<Item> all = new HashSet<>(MobArsenal.get(tier).guns());
        all.addAll(MobArsenal.get(tier).eliteGuns());
        return all;
    }

    static void mobGunsFollowTheWorldTier(GameTestHelper t) {
        List<String> problems = new ArrayList<>();
        for (WorldTier tier : WorldTier.values()) {
            FakePlayer p = inTier(t, tier);
            // Away from the players of other tests, whose tiers would count.
            p.setPos(p.position().add(0, 200, 0));
            int i = tier.ordinal();
            if (tier == WorldTier.HAVEN) {
                Zombie early = EntityType.ZOMBIE.create(t.getLevel());
                for (int n = 0; n < 20; n++) WorldTiers.armGunner(early, p);
                if (!early.getMainHandItem().isEmpty()) problems.add("gunners come before the player's first gun");
                PlayerGunProgression progress = PlayerGunProgression.get(p);
                progress.setTier(PlayerGunProgression.GunTier.ANTIQUE);
                PlayerGunProgression.save(p, progress);
            }
            int current = 0;
            for (int n = 0; n < 200; n++) {
                Zombie mob = EntityType.ZOMBIE.create(t.getLevel());
                if (!WorldTiers.armGunner(mob, p)) problems.add(tier + " does not decide");
                Item gun = mob.getMainHandItem().getItem();
                if (arsenal(i).contains(gun)) current++;
                else if (i == 0 || !arsenal(i - 1).contains(gun)) problems.add(gun + " in " + tier);
                if (i == 0 && gun == BuiltIn.item("scguns:callwell")) problems.add("a better gun than the player's in Haven");
                if (!GunnerMobSpawner.hasGunAttackGoal(mob)) problems.add(gun + " is held but not used");
            }
            if (i > 0 && (current < 110 || current > 190)) problems.add(current + " of 200 guns are of " + tier);
            if (WorldTiers.raidLevel(p, 2) != i + 1 || WorldTiers.raidLevel(p, 0) != 0) problems.add("raid level in " + tier);
        }
        none(t, problems);
    }

    static void newPlayersAreProtected(GameTestHelper t) {
        FakePlayer veteran = inTier(t, WorldTier.PINNACLE), rookie = inTier(t, WorldTier.HAVEN), equal = inTier(t, WorldTier.PINNACLE);
        Vec3 mob = veteran.position();
        rookie.setPos(mob.add(40, 0, 0));
        var all = List.of(veteran, equal, rookie);
        t.assertTrue(WorldTiers.lowestTier(all, mob.x, mob.y, mob.z, veteran) == rookie, "the new player nearby is not protected");
        rookie.setPos(mob.add(60, 0, 0));
        t.assertTrue(WorldTiers.lowestTier(all, mob.x, mob.y, mob.z, veteran) == veteran, "a far player counts, or not the nearest of equals");
        t.succeed();
    }

    static void invadersCarryGuns(GameTestHelper t) {
        List<String> problems = new ArrayList<>();
        List<Mob> spawned = new ArrayList<>();
        List<Item> guns = new ArrayList<>();
        boolean affixed = false;
        for (String type : List.of("zombie", "skeleton", "bogged", "vindicator", "piglin_brute", "enderman")) {
            String folder = type.startsWith("piglin") ? "the_nether/" : "overworld/";
            var invader = InvaderRegistry.INSTANCE.getValue(ResourceLocation.fromNamespaceAndPath("apotheosis", folder + type));
            for (WorldTier tier : List.of(WorldTier.FRONTIER, WorldTier.ASCENT, WorldTier.SUMMIT, WorldTier.PINNACLE)) {
                GenContext ctx = GenContext.standalone(t.getLevel().random, tier, 0, t.getLevel(), t.absolutePos(new net.minecraft.core.BlockPos(3, 3, 3)));
                for (int n = 0; n < 6; n++) {
                    Mob boss = invader.createBoss(t.getLevel(), t.absolutePos(new net.minecraft.core.BlockPos(3, 3, 3)), ctx);
                    ItemStack held = boss.getMainHandItem();
                    if (type.equals("enderman")) {
                        if (held.getItem() instanceof GunItem) problems.add("an enderman has a gun");
                        continue;
                    }
                    if (!MobArsenal.get(tier.ordinal()).eliteGuns().contains(held.getItem())) problems.add(type + " has " + held.getItem() + " in " + tier);
                    if (!AffixHelper.getAffixes(held).isEmpty()) affixed = true;
                    if (n == 0) {
                        boss.setInvulnerable(true);
                        t.getLevel().addFreshEntity(boss);
                        spawned.add(boss);
                        guns.add(held.getItem());
                    }
                }
            }
        }
        if (!affixed) problems.add("no Invader had affixes on its gun");
        t.assertTrue(problems.isEmpty(), String.join("; ", problems));
        // Once in the world they keep that gun and use it.
        t.runAfterDelay(5, () -> {
            List<String> later = new ArrayList<>();
            for (int i = 0; i < spawned.size(); i++) {
                Mob boss = spawned.get(i);
                if (boss.getMainHandItem().getItem() != guns.get(i)) later.add(boss.getType() + " lost its gun");
                if (!GunnerMobSpawner.hasGunAttackGoal((PathfinderMob) boss)) later.add(boss.getType() + " does not use its gun");
                boss.discard();
            }
            none(t, later);
        });
    }

    private static void applyHealth(GameTestHelper t, Mob mob, WorldTier tier) {
        for (TierAugment aug : TierAugmentRegistry.getAugments(tier, TierAugment.Target.MONSTERS)) {
            if (aug instanceof EnemyHealthAugment) aug.apply(t.getLevel(), mob);
        }
    }

    static void enemiesGetHealthByTier(GameTestHelper t) {
        List<String> problems = new ArrayList<>();
        float[] normal = {1, 1.5f, 2, 3.5f, 6}, leader = {1, 1.25f, 1.5f, 2.25f, 3.5f};
        for (WorldTier tier : WorldTier.values()) {
            Mob zombie = EntityType.ZOMBIE.create(t.getLevel()), cow = EntityType.COW.create(t.getLevel()),
                    wither = EntityType.WITHER.create(t.getLevel()), invader = EntityType.ZOMBIE.create(t.getLevel());
            invader.getPersistentData().putBoolean(WorldTiers.INVADER, true);
            for (Mob mob : List.of(zombie, cow, wither, invader)) applyHealth(t, mob, tier);
            int i = tier.ordinal();
            if (Math.abs(zombie.getMaxHealth() - 20 * normal[i]) > 0.01) problems.add("zombie " + zombie.getMaxHealth() + " in " + tier);
            if (cow.getMaxHealth() != 10) problems.add("cow " + cow.getMaxHealth() + " in " + tier);
            if (Math.abs(wither.getMaxHealth() - Math.min(1024, 300 * leader[i])) > 0.01) problems.add("wither " + wither.getMaxHealth() + " in " + tier);
            if (Math.abs(invader.getMaxHealth() - 20 * leader[i]) > 0.01) problems.add("invader " + invader.getMaxHealth() + " in " + tier);
        }
        none(t, problems);
    }

    static void traitsFollowTheWorldTier(GameTestHelper t) {
        List<String> problems = new ArrayList<>();
        float[] chance = {0, 0.15f, 0.25f, 0.35f, 0.5f};
        int[] max = {0, 1, 1, 2, 3}, kinds = {0, 4, 8, 12, 12};
        for (WorldTier tier : WorldTier.values()) {
            int i = tier.ordinal(), with = 0, most = 0;
            Set<MobTrait> seen = new HashSet<>();
            for (int n = 0; n < 1000; n++) {
                Mob zombie = EntityType.ZOMBIE.create(t.getLevel());
                applyTraits(t, zombie, tier);
                Set<MobTrait> traits = MobTraits.of(zombie);
                if (!traits.isEmpty()) with++;
                most = Math.max(most, traits.size());
                seen.addAll(traits);
            }
            // Five standard deviations.
            if (Math.abs(with - 1000 * chance[i]) > 80) problems.add(with + " of 1000 have traits in " + tier);
            if (most != max[i] || seen.size() != kinds[i]) problems.add("up to " + most + " of " + seen + " in " + tier);
            Mob cow = EntityType.COW.create(t.getLevel()), wither = EntityType.WITHER.create(t.getLevel()), invader = EntityType.ZOMBIE.create(t.getLevel());
            invader.getPersistentData().putBoolean(WorldTiers.INVADER, true);
            for (int n = 0; n < 50; n++) for (Mob mob : List.of(cow, wither, invader)) applyTraits(t, mob, tier);
            if (!MobTraits.of(cow).isEmpty() || !MobTraits.of(wither).isEmpty()) problems.add("a cow or a wither has traits in " + tier);
            if (MobTraits.of(invader).size() != max[i]) problems.add("an Invader has " + MobTraits.of(invader) + " in " + tier);
        }
        none(t, problems);
    }

    private static void applyTraits(GameTestHelper t, Mob mob, WorldTier tier) {
        for (TierAugment aug : TierAugmentRegistry.getAugments(tier, TierAugment.Target.MONSTERS)) {
            if (aug instanceof MobTraitsAugment) aug.apply(t.getLevel(), mob);
        }
    }

    /** A real raid and a real player: its leader keeps its weapon, gets the tier's health, and its death counts up to its level. */
    static void raidWinsUnlockTiers(GameTestHelper t) {
        // Fake players get no advancements, so this is a real one with the connection of a fake one.
        ServerPlayer player = new ServerPlayer(t.getLevel().getServer(), t.getLevel(), new GameProfile(UUID.randomUUID(), "raider"),
                net.minecraft.server.level.ClientInformation.createDefault());
        player.connection = inTier(t, WorldTier.FRONTIER).connection;
        Vec3 pos = t.absoluteVec(new Vec3(3, 3, 3));
        RaidManager raids = RaidManager.get(t.getLevel());
        var config = RaidConfig.getRaidById("copper");
        List<String> problems = new ArrayList<>();
        raids.startRaid(config, t.getLevel(), pos);
        ActiveRaid raid = raids.getCurrentActiveRaid();
        Mob boss = (Mob) raid.getBoss();
        if (!boss.getMainHandItem().is(BuiltIn.item("scguns:birdfeeder"))) problems.add("the leader holds " + boss.getMainHandItem());
        applyHealth(t, boss, WorldTier.FRONTIER);
        if (Math.abs(boss.getMaxHealth() - 65 * 1.25) > 0.01) problems.add("the leader has " + boss.getMaxHealth());
        if (won(t, player, "frontier")) problems.add("won before the kill");
        boss.hurt(t.getLevel().damageSources().playerAttack(player), 100_000);
        if (boss.isAlive()) problems.add("the leader lives");
        if (!won(t, player, "frontier") || !won(t, player, "ascent")) problems.add("the win did not count");
        if (won(t, player, "summit") || won(t, player, "pinnacle")) problems.add("a copper raid counted for too much");
        for (UUID id : raid.getHenchmenUUIDs()) if (t.getLevel().getEntity(id) != null) t.getLevel().getEntity(id).discard();
        none(t, problems);
    }

    private static boolean won(GameTestHelper t, ServerPlayer player, String tier) {
        var advancement = t.getLevel().getServer().getAdvancements().get(ResourceLocation.fromNamespaceAndPath("apotheosis", "progression/" + tier));
        var criterion = player.getAdvancements().getOrStartProgress(advancement).getCriterion("win_gun_raid");
        if (criterion == null) throw new IllegalStateException(tier + " does not ask for a raid win");
        return criterion.isDone();
    }

    private static final class BuiltIn {
        static Item item(String id) {
            return net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
        }
    }
}
