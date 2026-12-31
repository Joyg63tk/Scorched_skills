package net.scorchedskills.gametest;

import com.hollingsworth.arsnouveau.common.crafting.recipes.EnchantingApparatusRecipe;
import com.hollingsworth.arsnouveau.common.spell.effect.EffectHarm;
import com.hollingsworth.arsnouveau.common.spell.method.MethodProjectile;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.arcana.ActiveSkills.Result;
import net.scorchedskills.arcana.Mana;
import net.scorchedskills.arcana.SkillSlots;
import net.scorchedskills.armor.ArmorContent;
import net.scorchedskills.armor.ArmorSet;
import net.scorchedskills.armor.ArmorSets;
import net.scorchedskills.armor.Hexslinger;
import net.scorchedskills.armor.Miasma;
import net.scorchedskills.armor.PlagueDoctor;
import net.scorchedskills.armor.FrostWitch;
import net.scorchedskills.compat.Headshots;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.element.Element;
import net.scorchedskills.element.ElementAttributes;
import net.scorchedskills.element.StatusBuildup;
import net.scorchedskills.element.StatusEffects;
import net.scorchedskills.event.Triggers;
import net.scorchedskills.gun.GunSpells;
import top.ribs.scguns.entity.projectile.ProjectileEntity;

import static net.scorchedskills.gametest.ArmorGameTests.hurt;
import static net.scorchedskills.gametest.ArmorGameTests.near;
import static net.scorchedskills.gametest.ArmorGameTests.player;
import static net.scorchedskills.gametest.ArmorGameTests.wear;
import static net.scorchedskills.gametest.ElementalSetGameTests.arm;
import static net.scorchedskills.gametest.ElementalSetGameTests.shoot;

/** The Frost Witch, Plague Doctor and Hexslinger sets. The players here don't tick by themselves. */
@GameTestHolder(ScorchedSkills.MODID)
@PrefixGameTestTemplate(false)
public final class HunterSetGameTests {
    private static final String TEMPLATE = "igloo/top";
    private static final String NS = "minecraft";

    /** An enemy that poison works on, with 200 health and no armor. */
    private static Mob pillager(GameTestHelper t, ServerPlayer p, double x, double z) {
        Mob mob = t.spawn(EntityType.PILLAGER, new Vec3(4, 2, 3));
        mob.setNoAi(true);
        mob.getAttribute(Attributes.ARMOR).setBaseValue(0);
        mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);
        mob.setHealth(200);
        mob.setPos(p.position().add(x, 0, z));
        return mob;
    }

    private static void poison(LivingEntity target, ServerPlayer p, int ticks) {
        target.addEffect(new MobEffectInstance(MobEffects.POISON, ticks), p);
        Triggers.markAppliedBy(target, MobEffects.POISON.getRegisteredName(), p);
    }

    private static void clear(GameTestHelper t) {
        for (BlockPos pos : BlockPos.betweenClosed(0, 2, 0, 6, 5, 7)) t.setBlock(pos, Blocks.AIR);
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 6, 1, 7)) t.setBlock(pos, Blocks.STONE);
    }

    // Frost Witch

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void wrapsAndBoots(GameTestHelper t) {
        clear(t);
        ServerPlayer p = player(t);
        near(t, FrostWitch.friction(p, 0.98f), 0.98, "ice without the boots");
        wear(p, ArmorContent.FROSTBOUND_WRAPS, ArmorContent.SNOWSTEP_BOOTS);
        Arrow arrow = new Arrow(EntityType.ARROW, t.getLevel());
        p.invulnerableTime = 0;
        p.hurt(p.damageSources().arrow(arrow, null), 10);
        near(t, p.getHealth(), 11.5, "health after an arrow");
        near(t, hurt(p, 2), 2, "other damage");
        p.invulnerableTime = 0;
        near(t, p.hurt(p.damageSources().freeze(), 5) ? 1 : 0, 0, "damage from freezing");
        p.setTicksFrozen(100);
        FrostWitch.tick(p);
        near(t, p.getTicksFrozen(), 0, "ticks frozen");
        near(t, p.getAttributeValue(ElementAttributes.thresholdOf(Element.COLD)), 0.8, "cold needed with two pieces");
        near(t, FrostWitch.friction(p, 0.98f), 0.6, "ice with the boots");
        near(t, FrostWitch.friction(p, 0.5f), 0.5, "ground that is not slippery");
        BlockPos below = new BlockPos(3, 1, 3);
        t.setBlock(below, Blocks.WATER);
        p.setOnGround(true);
        p.setShiftKeyDown(true);
        FrostWitch.tick(p);
        t.assertBlockPresent(Blocks.WATER, below);
        p.setShiftKeyDown(false);
        FrostWitch.tick(p);
        t.assertBlockPresent(Blocks.FROSTED_ICE, below);
        t.assertBlockPresent(Blocks.STONE, below.east());
        p.discard();
        t.succeed();
    }

    /** A second of aiming marks; the tooth pays for headshots on the mark, once per shot, and for its death. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void hoodMarksAndToothPays(GameTestHelper t) {
        clear(t);
        ServerPlayer p = player(t, ArmorContent.RIME_SKULL, ArmorContent.BONE_CHARM);
        arm(p);
        Mob prey = pillager(t, p, 3, 0), other = pillager(t, p, 0, 3);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, prey.getBoundingBox().getCenter());
        for (int i = 0; i < 19; i++) FrostWitch.watch(p, true);
        t.assertTrue(FrostWitch.marked(p) == null, "marked too early");
        FrostWitch.watch(p, false);
        for (int i = 0; i < 19; i++) FrostWitch.watch(p, true);
        t.assertTrue(FrostWitch.marked(p) == null, "the second has to be without a break");
        FrostWitch.watch(p, true);
        t.assertTrue(FrostWitch.marked(p) == prey, "marked after a second");
        p.lookAt(EntityAnchorArgument.Anchor.EYES, other.getBoundingBox().getCenter());
        for (int i = 0; i < 20; i++) FrostWitch.watch(p, true);
        t.assertTrue(FrostWitch.marked(p) == other, "only the last one is marked");
        headshot(t, p, prey, 1, 5);
        near(t, Mana.amount(p), 200, "mana for a headshot on another");
        headshot(t, p, other, 2, 5);
        headshot(t, p, other, 2, 5);
        near(t, Mana.amount(p), 204, "mana for one headshot of two pellets");
        other.setHealth(1);
        shoot(t, p, other, 3, 10);
        t.assertTrue(other.isDeadOrDying(), "the shot kills");
        near(t, Mana.amount(p), 224, "mana for the kill");
        t.assertTrue(FrostWitch.marked(p) == null, "no mark on the dead");
        p.discard();
        t.succeed();
    }

    private static float headshot(GameTestHelper t, ServerPlayer p, LivingEntity target, int age, float damage) {
        ProjectileEntity bullet = ElementGameTests.bullet(t, (FakePlayer) p);
        bullet.tickCount = age;
        float before = target.getHealth();
        target.invulnerableTime = 0;
        Headshots.begin(bullet, true);
        try {
            target.hurt(ElementGameTests.from(t, ScorchedGunsCompat.BULLET, bullet, p), damage);
        } finally {
            Headshots.end();
        }
        return before - target.getHealth();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void grudgeAndAntlerBand(GameTestHelper t) {
        ServerPlayer p = player(t, ArmorContent.ANTLER_BAND);
        arm(p);
        Mob prey = pillager(t, p, 1, 0), other = pillager(t, p, 0, 1);
        float plain = headshot(t, p, prey, 1, 10);
        prey.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200));
        near(t, headshot(t, p, prey, 2, 10) / plain, 1.15, "a headshot on a slowed one");
        near(t, shoot(t, p, prey, 3, 10), 10, "a body shot");
        near(t, FrostWitch.grudge(p), 0, "grudge with one piece");
        prey.removeAllEffects();
        prey.setHealth(200);
        wear(p, ArmorContent.RIME_SKULL, ArmorContent.FROSTBOUND_WRAPS, ArmorContent.SNOWSTEP_BOOTS);
        near(t, shoot(t, p, prey, 10, 10), 10, "the first shot");
        near(t, shoot(t, p, prey, 10, 10), 10.4, "a pellet of the same shot counts with it");
        near(t, shoot(t, p, prey, 11, 10), 10.4, "the second shot");
        shoot(t, p, other, 11, 1);
        near(t, FrostWitch.grudge(p), 2, "a stray pellet does not end it");
        for (int i = 0; i < 8; i++) shoot(t, p, prey, 20 + i, 1);
        near(t, shoot(t, p, prey, 30, 10), 12.4, "the most");
        near(t, shoot(t, p, other, 31, 10), 10, "another enemy");
        near(t, FrostWitch.grudge(p), 1, "starts over");
        p.discard();
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void coldSnapAndDeadOfWinter(GameTestHelper t) {
        ServerPlayer p = player(t, ArmorContent.FROSTFUR_ROBE);
        arm(p);
        Mob prey = pillager(t, p, 1, 0);
        t.assertTrue(ArmorSets.tryUsePower(p, ArmorSet.FROST_WITCH) == Result.OK, "Cold Snap");
        near(t, Mana.amount(p), 165, "mana after Cold Snap");
        shoot(t, p, prey, 1, 1);
        t.assertTrue(prey.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && !StatusEffects.isStaggered(prey), "slowed but not frozen");
        t.assertTrue(!FrostWitch.isSnapLoaded(p), "used up");
        prey.removeAllEffects();
        wear(p, ArmorContent.RIME_SKULL, ArmorContent.FROSTBOUND_WRAPS, ArmorContent.SNOWSTEP_BOOTS, ArmorContent.ANTLER_BAND, ArmorContent.BONE_CHARM);
        SkillSlots.get(p).readyAt().clear();
        ArmorSets.tryUsePower(p, ArmorSet.FROST_WITCH);
        near(t, shoot(t, p, prey, 100, 10), 10, "the shot that freezes");
        t.assertTrue(prey.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "full right after it was full");
        t.assertTrue(StatusEffects.isStaggered(prey), "frozen solid");
        near(t, shoot(t, p, prey, 100, 10), 10.4, "a pellet of that shot");
        near(t, shoot(t, p, prey, 110, 10), 15.4, "the next shot");
        near(t, shoot(t, p, prey, 110, 10), 15.8, "its second pellet");
        near(t, shoot(t, p, prey, 120, 10), 10.8, "the one after it");
        SkillSlots.get(p).readyAt().clear();
        ArmorSets.tryUsePower(p, ArmorSet.FROST_WITCH);
        ItemStack coat = p.getItemBySlot(EquipmentSlot.CHEST);
        p.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        FrostWitch.tick(p);
        t.assertTrue(!FrostWitch.isSnapLoaded(p), "gone with the robe");
        p.setItemSlot(EquipmentSlot.CHEST, coat);
        // Bosses only get half of the cold and keep moving.
        Mob boss = t.spawn(EntityType.ELDER_GUARDIAN, new Vec3(4, 2, 3));
        boss.setNoAi(true);
        SkillSlots.get(p).readyAt().clear();
        ArmorSets.tryUsePower(p, ArmorSet.FROST_WITCH);
        double speed = boss.getAttributeValue(Attributes.MOVEMENT_SPEED);
        shoot(t, p, boss, 130, 0.5f);
        t.assertTrue(!boss.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && !StatusEffects.isStaggered(boss), "a boss is not frozen");
        near(t, boss.getAttributeValue(Attributes.MOVEMENT_SPEED) / speed, 0.3, "but slower");
        boss.discard();
        p.discard();
        t.succeed();
    }

    // Plague Doctor

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void maskBootsAndBreeches(GameTestHelper t) {
        ServerPlayer p = player(t);
        p.addEffect(new MobEffectInstance(MobEffects.POISON, 200));
        wear(p, ArmorContent.BEAKED_MASK, ArmorContent.WAXED_BREECHES, ArmorContent.GRAVEDIGGER_BOOTS);
        PlagueDoctor.tick(p);
        t.assertTrue(!p.hasEffect(MobEffects.POISON), "the mask cures");
        t.assertTrue(!p.addEffect(new MobEffectInstance(MobEffects.POISON, 200)), "no poison");
        t.assertTrue(p.addEffect(new MobEffectInstance(MobEffects.WITHER, 1)), "other effects");
        p.removeAllEffects();
        near(t, p.getAttributeValue(Attributes.MOVEMENT_EFFICIENCY), 1, "speed on soul sand");
        t.assertTrue(PlagueDoctor.walksThrough(p, Blocks.COBWEB.defaultBlockState()), "through cobwebs");
        t.assertTrue(!PlagueDoctor.walksThrough(p, Blocks.POWDER_SNOW.defaultBlockState()), "not through snow");
        near(t, p.getAttributeValue(ElementAttributes.potencyOf(Element.TOXIC)), 1.4, "longer poison");
        Mob sick = pillager(t, p, 1, 0);
        near(t, hitBy(p, sick), 4, "damage from a healthy enemy");
        sick.addEffect(new MobEffectInstance(MobEffects.POISON, 200));
        near(t, hitBy(p, sick), 4, "damage from one poisoned by someone else");
        poison(sick, p, 200);
        near(t, hitBy(p, sick), 3.4, "damage from one that the player poisoned");
        p.discard();
        t.succeed();
    }

    private static float hitBy(ServerPlayer p, Mob attacker) {
        p.setHealth(20);
        p.invulnerableTime = 0;
        p.hurt(p.damageSources().source(net.minecraft.world.damagesource.DamageTypes.MOB_PROJECTILE, attacker), 4);
        return 20 - p.getHealth();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void vectorRingAndLeechJar(GameTestHelper t) {
        ServerPlayer p = player(t, ArmorContent.VECTOR_RING);
        arm(p);
        Mob sick = pillager(t, p, 1, 0);
        near(t, shoot(t, p, sick, 1, 10), 10, "no statuses");
        poison(sick, p, 2000);
        sick.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 2000));
        near(t, shoot(t, p, sick, 2, 10), 10.6, "two statuses");
        sick.addEffect(new MobEffectInstance(MobEffects.WITHER, 2000));
        sick.addEffect(new MobEffectInstance(MobEffects.GLOWING, 2000));
        sick.igniteForSeconds(100);
        sick.addEffect(new MobEffectInstance(StatusEffects.LACERATED, 2000));
        near(t, shoot(t, p, sick, 3, 10), 11.5, "six statuses");
        sick.removeAllEffects();
        sick.clearFire();
        poison(sick, p, 2000);
        p.setHealth(10);
        var source = new net.minecraft.world.damagesource.DamageSource(t.getLevel().registryAccess().holderOrThrow(net.neoforged.neoforge.common.NeoForgeMod.POISON_DAMAGE));
        Mob other = pillager(t, p, 0, 1);
        poison(other, p, 2000);
        other.hurt(source, 4);
        near(t, p.getHealth(), 10, "nothing without the jar");
        wear(p, ArmorContent.LEECH_JAR);
        float before = sick.getHealth();
        sick.invulnerableTime = 0;
        sick.hurt(source, 8);
        near(t, before - sick.getHealth(), 9.2, "poison is 15% stronger with two pieces");
        near(t, p.getHealth(), 10.92, "health from it");
        near(t, Mana.amount(p), 202.3, "mana from it");
        sick.invulnerableTime = 0;
        sick.hurt(source, 40);
        near(t, Mana.amount(p), 203, "no more than 3 in a second");
        p.discard();
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void contagionSpreadsHalf(GameTestHelper t) {
        ServerPlayer p = player(t, ArmorContent.BEAKED_MASK, ArmorContent.WAXED_BREECHES, ArmorContent.VECTOR_RING);
        Mob sick = pillager(t, p, 1, 0), next = pillager(t, p, 2, 0), far = pillager(t, p, 9, 0);
        poison(sick, p, 200);
        sick.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 1));
        StatusBuildup.ignite(sick, p, net.scorchedskills.element.Buildup.get(sick), 40);
        float burn = net.scorchedskills.element.Buildup.get(sick).burnDamage(sick);
        t.assertTrue(burn > 1, "burns");
        Mob early = pillager(t, p, 1, 1);
        poison(early, p, 200);
        early.hurt(early.damageSources().genericKill(), 10000);
        t.assertTrue(!next.hasEffect(MobEffects.POISON), "not with three pieces");
        wear(p, ArmorContent.LEECH_JAR);
        sick.hurt(sick.damageSources().genericKill(), 10000);
        near(t, next.getEffect(MobEffects.POISON).getDuration(), 100, "ticks of poison");
        near(t, next.getEffect(MobEffects.WITHER).getDuration(), 50, "ticks of wither");
        near(t, next.getEffect(MobEffects.WITHER).getAmplifier(), 1, "level of wither");
        near(t, net.scorchedskills.element.Buildup.get(next).burnDamage(next), burn, "the burn");
        t.assertTrue(Triggers.appliedBy(next, MobEffects.POISON) == p, "still the player's poison");
        t.assertTrue(!far.hasEffect(MobEffects.POISON), "not that far");
        p.discard();
        t.succeed();
    }

    /** The cloud poisons enemies and weakens them; with the whole set the poison there runs twice as fast and kills. */
    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 260)
    public static void miasmaAndNoKnownCure(GameTestHelper t) {
        clear(t);
        ServerPlayer p = player(t, ArmorContent.APOTHECARY_COAT);
        p.setXRot(90);
        Mob inside = pillager(t, p, 2, 0), outside = pillager(t, p, -8, 0);
        inside.setNoGravity(true);
        outside.setNoGravity(true);
        Mob[] weak = new Mob[1];
        t.assertTrue(ArmorSets.tryUsePower(p, ArmorSet.PLAGUE_DOCTOR) == Result.OK, "Miasma");
        near(t, Mana.amount(p), 165, "mana after Miasma");
        near(t, hitBy(p, outside), 4, "damage from outside");
        near(t, hitBy(p, inside), 3.4, "damage from inside");
        t.runAfterDelay(65, () -> {
            t.assertTrue(inside.hasEffect(MobEffects.POISON), "poisoned inside");
            t.assertTrue(!outside.hasEffect(MobEffects.POISON), "not outside");
            t.getLevel().getEntitiesOfClass(Miasma.class, p.getBoundingBox().inflate(8)).forEach(net.minecraft.world.entity.Entity::discard);
            inside.removeAllEffects();
            inside.setHealth(1);
            poison(inside, p, 400);
        });
        t.runAfterDelay(100, () -> {
            near(t, inside.getHealth(), 1, "poison spares the last point");
            wear(p, ArmorContent.BEAKED_MASK, ArmorContent.WAXED_BREECHES, ArmorContent.GRAVEDIGGER_BOOTS, ArmorContent.VECTOR_RING, ArmorContent.LEECH_JAR);
            SkillSlots.get(p).readyAt().clear();
            inside.setHealth(100);
            weak[0] = pillager(t, p, 0, 2);
            weak[0].setHealth(1);
            inside.removeAllEffects();
            poison(inside, p, 1000);
            poison(weak[0], p, 1000);
            ArmorSets.tryUsePower(p, ArmorSet.PLAGUE_DOCTOR);
        });
        t.runAfterDelay(200, () -> {
            int left = inside.getEffect(MobEffects.POISON).getDuration();
            t.assertTrue(left >= 790 && left <= 810, "twice as fast: " + left + " ticks left of 1000 after 100");
            t.assertTrue(weak[0].isDeadOrDying(), "the poison of a whole set kills");
            p.discard();
            t.succeed();
        });
    }

    // Hexslinger

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void brimChapsVialAndMana(GameTestHelper t) {
        ServerPlayer p = player(t);
        float max = Mana.max(p);
        p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 200));
        wear(p, ArmorContent.SEERS_BRIM);
        Hexslinger.tick(p, false);
        t.assertTrue(!p.hasEffect(MobEffects.BLINDNESS) && !p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 200)), "sees");
        wear(p, ArmorContent.WARDED_CHAPS);
        Hexslinger.tick(p, false);
        near(t, Mana.max(p) - max, 60, "max mana of the bonus");
        near(t, hurt(p, 10), 8, "damage with mana");
        near(t, Mana.amount(p), 194, "mana for 2 points");
        Mana.set(p, 3);
        near(t, hurt(p, 10), 9, "damage with mana for one point");
        near(t, Mana.amount(p), 0, "no mana left");
        wear(p, ArmorContent.SOUL_VIAL);
        Mob prey = pillager(t, p, 1, 0);
        prey.hurt(p.damageSources().playerAttack(p), 10000);
        near(t, Mana.amount(p), Mana.max(p) * 0.08, "mana for a kill");
        p.discard();
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void bootsHoverWhileAiming(GameTestHelper t) {
        ServerPlayer p = player(t, ArmorContent.LIGHTFOOT_BOOTS);
        double gravity = p.getAttributeValue(Attributes.GRAVITY);
        p.setOnGround(false);
        Hexslinger.tick(p, true);
        p.setPos(p.position().add(0, 1, 0));
        Hexslinger.tick(p, true);
        near(t, 100 * p.getAttributeValue(Attributes.GRAVITY), 100 * gravity, "a jump goes on");
        p.setPos(p.position().add(0, -0.1, 0));
        p.fallDistance = 5;
        Hexslinger.tick(p, true);
        near(t, 100 * p.getAttributeValue(Attributes.GRAVITY), 0, "hovers once it falls");
        near(t, p.fallDistance, 0, "fall distance");
        for (int i = 0; i < 19; i++) Hexslinger.tick(p, true);
        near(t, Mana.amount(p), 196, "mana for a second");
        Hexslinger.tick(p, false);
        near(t, 100 * p.getAttributeValue(Attributes.GRAVITY), 100 * gravity, "falls without aiming");
        p.setPos(p.position().add(0, -0.1, 0));
        Mana.set(p, 0.1f);
        Hexslinger.tick(p, true);
        near(t, 100 * p.getAttributeValue(Attributes.GRAVITY), 100 * gravity, "falls without mana");
        p.discard();
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void overflowAddsMagic(GameTestHelper t) {
        ServerPlayer p = player(t, ArmorContent.SEERS_BRIM, ArmorContent.WARDED_CHAPS, ArmorContent.LIGHTFOOT_BOOTS, ArmorContent.CARTRIDGE_RING);
        arm(p);
        Mob prey = pillager(t, p, 1, 0);
        Hexslinger.tick(p, false);
        Mana.spend(p, 30);
        Hexslinger.tick(p, false);
        near(t, Hexslinger.overflow(p), 0, "shots after 30 mana");
        Mana.spend(p, 25);
        Hexslinger.tick(p, false);
        near(t, Hexslinger.overflow(p), 5, "shots after 55 mana");
        for (int i = 0; i < 4; i++) shoot(t, p, prey, 1, 5);
        near(t, Hexslinger.overflow(p), 4, "one shot of four pellets");
        Hexslinger.tick(p, false);
        near(t, 200 - prey.getHealth(), 24, "20% more");
        p.discard();
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void unboundPhraseAndSpeakInTongues(GameTestHelper t) {
        ServerPlayer p = player(t, ArmorContent.GUNSLINGERS_MANTLE);
        arm(p);
        Mob prey = pillager(t, p, 1, 0), second = pillager(t, p, 2, 0);
        t.assertTrue(ArmorSets.tryUsePower(p, ArmorSet.HEXSLINGER) == Result.NO_EFFECT, "needs a spell on the gun");
        near(t, Mana.amount(p), 200, "at no cost");
        ItemStack gun = GunSpellGameTests.reactive(t, p.getMainHandItem(), 1, MethodProjectile.INSTANCE, EffectHarm.INSTANCE);
        p.setItemSlot(EquipmentSlot.MAINHAND, gun);
        int cost = GunSpells.spell(gun).getCost();
        near(t, shoot(t, p, prey, 1, 10), 15, "an ordinary cast");
        near(t, shoot(t, p, prey, 2, 10), 10, "waits");
        Mana.set(p, 200);
        t.assertTrue(ArmorSets.tryUsePower(p, ArmorSet.HEXSLINGER) == Result.OK, "Unbound Phrase");
        near(t, shoot(t, p, prey, 3, 10), 15, "casts at once");
        near(t, Mana.amount(p), 170 - Math.ceil(cost / 2.0), "for half the mana");
        near(t, shoot(t, p, prey, 3, 10), 10, "once per shot");
        shoot(t, p, prey, 4, 10);
        near(t, shoot(t, p, prey, 5, 10), 15, "the third");
        near(t, shoot(t, p, prey, 6, 10), 10, "no fourth");
        near(t, 200 - second.getHealth(), 0, "no second enemy yet");
        wear(p, ArmorContent.SEERS_BRIM, ArmorContent.WARDED_CHAPS, ArmorContent.LIGHTFOOT_BOOTS, ArmorContent.SOUL_VIAL);
        near(t, Hexslinger.spellWait(p), 1, "wait without the ring");
        wear(p, ArmorContent.CARTRIDGE_RING);
        near(t, Hexslinger.spellWait(p), 0.75, "wait with the ring");
        SkillSlots.get(p).readyAt().clear();
        Mana.set(p, 200);
        ArmorSets.tryUsePower(p, ArmorSet.HEXSLINGER);
        prey.setHealth(200);
        near(t, shoot(t, p, prey, 7, 10), 15.75, "the ring's stronger spell");
        near(t, 200 - second.getHealth(), 5.75, "strikes the second enemy");
        near(t, Mana.amount(p), 170 - Math.ceil(cost / 2.0), "which costs nothing");
        near(t, Hexslinger.phrases(p), 2, "shots left");
        prey.setHealth(1);
        shoot(t, p, prey, 8, 10);
        near(t, Hexslinger.phrases(p), 3, "a kill adds one");
        p.discard();
        t.succeed();
    }

    // Changing a piece into that of another set

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void piecesChangeSets(GameTestHelper t) {
        var recipes = t.getLevel().getRecipeManager();
        for (int i = 0; i < ArmorContent.PIECES.size(); i++) {
            var piece = ArmorContent.PIECES.get(i);
            var recipe = recipes.byKey(piece.getId().withSuffix("_from_set")).orElse(null);
            t.assertTrue(recipe != null && recipe.value() instanceof EnchantingApparatusRecipe, piece.getId() + " can be made from another set");
            var apparatus = (EnchantingApparatusRecipe) recipe.value();
            t.assertTrue(apparatus.result().is(piece.get()), piece.getId() + " is the result");
            for (int j = 0; j < ArmorContent.PIECES.size(); j++) {
                boolean fits = i % 6 == j % 6 && i != j;
                t.assertTrue(apparatus.reagent().test(new ItemStack(ArmorContent.PIECES.get(j).get())) == fits, piece.getId() + " from " + ArmorContent.PIECES.get(j).getId());
            }
        }
        t.succeed();
    }
}
