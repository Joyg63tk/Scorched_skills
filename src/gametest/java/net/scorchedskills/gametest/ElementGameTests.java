package net.scorchedskills.gametest;

import com.mojang.authlib.GameProfile;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.element.Buildup;
import net.scorchedskills.element.BuildupView;
import net.scorchedskills.element.Element;
import net.scorchedskills.element.ElementAttributes;
import net.scorchedskills.element.HolyDamage;
import net.scorchedskills.element.StatusEffects;
import net.scorchedskills.event.PlayerEvents;
import net.scorchedskills.gadget.StrikeBolt;
import net.scorchedskills.network.Payloads;
import net.scorchedskills.player.PlayerSkills;
import org.jetbrains.annotations.Nullable;
import top.ribs.scguns.entity.projectile.ProjectileEntity;
import top.ribs.scguns.event.GunProjectileHitEvent;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Holy damage, and the statuses that elemental damage builds up to. */
@GameTestHolder(ScorchedSkills.MODID)
@PrefixGameTestTemplate(false)
public final class ElementGameTests {
    private static final String TEMPLATE = "igloo/top";
    private static final String NS = "minecraft";

    private static FakePlayer player(GameTestHelper t, String gun) {
        FakePlayer p = new FakePlayer(t.getLevel(), new GameProfile(UUID.randomUUID(), "tester"));
        p.setPos(t.absoluteVec(new Vec3(2, 2, 2)));
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("scguns", gun))));
        return p;
    }

    private static void learn(FakePlayer p, String tree, String node, int rank) {
        PlayerSkills.get(p).ranks().put(PlayerSkills.key(ScorchedSkills.id(tree), node), rank);
        PlayerEvents.refreshAttributes(p);
    }

    /** Stays put and does not burn in the sun. */
    private static <M extends Mob> M still(GameTestHelper t, EntityType<M> type, int x) {
        M mob = t.spawn(type, x, 2, 3);
        mob.setNoAi(true);
        return mob;
    }

    private static DamageSource source(GameTestHelper t, ResourceKey<DamageType> type, @Nullable Entity attacker) {
        return new DamageSource(t.getLevel().registryAccess().holderOrThrow(type), null, attacker);
    }

    private static void hit(LivingEntity target, DamageSource source, float damage) {
        target.invulnerableTime = 0;
        target.hurt(source, damage);
    }

    private static void near(GameTestHelper t, double got, double want, String what) {
        t.assertTrue(Math.abs(got - want) < 0.01, what + ": expected " + want + ", got " + got);
    }

    /** Which is what Neat and Jade show. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void clientsLearnTheBuildup(GameTestHelper t) {
        var husk = still(t, EntityType.HUSK, 3);
        hit(husk, source(t, DamageTypes.FREEZE, null), 4);
        byte[] percentages = Buildup.get(husk).percentages(husk);
        for (Element e : Element.values()) near(t, percentages[e.ordinal()], e == Element.COLD ? 80 : 0, e.id());
        BuildupView.receive(t.getLevel(), new Payloads.SyncBuildup(husk.getId(), percentages));
        t.assertTrue(BuildupView.of(husk).equals(List.of(new BuildupView.Bar(Element.COLD, 0.8f))), "one bar: " + BuildupView.of(husk));
        hit(husk, source(t, DamageTypes.FREEZE, null), 2);
        BuildupView.receive(t.getLevel(), new Payloads.SyncBuildup(husk.getId(), Buildup.get(husk).percentages(husk)));
        t.assertTrue(BuildupView.of(husk).isEmpty(), "a full bar empties: " + BuildupView.of(husk));
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void coldBuildsUpToSlowness(GameTestHelper t) {
        var husk = still(t, EntityType.HUSK, 3);
        DamageSource cold = source(t, DamageTypes.FREEZE, null);
        hit(husk, cold, 4);
        t.assertFalse(husk.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "a fifth of its health is not enough");
        near(t, Buildup.get(husk).fill(husk, Element.COLD), 0.8, "the bar");
        hit(husk, cold, 2);
        t.assertTrue(husk.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "30% of its health is");
        near(t, Buildup.get(husk).fill(husk, Element.COLD), 0, "the bar afterwards");
        hit(husk, cold, 4);
        near(t, Buildup.get(husk).fill(husk, Element.COLD), 0.4, "the bar right after a status fills half as fast");
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 300)
    public static void buildupDrainsAfterEightSeconds(GameTestHelper t) {
        var husk = still(t, EntityType.HUSK, 3);
        hit(husk, source(t, DamageTypes.FREEZE, null), 2.5f);
        t.runAfterDelay(155, () -> near(t, Buildup.get(husk).fill(husk, Element.COLD), 0.5, "the bar before it drains"));
        t.runAfterDelay(200, () -> {
            near(t, Buildup.get(husk).fill(husk, Element.COLD), 0.4, "the bar 2 seconds later");
            t.succeed();
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void toxicPoisonsAndMagicWithers(GameTestHelper t) {
        var cow = still(t, EntityType.COW, 1);
        var husk = still(t, EntityType.HUSK, 4);
        hit(cow, source(t, DamageTypes.STING, null), 3);
        hit(husk, source(t, DamageTypes.MAGIC, null), 6);
        t.assertTrue(cow.hasEffect(MobEffects.POISON), "toxic damage poisons");
        t.assertTrue(husk.hasEffect(MobEffects.WITHER), "magic damage withers");
        float cowHealth = cow.getHealth(), huskHealth = husk.getHealth();
        t.runAfterDelay(60, () -> {
            t.assertTrue(cow.getHealth() < cowHealth && husk.getHealth() < huskHealth, "both statuses hurt");
            near(t, Buildup.get(cow).fill(cow, Element.TOXIC) + Buildup.get(cow).fill(cow, Element.MAGIC), 0, "poison adding to a status");
            near(t, Buildup.get(husk).fill(husk, Element.MAGIC), 0, "wither adding to itself");
            t.succeed();
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void fireAddsFlammabilityAndBurnsByTheHit(GameTestHelper t) {
        var husk = still(t, EntityType.HUSK, 3);
        FakePlayer p = player(t, "defender_pistol");
        learn(p, "demolition", "white_heat", 3);
        DamageSource fire = source(t, DamageTypes.IN_FIRE, p);
        husk.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR).setBaseValue(0);
        hit(husk, fire, 0.5f);
        near(t, Buildup.get(husk).flammability(husk), 0.1, "flammability of a small hit");
        hit(husk, fire, 10);
        near(t, Buildup.get(husk).flammability(husk), 1, "flammability of a big hit");
        t.assertTrue(husk.isOnFire(), "it burns");
        near(t, Buildup.get(husk).burnDamage(husk), 10 * 0.2 * 1.6, "burn damage with White Heat");
        float before = husk.getHealth();
        t.runAfterDelay(25, () -> {
            near(t, before - husk.getHealth(), 3.2, "the first second of burning");
            husk.hurt(source(t, DamageTypes.GENERIC, null), 5);
            near(t, before - husk.getHealth(), 8.2, "a hit right after it, which must not lose the burn's damage");
            t.succeed();
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void gunDamageIgnoresImmuneFrames(GameTestHelper t) {
        var husk = big(t, 3);
        DamageSource melee = source(t, DamageTypes.GENERIC, null);
        DamageSource first = source(t, ScorchedGunsCompat.BULLET, player(t, "marlin")), second = source(t, ScorchedGunsCompat.BULLET, player(t, "marlin"));
        husk.hurt(melee, 10);
        husk.hurt(first, 6);
        husk.hurt(second, 6);
        near(t, 200 - husk.getHealth(), 22, "a blow and the shots of two players in one tick");
        husk.hurt(melee, 10);
        near(t, 200 - husk.getHealth(), 22, "the frames of the first blow still stop a second one");

        var cow = still(t, EntityType.COW, 1);
        cow.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(200);
        cow.setHealth(200);
        cow.hurt(first, 6);
        cow.hurt(melee, 5);
        near(t, 200 - cow.getHealth(), 11, "shots start no frames for others");
        t.succeed();
    }

    private static ProjectileEntity bullet(GameTestHelper t, FakePlayer p) {
        ItemStack gun = p.getMainHandItem();
        var item = (top.ribs.scguns.item.GunItem) gun.getItem();
        var stats = item.getModifiedGun(gun);
        return top.ribs.scguns.common.ProjectileManager.getInstance().getFactory(BuiltInRegistries.ITEM.getKey(stats.getProjectile().getItem()))
                .create(t.getLevel(), p, gun, item, stats);
    }

    private static DamageSource from(GameTestHelper t, ResourceKey<DamageType> type, Entity direct, @Nullable Entity attacker) {
        return new DamageSource(t.getLevel().registryAccess().holderOrThrow(type), direct, attacker);
    }

    /** Rockets count on the frames to keep their blast from adding to the hit. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void aShotHurtsOncePerHalfSecond(GameTestHelper t) {
        FakePlayer p = player(t, "marlin");
        var husk = big(t, 3);
        ProjectileEntity one = bullet(t, p), other = bullet(t, p);
        husk.hurt(from(t, ScorchedGunsCompat.BULLET, one, p), 8);
        husk.hurt(from(t, DamageTypes.PLAYER_EXPLOSION, one, p), 5);
        near(t, 200 - husk.getHealth(), 8, "a hit and its weaker blast");
        husk.hurt(from(t, DamageTypes.PLAYER_EXPLOSION, one, p), 10);
        near(t, 200 - husk.getHealth(), 10, "a hit and its stronger blast");
        husk.hurt(from(t, ScorchedGunsCompat.BULLET, other, p), 8);
        near(t, 200 - husk.getHealth(), 18, "another shot");
        t.runAfterDelay(8, () -> {
            husk.hurt(from(t, ScorchedGunsCompat.BULLET, one, p), 8);
            near(t, 200 - husk.getHealth(), 18, "the first shot again within half a second");
        });
        t.runAfterDelay(11, () -> {
            husk.hurt(from(t, ScorchedGunsCompat.BULLET, one, p), 8);
            near(t, 200 - husk.getHealth(), 26, "the first shot again after half a second");
            t.succeed();
        });
    }

    /** The pellets of one shell all count on what they hit, and so does the splash of each on a bystander. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void everyPelletAndItsSplashCount(GameTestHelper t) {
        FakePlayer p = player(t, "marlin");
        var husk = big(t, 1);
        var bystander = big(t, 5);
        Vec3 at = husk.position().add(0, 0.5, 0);
        float first = 0;
        for (int i = 0; i < 4; i++) {
            ProjectileEntity pellet = bullet(t, p);
            float before = husk.getHealth();
            pellet.onHit(new top.ribs.scguns.util.math.ExtendedEntityRayTraceResult(new ProjectileEntity.EntityResult(husk, at, false)), p.getEyePosition(), at);
            if (i == 0) first = before - husk.getHealth();
            t.assertTrue(before - husk.getHealth() >= first * 0.5, "pellet " + i + " hurts");
            bystander.hurt(from(t, ScorchedGunsCompat.BULLET, pellet, p), 6);
        }
        near(t, 200 - bystander.getHealth(), 24, "splash of four pellets on a bystander");
        t.succeed();
    }

    /** The Blunderer fires five bolts of 7 and counts on the frames. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void shotsOfMobsKeepTheFrames(GameTestHelper t) {
        var shooter = still(t, EntityType.HUSK, 1);
        var target = big(t, 5);
        for (int i = 0; i < 5; i++) {
            var bolt = new top.ribs.scguns.entity.projectile.BrassBoltEntity(t.getLevel(), shooter);
            target.hurt(from(t, DamageTypes.ARROW, bolt, shooter), 7);
        }
        near(t, 200 - target.getHealth(), 7, "five bolts at once");
        t.succeed();
    }

    /** The Gyrojet Pistol's hit and mini explosion, through Scorched Guns' own code. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void microjetBlastsDoNotAddToTheirHit(GameTestHelper t) {
        FakePlayer p = player(t, "gyrojet_pistol");
        ProjectileEntity jet = bullet(t, p);
        t.assertTrue(jet instanceof top.ribs.scguns.entity.projectile.MicroJetEntity, "the pistol fires microjets");
        var husk = big(t, 3);
        Vec3 at = husk.position().add(0, 0.5, 0);
        jet.setPos(at);
        husk.hurt(source(t, DamageTypes.GENERIC, null), 10);
        float before = husk.getHealth(), hit = jet.getDamage();
        jet.onHit(new top.ribs.scguns.util.math.ExtendedEntityRayTraceResult(new ProjectileEntity.EntityResult(husk, at, false)), p.getEyePosition(), at);
        float dealt = before - husk.getHealth();
        ProjectileEntity other = bullet(t, p);
        other.setPos(at);
        before = husk.getHealth();
        top.ribs.scguns.entity.projectile.MicroJetEntity.createMiniExplosion(other, 1);
        float blast = before - husk.getHealth();
        t.assertTrue(blast > 0, "the blast hurts by itself");
        near(t, dealt, Math.max(hit, blast), "damage of a hit of " + hit + " with a blast of " + blast);
        t.succeed();
    }

    /** Each nail counts, and none of them ends the frames of other damage. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void nailBombsLeaveFramesForOtherDamage(GameTestHelper t) {
        var husk = big(t, 3);
        DamageSource blow = source(t, DamageTypes.GENERIC, null);
        husk.hurt(blow, 10);
        var bomb = new top.ribs.scguns.entity.throwable.ThrowableNailBombEntity(t.getLevel(), player(t, "marlin"), 20);
        bomb.setPos(husk.position().add(0.5, 1, 0));
        for (int i = 0; i < 3; i++) top.ribs.scguns.entity.throwable.ThrowableNailBombEntity.createShrapnelExplosion(bomb, 6, false);
        float after = husk.getHealth();
        t.assertTrue(after <= 190 - 2 * 8, "several nails hurt, not " + (190 - after));
        husk.hurt(blow, 10);
        near(t, husk.getHealth(), after, "health after a second blow, which the frames still stop");
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void talentsAndPoisonKeepTheirTime(GameTestHelper t) {
        FakePlayer p = player(t, "marlin");
        var husk = big(t, 3);
        DamageSource blow = source(t, DamageTypes.GENERIC, null);
        husk.hurt(blow, 10);
        net.scorchedskills.event.Triggers.secondaryHit(p, husk, 5, true);
        husk.hurt(blow, 10);
        near(t, 200 - husk.getHealth(), 15, "a blow, a talent's blast and a second blow that the frames stop");

        // High levels wither every few ticks and count on the frames to space it out.
        net.scorchedskills.event.Triggers.markAppliedBy(husk, MobEffects.WITHER.getRegisteredName(), p);
        DamageSource wither = source(t, DamageTypes.WITHER, null);
        husk.hurt(wither, 1);
        near(t, 200 - husk.getHealth(), 16, "withering during the frames of the blow");
        husk.hurt(wither, 1);
        near(t, 200 - husk.getHealth(), 16, "withering again at once");
        t.runAfterDelay(11, () -> {
            husk.hurt(wither, 1);
            near(t, 200 - husk.getHealth(), 17, "withering half a second later");
            t.succeed();
        });
    }

    /** Scorched Guns ends the frames itself after a bullet's hit. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void bulletsLeaveFramesForOtherDamage(GameTestHelper t) {
        FakePlayer p = player(t, "marlin");
        ProjectileEntity bullet = bullet(t, p);
        var husk = big(t, 3);
        DamageSource blow = source(t, DamageTypes.GENERIC, null);
        husk.hurt(blow, 10);
        Vec3 at = husk.position().add(0, 0.5, 0);
        bullet.onHit(new top.ribs.scguns.util.math.ExtendedEntityRayTraceResult(new ProjectileEntity.EntityResult(husk, at, false)), p.getEyePosition(), at);
        float after = husk.getHealth();
        t.assertTrue(after < 190, "the bullet hurts during the frames");
        husk.hurt(blow, 10);
        near(t, husk.getHealth(), after, "health after a second blow, which the frames still stop");
        t.succeed();
    }

    /** Flamethrowers set the fire back to a full 100 ticks with every hit, and fire hurts at each multiple of 20. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void burnsHurtOnceASecond(GameTestHelper t) {
        var husk = big(t, 3);
        hit(husk, source(t, DamageTypes.IN_FIRE, null), 60);
        for (int i = 1; i <= 20; i++) t.runAfterDelay(3 * i, () -> husk.setRemainingFireTicks(100));
        t.runAfterDelay(62, () -> {
            float burned = 140 - husk.getHealth();
            t.assertTrue(burned >= 2 * 12 && burned <= 4 * 12, "2 to 4 seconds of burning at 12 damage, not " + burned);
            t.succeed();
        });
    }

    /** Every hit ignites again, which must not put off the damage of the fire that is already burning. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void fastFireHitsLetTheBurnHurt(GameTestHelper t) {
        var husk = big(t, 3);
        husk.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
        husk.setHealth(1000);
        DamageSource fire = source(t, DamageTypes.IN_FIRE, null);
        // Certain to burn from the 13th hit on, which is at tick 36.
        for (int i = 0; i < 30; i++) {
            t.runAfterDelay(1 + 3 * i, () -> {
                hit(husk, fire, 20);
                husk.invulnerableTime = 0; // as guns do
            });
        }
        t.runAfterDelay(90, () -> {
            float burned = 1000 - husk.getHealth() - 30 * 20;
            t.assertTrue(burned >= 2 * 4, "at least two seconds of burning at 4 damage, not " + burned);
            t.succeed();
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void talentsLowerThresholdsAndRaisePotency(GameTestHelper t) {
        FakePlayer p = player(t, "defender_pistol");
        var plain = still(t, EntityType.HUSK, 1);
        var target = still(t, EntityType.HUSK, 4);
        DamageSource cold = source(t, DamageTypes.FREEZE, p);
        hit(plain, cold, 4);
        t.assertFalse(plain.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "without talents");
        learn(p, "engineering", "primer", 5);
        learn(p, "engineering", "critical_mass", 1);
        hit(target, cold, 4);
        var slow = target.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
        t.assertTrue(slow != null, "with Hair Primer the same hit is enough");
        t.assertTrue(slow.getDuration() == 120, "Critical Mass makes it last 6 seconds, not " + slow.getDuration() / 20.0);
        t.succeed();
    }

    private static <M extends Mob> M unarmored(GameTestHelper t, EntityType<M> type, int x) {
        M mob = still(t, type, x);
        mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR).setBaseValue(0);
        return mob;
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void lightningStrikesEnemiesAroundTheTarget(GameTestHelper t) {
        FakePlayer p = player(t, "arc_worker");
        var husk = unarmored(t, EntityType.HUSK, 2);
        var near = unarmored(t, EntityType.HUSK, 3);
        var blaze = unarmored(t, EntityType.BLAZE, 4);
        var cow = still(t, EntityType.COW, 3);
        Wolf pet = still(t, EntityType.WOLF, 3);
        pet.tame(p);
        float cowHealth = cow.getHealth(), petHealth = pet.getHealth();
        hit(husk, source(t, DamageTypes.LIGHTNING_BOLT, p), 12);
        near(t, Buildup.get(husk).fill(husk, Element.LIGHTNING), 0, "the bar after it was full");
        t.runAfterDelay(2, () -> {
            near(t, husk.getHealth(), 2, "the target after a strike of half the hit");
            near(t, near.getHealth(), 14, "an enemy beside it");
            near(t, blaze.getHealth(), 14, "a blaze beside it");
            t.assertTrue(husk.isOnFire() && near.isOnFire(), "both husks burn");
            t.assertFalse(blaze.isOnFire(), "a blaze does not burn");
            near(t, Buildup.get(near).burnDamage(near), 1.2, "burn damage");
            t.assertTrue(cow.getHealth() == cowHealth && !cow.isOnFire(), "the cow is spared");
            t.assertTrue(pet.getHealth() == petHealth && !pet.isOnFire(), "the pet is spared");
            near(t, p.getMaxHealth() - p.getHealth(), 0, "damage to the shooter");
            near(t, Buildup.get(near).fill(near, Element.LIGHTNING), 0, "a strike filling a bar");
            t.assertFalse(t.getLevel().getEntitiesOfClass(StrikeBolt.class, husk.getBoundingBox().inflate(1)).isEmpty(), "the bolt shows");
        });
        t.runAfterDelay(20, () -> {
            t.assertTrue(t.getLevel().getEntitiesOfClass(StrikeBolt.class, husk.getBoundingBox().inflate(1)).isEmpty(), "the bolt is gone");
            t.succeed();
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void oneShotCallsOneStrikePerGroup(GameTestHelper t) {
        FakePlayer p = player(t, "arc_worker");
        var first = unarmored(t, EntityType.HUSK, 2);
        var second = unarmored(t, EntityType.HUSK, 4);
        DamageSource shock = source(t, DamageTypes.LIGHTNING_BOLT, p);
        hit(first, shock, 6);
        hit(second, shock, 6);
        t.runAfterDelay(2, () -> {
            near(t, first.getHealth(), 9, "the first husk after one strike");
            near(t, second.getHealth(), 9, "the second husk after one strike");
            t.succeed();
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void stormFrontCallsStrongerStrikesSooner(GameTestHelper t) {
        FakePlayer p = player(t, "arc_worker");
        var husk = unarmored(t, EntityType.HUSK, 3);
        hit(husk, source(t, DamageTypes.LIGHTNING_BOLT, null), 8);
        near(t, Buildup.get(husk).fill(husk, Element.LIGHTNING), 0, "lightning that nobody called");
        hit(husk, source(t, DamageTypes.LIGHTNING_BOLT, p), 4);
        near(t, Buildup.get(husk).fill(husk, Element.LIGHTNING), 0.8, "the bar without talents");
        t.runAfterDelay(2, () -> {
            near(t, husk.getHealth(), 8, "no strike yet");
            husk.setHealth(20);
            learn(p, "engineering", "storm_front", 3);
            hit(husk, source(t, DamageTypes.LIGHTNING_BOLT, p), 4);
        });
        t.runAfterDelay(5, () -> {
            near(t, husk.getHealth(), 20 - 4 - 5 * 1.45, "after the weakest strike with Storm Front");
            t.succeed();
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void leydenHeartStrikesWithTheWholeBar(GameTestHelper t) {
        FakePlayer p = player(t, "arc_worker");
        var husk = unarmored(t, EntityType.HUSK, 3);
        husk.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(200);
        husk.setHealth(200);
        DamageSource shock = source(t, DamageTypes.LIGHTNING_BOLT, p);
        for (int i = 0; i < 5; i++) hit(husk, shock, 10);
        t.runAfterDelay(2, () -> {
            near(t, husk.getHealth(), 200 - 50 - 5, "without it, half of the last hit");
            var other = unarmored(t, EntityType.HUSK, 4);
            other.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(200);
            other.setHealth(200);
            husk.discard();
            learn(p, "engineering", "leyden_heart", 1);
            for (int i = 0; i < 5; i++) hit(other, shock, 10);
            t.runAfterDelay(2, () -> {
                near(t, other.getHealth(), 200 - 50 - 25, "with it, half of the whole bar");
                near(t, Buildup.get(other).burnDamage(other), 5, "and a burn to match");
                t.succeed();
            });
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void stormFrontStrengthensLeydenHeart(GameTestHelper t) {
        FakePlayer p = player(t, "arc_worker");
        learn(p, "engineering", "storm_front", 3);
        learn(p, "engineering", "leyden_heart", 1);
        var husk = unarmored(t, EntityType.HUSK, 3);
        husk.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(200);
        husk.setHealth(200);
        for (int i = 0; i < 4; i++) hit(husk, source(t, DamageTypes.LIGHTNING_BOLT, p), 10);
        t.runAfterDelay(2, () -> {
            near(t, husk.getHealth(), 200 - 40 - 40 / 0.7 * 0.5 * 1.45, "after a strike sooner and stronger than without Storm Front");
            t.succeed();
        });
    }

    private static net.minecraft.world.entity.monster.Husk big(GameTestHelper t, int x) {
        var husk = unarmored(t, EntityType.HUSK, x);
        husk.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(200);
        husk.setHealth(200);
        return husk;
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void lacerationBleedsMoreWhileMoving(GameTestHelper t) {
        FakePlayer p = player(t, "boomstick");
        var still = big(t, 2);
        var moving = big(t, 3);
        var skeleton = unarmored(t, EntityType.SKELETON, 4);
        DamageSource tear = source(t, DamageTypes.TRIDENT, p);
        for (int i = 0; i < 10; i++) {
            hit(still, tear, 6);
            hit(moving, tear, 6);
        }
        hit(skeleton, tear, 10);
        t.assertTrue(still.hasEffect(StatusEffects.LACERATED) && moving.hasEffect(StatusEffects.LACERATED), "both husks bleed");
        t.assertFalse(skeleton.hasEffect(StatusEffects.LACERATED), "a skeleton does not");
        near(t, still.getHealth(), 140, "before the first second");
        // The ninth hit fills the bar at 54 damage.
        t.runAfterDelay(10, () -> moving.setPos(moving.position().add(0, 0, -1)));
        t.runAfterDelay(25, () -> {
            near(t, still.getHealth(), 140 - 2.7, "a second of bleeding while still");
            near(t, moving.getHealth(), 140 - 5.4, "a second of bleeding while moving");
            near(t, Buildup.get(still).fill(still, Element.LACERATION), 6 / 50.0 / 2, "the bar, which only the last hit filled");
            t.succeed();
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void bleedingTalentsAddUp(GameTestHelper t) {
        FakePlayer p = player(t, "boomstick");
        learn(p, "assault", "rusty_shot", 3);
        learn(p, "assault", "bled_dry", 1);
        var husk = big(t, 3);
        for (int i = 0; i < 4; i++) hit(husk, source(t, DamageTypes.TRIDENT, p), 10);
        t.runAfterDelay(25, () -> {
            near(t, husk.getHealth(), 160 - 40 / 0.7 * 0.05 * 1.45 * 2, "a second of bleeding with both talents");
            t.succeed();
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void plasmaMeltsArmorAndRaisesDamage(GameTestHelper t) {
        FakePlayer p = player(t, "plasgun");
        var husk = big(t, 2);
        var near = big(t, 4);
        var armor = net.minecraft.world.entity.ai.attributes.Attributes.ARMOR;
        DamageSource plasma = source(t, ScorchedGunsCompat.BULLET, p);
        hit(husk, plasma, 60);
        var melting = husk.getEffect(StatusEffects.MELTDOWN);
        t.assertTrue(melting != null && melting.getDuration() == 120 && melting.getAmplifier() == 0, "a full bar melts for 6 seconds: " + melting);
        t.assertFalse(near.hasEffect(StatusEffects.MELTDOWN), "only the target without Cascade Failure");
        husk.getAttribute(armor).setBaseValue(10);
        near(t, husk.getAttributeValue(armor), 5, "half the armor");
        husk.getAttribute(armor).setBaseValue(0);
        float before = husk.getHealth();
        hit(husk, source(t, DamageTypes.GENERIC, null), 10);
        near(t, before - husk.getHealth(), 11.5, "damage from anything");

        learn(p, "engineering", "cascade_failure", 1);
        learn(p, "engineering", "thin_shielding", 3);
        var third = big(t, 3);
        hit(third, plasma, 36);
        t.assertTrue(third.hasEffect(StatusEffects.MELTDOWN), "Thin Shielding needs less damage");
        t.assertTrue(near.hasEffect(StatusEffects.MELTDOWN), "Cascade Failure melts enemies beside it");
        near(t, Math.round(third.getEffect(StatusEffects.MELTDOWN).getDuration() / 10.0), 17, "and Thin Shielding makes it last longer");
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void explosionsConcuss(GameTestHelper t) {
        FakePlayer p = player(t, "marlin");
        DamageSource blast = source(t, DamageTypes.PLAYER_EXPLOSION, p), shot = source(t, ScorchedGunsCompat.BULLET, p);
        var husk = big(t, 2);
        hit(husk, blast, 40);
        t.assertFalse(husk.hasEffect(StatusEffects.CONCUSSED), "a fifth of its health is too little");
        hit(husk, blast, 15);
        var concussed = husk.getEffect(StatusEffects.CONCUSSED);
        t.assertTrue(concussed != null && concussed.getDuration() == 40, "a full bar concusses for 2 seconds: " + concussed);
        hit(husk, blast, 30);
        near(t, Buildup.get(husk).fill(husk, Element.CONCUSSION), 0, "nothing builds up during a concussion");

        // It deals less damage, and takes more with the talent.
        var other = big(t, 4);
        hit(other, source(t, DamageTypes.MOB_ATTACK, husk), 8);
        near(t, 200 - other.getHealth(), 6, "damage by a concussed mob");
        learn(p, "demolition", "down_for_the_count", 1);
        float before = husk.getHealth();
        hit(husk, shot, 10);
        near(t, before - husk.getHealth(), 12, "damage to a concussed target");
        learn(p, "demolition", "shell_shock", 3);
        hit(other, blast, 36);
        t.assertTrue(other.hasEffect(StatusEffects.CONCUSSED), "Shell Shock needs less damage");
        near(t, Math.round(other.getEffect(StatusEffects.CONCUSSED).getDuration() / 2.0), 29, "and makes it last longer");

        t.assertTrue(Element.of(blast, p).isEmpty(), "nobody concusses themselves");
        t.assertTrue(Element.of(source(t, DamageTypes.EXPLOSION, null), husk).equals(Set.of(Element.CONCUSSION)), "explosions of nobody count");
        t.assertTrue(Element.of(source(t, ScorchedGunsCompat.BULLET, player(t, "rocket_rifle")), husk).contains(Element.CONCUSSION), "and so do rockets that hit");
        t.succeed();
    }

    /** A staggered mob neither walks nor bites, and does both again afterwards. */
    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 200)
    public static void concussedMobsDoNothing(GameTestHelper t) {
        var golem = t.spawn(EntityType.IRON_GOLEM, 4, 2, 3);
        golem.setNoAi(true);
        var husk = t.spawn(EntityType.HUSK, 3, 2, 3);
        husk.addEffect(new net.minecraft.world.effect.MobEffectInstance(StatusEffects.CONCUSSED, 40));
        husk.setTarget(golem);
        Vec3 at = husk.position();
        t.assertTrue(StatusEffects.isStaggered(husk), "a husk is staggered");
        var warden = t.spawn(EntityType.WARDEN, 5, 2, 5);
        warden.addEffect(new net.minecraft.world.effect.MobEffectInstance(StatusEffects.CONCUSSED, 40));
        t.assertTrue(warden.hasEffect(StatusEffects.CONCUSSED) && !StatusEffects.isStaggered(warden), "a warden is only slowed");
        warden.discard();
        t.runAfterDelay(35, () -> {
            near(t, golem.getHealth(), golem.getMaxHealth(), "health of the husk's target");
            t.assertTrue(husk.position().subtract(at).horizontalDistance() < 0.3, "the husk stays where it is");
        });
        t.succeedWhen(() -> t.assertTrue(golem.getHealth() < golem.getMaxHealth(), "the husk attacks again"));
    }

    /** Many mobs of Scorched Guns shoot outside of their AI, and slimes hurt by touch. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void staggeredMobsNeitherShootNorHurtByTouch(GameTestHelper t) {
        var slime = still(t, EntityType.SLIME, 2);
        var cow = still(t, EntityType.COW, 5);
        for (boolean staggered : new boolean[]{false, true}) {
            if (staggered) slime.addEffect(new net.minecraft.world.effect.MobEffectInstance(StatusEffects.CONCUSSED, 40));
            var arrow = new net.minecraft.world.entity.projectile.Arrow(t.getLevel(), slime, new ItemStack(net.minecraft.world.item.Items.ARROW), null);
            t.assertTrue(t.getLevel().addFreshEntity(arrow) != staggered, "shots of " + (staggered ? "a staggered" : "an ordinary") + " mob");
            arrow.discard();
            cow.invulnerableTime = 0;
            t.assertTrue(cow.hurt(slime.damageSources().mobAttack(slime), 1) != staggered, "damage by " + (staggered ? "a staggered" : "an ordinary") + " mob");
        }
        t.succeed();
    }

    /** A creeper that is about to blow up stops when an explosion staggers it. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void concussionPutsOutCreepers(GameTestHelper t) {
        var creeper = t.spawn(EntityType.CREEPER, 3, 2, 3);
        creeper.setSwellDir(1);
        hit(creeper, source(t, DamageTypes.PLAYER_EXPLOSION, player(t, "marlin")), 8);
        t.assertTrue(creeper.hasEffect(StatusEffects.CONCUSSED), "the creeper is concussed");
        near(t, creeper.getSwellDir(), -1, "the direction of its fuse");
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void gunsAndPotionsHaveTheRightElement(GameTestHelper t) {
        var husk = still(t, EntityType.HUSK, 3);
        for (var c : java.util.Map.of("spitfire", Element.FIRE, "whispers", Element.MAGIC, "crusader", Element.HOLY, "arc_worker", Element.LIGHTNING, "plasgun", Element.PLASMA, "raygun", Element.PLASMA).entrySet()) {
            FakePlayer p = player(t, c.getKey());
            Set<Element> got = Element.of(source(t, ScorchedGunsCompat.BULLET, p), husk);
            t.assertTrue(got.equals(Set.of(c.getValue())), c.getKey() + " is " + got);
        }
        t.assertTrue(Element.of(source(t, ScorchedGunsCompat.BULLET, player(t, "nailer")), husk).equals(Set.of(Element.TOXIC, Element.LACERATION)), "needles are toxic and tear");
        t.assertTrue(Element.of(source(t, ScorchedGunsCompat.BULLET, player(t, "boomstick")), husk).equals(Set.of(Element.LACERATION)), "shells tear");
        FakePlayer rifle = player(t, "marlin");
        t.assertTrue(Element.of(source(t, ScorchedGunsCompat.BULLET, rifle), husk).isEmpty(), "rifles have no element");
        learn(rifle, "precision", "barbed_rounds", 1);
        t.assertTrue(Element.of(source(t, ScorchedGunsCompat.BULLET, rifle), husk).equals(Set.of(Element.LACERATION)), "Barbed Rounds make them tear");
        FakePlayer p = player(t, "laser_musket");
        t.assertTrue(Element.of(source(t, ScorchedGunsCompat.BULLET, p), husk).isEmpty(), "lasers have no element");
        FakePlayer torch = player(t, "laser_musket");
        learn(torch, "demolition", "cutting_torch", 1);
        t.assertTrue(Element.of(source(t, ScorchedGunsCompat.BULLET, torch), husk).equals(Set.of(Element.PLASMA)), "Cutting Torch makes them melt");
        learn(torch, "engineering", "plasma_burn", 1);
        t.assertTrue(Element.of(source(t, ScorchedGunsCompat.BULLET, torch), husk).equals(Set.of(Element.PLASMA, Element.FIRE)), "and Soulfire Plasma applies to them");
        learn(p, "engineering", "cold_chamber", 1);
        t.assertTrue(Element.of(source(t, ScorchedGunsCompat.BULLET, p), husk).equals(Set.of(Element.COLD)), "Cold Chamber makes them cold");
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void holyCritsTheUndeadAndMakesThemGlow(GameTestHelper t) {
        var husk = still(t, EntityType.HUSK, 1);
        var cow = still(t, EntityType.COW, 4);
        DamageSource holy = source(t, HolyDamage.HOLY, null);
        hit(husk, holy, 4);
        hit(cow, holy, 2);
        near(t, husk.getMaxHealth() - husk.getHealth(), 6, "holy damage to a husk");
        near(t, cow.getMaxHealth() - cow.getHealth(), 2, "holy damage to a cow");
        t.assertTrue(husk.hasEffect(MobEffects.GLOWING), "the husk glows");
        t.assertFalse(cow.hasEffect(MobEffects.GLOWING), "the cow does not yet");
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void silverBulletsHurtTheUndeadAndHealAllies(GameTestHelper t) {
        FakePlayer p = player(t, "defender_pistol");
        learn(p, "engineering", "silver_bullets", 3);
        near(t, p.getAttributeValue(ElementAttributes.HOLY_DAMAGE), 3, "holy damage");
        DamageSource shot = source(t, ScorchedGunsCompat.BULLET, p);
        Wolf pet = still(t, EntityType.WOLF, 1);
        pet.tame(p);
        pet.setHealth(5);
        hit(pet, shot, 4);
        near(t, pet.getHealth(), 8, "an ally after a hit");
        hit(pet, shot, 4);
        near(t, pet.getHealth(), 8, "an ally after a second hit in the same tick");
        t.assertTrue(HolyDamage.isAlly(p, player(t, "defender_pistol")), "players without teams are allies");

        var husk = still(t, EntityType.HUSK, 4);
        hit(husk, shot, 1);
        float before = husk.getHealth();
        float[] secondShot = {0};
        t.runAfterDelay(1, () -> {
            float now = husk.getHealth();
            hit(husk, shot, 1);
            secondShot[0] = now - husk.getHealth();
        });
        t.runAfterDelay(2, () -> {
            near(t, before - husk.getHealth() - secondShot[0], 9, "extra holy damage to the undead by two shots right after each other");
            t.succeed();
        });
    }

    /** Each added damage hurts with a hit and leaves the status of its element. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void addedDamageLeavesItsStatus(GameTestHelper t) {
        java.util.Map<String, net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect>> statuses = java.util.Map.of("toxic", MobEffects.POISON,
                "laceration", StatusEffects.LACERATED, "plasma", StatusEffects.MELTDOWN, "concussion", StatusEffects.CONCUSSED, "magic", MobEffects.WITHER);
        java.util.Map<String, LivingEntity> cows = new java.util.HashMap<>();
        java.util.Map<String, Float> before = new java.util.HashMap<>();
        int x = 0;
        for (String element : java.util.List.of("toxic", "laceration", "plasma", "concussion", "magic", "lightning")) {
            FakePlayer p = player(t, "defender_pistol");
            p.getAttribute(BuiltInRegistries.ATTRIBUTE.getHolder(ScorchedSkills.id(element + "_damage")).orElseThrow()).setBaseValue(4);
            // Two rows, so that all have room.
            var cow = t.spawn(EntityType.COW, 1 + x % 3 * 2, 2, 2 + x / 3 * 2);
            cow.setNoAi(true);
            x++;
            cow.hurt(source(t, ScorchedGunsCompat.BULLET, p), 1);
            cows.put(element, cow);
            before.put(element, cow.getHealth());
        }
        t.runAfterDelay(3, () -> {
            cows.forEach((element, cow) -> {
                float dealt = before.get(element) - cow.getHealth();
                // The full lightning bar calls down a strike on top.
                if (element.equals("lightning")) t.assertTrue(dealt > 5.5, "lightning damage and its strike, not " + dealt);
                else {
                    // Wither may have hurt once already.
                    t.assertTrue(dealt >= 3.99 && dealt < 5.5, "added " + element + " damage of 4, not " + dealt);
                    t.assertTrue(cow.hasEffect(statuses.get(element)), element + " damage leaves its status");
                }
            });
            t.succeed();
        });
    }

    /** Bullets are asked before they hit, because players who can't hurt each other would never be reached. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void holyBulletsPassThroughAllies(GameTestHelper t) {
        FakePlayer p = player(t, "defender_pistol");
        ItemStack gun = p.getMainHandItem();
        var item = (top.ribs.scguns.item.GunItem) gun.getItem();
        var stats = item.getModifiedGun(gun);
        ProjectileEntity bullet = top.ribs.scguns.common.ProjectileManager.getInstance().getFactory(BuiltInRegistries.ITEM.getKey(stats.getProjectile().getItem()))
                .create(t.getLevel(), p, gun, item, stats);
        Wolf pet = still(t, EntityType.WOLF, 1);
        pet.tame(p);
        pet.setHealth(5);
        t.assertFalse(NeoForge.EVENT_BUS.post(new GunProjectileHitEvent(new EntityHitResult(pet), bullet)).isCanceled(), "ordinary bullets hit");
        learn(p, "engineering", "silver_bullets", 3);
        t.assertTrue(NeoForge.EVENT_BUS.post(new GunProjectileHitEvent(new EntityHitResult(pet), bullet)).isCanceled(), "holy bullets do not");
        near(t, pet.getHealth(), 8, "the ally's health");
        t.succeed();
    }
}
