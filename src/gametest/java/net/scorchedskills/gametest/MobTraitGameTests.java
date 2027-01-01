package net.scorchedskills.gametest;

import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.compat.Headshots;
import net.scorchedskills.element.Buildup;
import net.scorchedskills.element.Element;
import net.scorchedskills.element.LightningStrike;
import net.scorchedskills.element.StatusEffects;
import net.scorchedskills.worldtier.MobTrait;
import net.scorchedskills.worldtier.MobTraits;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Each mob trait and the status that stops it. */
@GameTestHolder(ScorchedSkills.MODID)
@PrefixGameTestTemplate(false)
public final class MobTraitGameTests {
    private static final String TEMPLATE = "igloo/top";
    private static final String NS = "minecraft";

    private static Mob husk(GameTestHelper t, int x, MobTrait... traits) {
        Mob mob = t.spawn(EntityType.HUSK, x, 2, 3);
        mob.setNoAi(true);
        mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
        mob.getAttribute(Attributes.ARMOR).setBaseValue(0);
        mob.setHealth(100);
        MobTraits.set(mob, List.of(traits));
        return mob;
    }

    private static FakePlayer player(GameTestHelper t) {
        FakePlayer p = new FakePlayer(t.getLevel(), new GameProfile(UUID.randomUUID(), "tester"));
        p.setPos(t.absoluteVec(new Vec3(1, 2, 1)));
        return p;
    }

    private static void hit(GameTestHelper t, Mob mob, ResourceKey<DamageType> type, Entity attacker, float damage) {
        mob.invulnerableTime = 0;
        mob.hurt(new DamageSource(t.getLevel().registryAccess().holderOrThrow(type), null, attacker), damage);
    }

    private static void near(GameTestHelper t, double got, double want, String what) {
        t.assertTrue(Math.abs(got - want) < 0.02, what + ": expected " + want + ", got " + got);
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void platedAndSwiftAreSavedAndCountered(GameTestHelper t) {
        Mob mob = husk(t, 3, MobTrait.PLATED, MobTrait.SWIFT);
        double speed = mob.getAttributeBaseValue(Attributes.MOVEMENT_SPEED);
        CompoundTag saved = new CompoundTag();
        mob.saveAsPassenger(saved);
        mob.discard();
        Mob loaded = (Mob) EntityType.loadEntityRecursive(saved, t.getLevel(), e -> e);
        loaded.setUUID(UUID.randomUUID());
        t.getLevel().addFreshEntity(loaded);
        t.assertTrue(MobTraits.of(loaded).equals(Set.of(MobTrait.PLATED, MobTrait.SWIFT)), "loaded with " + MobTraits.of(loaded));
        near(t, loaded.getArmorValue(), 10, "armor");
        near(t, loaded.getAttributeValue(Attributes.MOVEMENT_SPEED), speed * 1.3, "speed");
        loaded.addEffect(new MobEffectInstance(StatusEffects.MELTDOWN, 100));
        loaded.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 1));
        near(t, loaded.getArmorValue(), 5, "armor during a meltdown");
        t.assertTrue(loaded.getAttributeValue(Attributes.MOVEMENT_SPEED) < speed, "cold does not make up for it");
        MobTraits.set(loaded, List.of());
        near(t, loaded.getArmorValue(), 0, "armor without the trait");
        loaded.discard();
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void bleedingStopsRegeneration(GameTestHelper t) {
        Mob healing = husk(t, 2, MobTrait.REGENERATING), bleeding = husk(t, 4, MobTrait.REGENERATING);
        healing.setHealth(50);
        bleeding.setHealth(50);
        bleeding.addEffect(new MobEffectInstance(StatusEffects.LACERATED, 200));
        t.runAfterDelay(61, () -> {
            near(t, healing.getHealth(), 56, "three seconds of healing");
            t.assertTrue(bleeding.getHealth() < 50, "it bleeds and still heals: " + bleeding.getHealth());
            t.succeed();
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 200)
    public static void shroudedMobsShowThemselves(GameTestHelper t) {
        Mob quiet = husk(t, 2, MobTrait.SHROUDED), shooter = husk(t, 3, MobTrait.SHROUDED), holy = husk(t, 4, MobTrait.SHROUDED);
        t.runAfterDelay(2, () -> {
            t.assertTrue(quiet.isInvisible() && shooter.isInvisible() && holy.isInvisible(), "they are not hidden");
            Arrow arrow = new Arrow(t.getLevel(), shooter, new ItemStack(Items.ARROW), null);
            arrow.setPos(shooter.getX(), shooter.getY() + 20, shooter.getZ());
            t.getLevel().addFreshEntity(arrow);
            arrow.discard();
            holy.addEffect(new MobEffectInstance(MobEffects.GLOWING, 20));
        });
        t.runAfterDelay(5, () -> {
            t.assertTrue(quiet.isInvisible(), "the one that did nothing shows");
            t.assertFalse(shooter.isInvisible(), "the one that shot is hidden");
            t.assertFalse(holy.isInvisible(), "the one that glows is hidden");
        });
        t.runAfterDelay(40, () -> t.assertTrue(holy.isInvisible() && !shooter.isInvisible(), "glowing ended, and the shot was 2 seconds ago"));
        t.runAfterDelay(110, () -> {
            t.assertTrue(shooter.isInvisible(), "it does not hide again");
            t.succeed();
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 300)
    public static void lightningBreaksShields(GameTestHelper t) {
        FakePlayer p = player(t);
        Mob mob = husk(t, 3, MobTrait.SHIELDED);
        t.runAfterDelay(2, () -> {
            near(t, mob.getAbsorptionAmount(), 25, "the shield");
            hit(t, mob, ResourceKey.create(Registries.DAMAGE_TYPE, ScorchedSkills.id("lightning")), p, 10);
            near(t, mob.getHealth(), 100, "health behind the shield");
            near(t, mob.getAbsorptionAmount(), 15, "the shield after a hit");
            near(t, Buildup.get(mob).fill(mob, Element.LIGHTNING), 0.4, "statuses build up through the shield");
            hit(t, mob, LightningStrike.STRIKE, p, 4);
            near(t, mob.getAbsorptionAmount(), 0, "the shield after a strike");
            near(t, mob.getHealth(), 96, "the strike itself");
        });
        t.runAfterDelay(150, () -> near(t, mob.getAbsorptionAmount(), 0, "the shield after 7 seconds"));
        t.runAfterDelay(175, () -> {
            near(t, mob.getAbsorptionAmount(), 25, "the shield after 8 seconds");
            t.succeed();
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 200)
    public static void concussionsStopBlinking(GameTestHelper t) {
        // A floor of its own, out of reach of the other tests.
        for (BlockPos at : BlockPos.betweenClosed(-7, 40, -7, 13, 40, 13)) t.setBlock(at, Blocks.STONE);
        FakePlayer p = player(t);
        List<Mob> mobs = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            Mob mob = husk(t, 3, MobTrait.BLINKING);
            mob.setNoAi(false);
            ((net.minecraft.world.entity.PathfinderMob) mob).goalSelector.removeAllGoals(g -> true);
            ((net.minecraft.world.entity.PathfinderMob) mob).targetSelector.removeAllGoals(g -> true);
            mob.moveTo(t.absoluteVec(new Vec3(3.5, 41, 3.5)));
            mob.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
            mobs.add(mob);
        }
        Mob free = mobs.get(0), dazed = mobs.get(1);
        dazed.addEffect(new MobEffectInstance(StatusEffects.CONCUSSED, 200));
        Vec3 start = free.position();
        Vec3[] second = new Vec3[1];
        t.runAfterDelay(2, () -> mobs.forEach(m -> hit(t, m, DamageTypes.PLAYER_ATTACK, p, 1)));
        t.runAfterDelay(5, () -> {
            double moved = free.position().distanceTo(start);
            t.assertTrue(moved > 2.5 && moved < 7 && Math.abs(free.getY() - start.y) < 0.1, "it blinked from " + start + " to " + free.position());
            t.assertTrue(dazed.position().distanceTo(start) < 1, "a concussion does not stop it");
            second[0] = free.position();
            hit(t, free, DamageTypes.PLAYER_ATTACK, p, 1);
        });
        t.runAfterDelay(8, () -> t.assertTrue(free.position().distanceTo(second[0]) < 1, "it blinks again at once"));
        t.runAfterDelay(90, () -> {
            second[0] = free.position();
            hit(t, free, DamageTypes.PLAYER_ATTACK, p, 1);
        });
        t.runAfterDelay(93, () -> {
            t.assertTrue(free.position().distanceTo(second[0]) > 2.5, "it does not blink after 4 seconds");
            mobs.forEach(Entity::discard);
            for (BlockPos at : BlockPos.betweenClosed(-7, 40, -7, 13, 40, 13)) t.setBlock(at, Blocks.AIR);
            t.succeed();
        });
    }

    private static float dealt(GameTestHelper t, Mob mob, DamageSource source) {
        mob.setHealth(mob.getMaxHealth());
        mob.invulnerableTime = 0;
        mob.hurt(source, 10);
        return mob.getMaxHealth() - mob.getHealth();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void distanceAimAndCommandersCount(GameTestHelper t) {
        FakePlayer p = player(t);
        // High up and apart, so that commanders of other tests are out of reach.
        Vec3 base = t.absoluteVec(new Vec3(3.5, 60, 3.5));
        Mob warded = husk(t, 3, MobTrait.WARDED, MobTrait.THICK_SKINNED), thick = husk(t, 3, MobTrait.THICK_SKINNED), plain = husk(t, 3), commander = husk(t, 3, MobTrait.COMMANDING), other = husk(t, 3, MobTrait.COMMANDING);
        List<Mob> mobs = List.of(warded, thick, plain, commander, other);
        for (Mob mob : mobs) mob.setPos(base);
        commander.setPos(base.add(0, 30, 0));
        other.setPos(base.add(0, 30, 0));
        Arrow shot = new Arrow(t.getLevel(), p, new ItemStack(Items.ARROW), null);
        DamageSource melee = t.getLevel().damageSources().playerAttack(p), arrow = t.getLevel().damageSources().arrow(shot, p), beam = new DamageSource(melee.typeHolder(), null, p);
        p.setPos(base.add(7.5, 0, 0));
        near(t, dealt(t, warded, melee), 10, "a warded mob from 7.5 blocks");
        near(t, dealt(t, thick, arrow), 4, "a body shot on thick skin");
        near(t, dealt(t, thick, beam), 10, "a beam on thick skin");
        Headshots.begin(shot, true);
        near(t, dealt(t, thick, arrow), 10, "a headshot on thick skin");
        Headshots.end();
        p.setPos(base.add(9, 0, 0));
        near(t, dealt(t, warded, melee), 1, "a warded mob from 9 blocks");
        near(t, dealt(t, warded, arrow), 1, "only the strongest reduction counts");
        near(t, dealt(t, warded, t.getLevel().damageSources().magic()), 10, "damage that nobody deals");
        near(t, dealt(t, plain, melee), 10, "a mob without a commander");
        commander.setPos(base.add(5, 0, 0));
        other.setPos(base.add(5, 0, 0));
        near(t, dealt(t, plain, melee), 5, "a mob near a commander");
        near(t, dealt(t, commander, melee), 10, "a commander near another");
        mobs.forEach(Entity::discard);
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void rageAndLeeching(GameTestHelper t) {
        Mob angry = husk(t, 2, MobTrait.ENRAGED), leech = husk(t, 4, MobTrait.LEECHING), victim = husk(t, 3);
        double speed = angry.getAttributeValue(Attributes.MOVEMENT_SPEED);
        near(t, dealt(t, victim, t.getLevel().damageSources().mobAttack(angry)), 10, "a calm hit");
        angry.setHealth(49);
        leech.setHealth(50);
        near(t, dealt(t, victim, t.getLevel().damageSources().mobAttack(angry)), 15, "an enraged hit");
        for (int i = 0; i < 2; i++) dealt(t, victim, t.getLevel().damageSources().mobAttack(leech));
        near(t, leech.getHealth(), 60, "the leech after two hits in one second");
        t.runAfterDelay(3, () -> {
            near(t, angry.getAttributeValue(Attributes.MOVEMENT_SPEED), speed * 1.4, "speed in rage");
            angry.setHealth(100);
        });
        t.runAfterDelay(6, () -> near(t, angry.getAttributeValue(Attributes.MOVEMENT_SPEED), speed, "speed once healed"));
        t.runAfterDelay(25, () -> {
            dealt(t, victim, t.getLevel().damageSources().mobAttack(leech));
            near(t, leech.getHealth(), 70, "the leech a second later");
            t.succeed();
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void volatileMobsExplodeLate(GameTestHelper t) {
        Vec3 base = t.absoluteVec(new Vec3(3.5, 90, 3.5));
        Mob bomb = husk(t, 3, MobTrait.VOLATILE), near = husk(t, 3), far = husk(t, 3);
        for (Mob mob : List.of(bomb, near, far)) mob.setNoGravity(true);
        bomb.setPos(base);
        near.setPos(base.add(2, 0.5, 0));
        far.setPos(base.add(5, 0, 0));
        bomb.hurt(t.getLevel().damageSources().playerAttack(player(t)), 1000);
        t.assertTrue(bomb.isDeadOrDying(), "it lives");
        t.runAfterDelay(25, () -> near(t, near.getHealth(), 100, "before the explosion"));
        t.runAfterDelay(35, () -> {
            near(t, near.getHealth(), 88, "two blocks away");
            near(t, far.getHealth(), 100, "five blocks away");
            List.of(near, far).forEach(Entity::discard);
            t.succeed();
        });
    }

    /** Nobody should meet a trait without a counter. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void traitsOnlyWhereTheyCanBeStopped(GameTestHelper t) {
        t.assertTrue(MobTrait.REGENERATING.fits(EntityType.ZOMBIE.create(t.getLevel())), "a zombie can regenerate");
        t.assertFalse(MobTrait.REGENERATING.fits(EntityType.SKELETON.create(t.getLevel())), "a skeleton cannot bleed");
        t.assertTrue(MobTrait.THICK_SKINNED.fits(EntityType.ZOMBIE.create(t.getLevel())), "a zombie has a head");
        t.assertFalse(MobTrait.THICK_SKINNED.fits(EntityType.SLIME.create(t.getLevel())), "a slime has no head");
        t.assertFalse(MobTrait.BLINKING.fits(EntityType.ENDERMAN.create(t.getLevel())), "an enderman teleports anyway");
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void traitsFollowTheWorldTier(GameTestHelper t) {
        if (!ModList.get().isLoaded("apotheosis")) {
            ScorchedSkills.LOGGER.warn("Apotheosis is not installed: test skipped");
            t.succeed();
            return;
        }
        WorldTierChecks.traitsFollowTheWorldTier(t);
    }
}
