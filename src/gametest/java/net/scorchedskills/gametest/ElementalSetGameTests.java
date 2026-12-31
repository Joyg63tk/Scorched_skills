package net.scorchedskills.gametest;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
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
import net.scorchedskills.armor.Dragoon;
import net.scorchedskills.armor.Stormrider;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.element.Element;
import net.scorchedskills.element.ElementAttributes;
import top.ribs.scguns.entity.projectile.ProjectileEntity;

import static net.scorchedskills.gametest.ArmorGameTests.hurt;
import static net.scorchedskills.gametest.ArmorGameTests.near;
import static net.scorchedskills.gametest.ArmorGameTests.player;
import static net.scorchedskills.gametest.ArmorGameTests.wear;

/** The Dragoon and the Stormrider sets. The players here don't tick by themselves. */
@GameTestHolder(ScorchedSkills.MODID)
@PrefixGameTestTemplate(false)
public final class ElementalSetGameTests {
    private static final String TEMPLATE = "igloo/top";
    private static final String NS = "minecraft";

    static void arm(ServerPlayer p) {
        p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("scguns", "marlin"))));
    }

    /** A pellet that hits. Those of the same age are of the same shot. Returns the damage it deals. */
    static float shoot(GameTestHelper t, ServerPlayer p, LivingEntity target, int age, float damage) {
        ProjectileEntity bullet = ElementGameTests.bullet(t, (FakePlayer) p);
        bullet.tickCount = age;
        float before = target.getHealth();
        target.invulnerableTime = 0;
        target.hurt(ElementGameTests.from(t, ScorchedGunsCompat.BULLET, bullet, p), damage);
        return before - target.getHealth();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void chapsStopFire(GameTestHelper t) {
        ServerPlayer p = player(t, ArmorContent.DRAKESCALE_GREAVES);
        p.hurt(p.damageSources().inFire(), 5);
        p.hurt(p.damageSources().onFire(), 5);
        near(t, p.getHealth(), 20, "health in a fire");
        p.hurt(p.damageSources().lava(), 4);
        near(t, p.getHealth(), 18, "health in lava");
        near(t, hurt(p, 4), 4, "other damage");
        p.discard();
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void hotSolesCountBurningEnemies(GameTestHelper t) {
        ServerPlayer p = player(t, ArmorContent.TALON_BOOTS);
        double speed = p.getAttributeValue(Attributes.MOVEMENT_SPEED);
        for (int i = 0; i < 6; i++) {
            var husk = ElementGameTests.big(t, 4);
            husk.igniteForSeconds(10);
            p.tickCount = 5;
            Dragoon.tick(p);
            near(t, 100 * p.getAttributeValue(Attributes.MOVEMENT_SPEED) / speed, 100 + Math.min(20, 5 * (i + 1)), "speed with " + (i + 1) + " burning");
        }
        p.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        p.tickCount = 6;
        Dragoon.tick(p);
        near(t, p.getAttributeValue(Attributes.MOVEMENT_SPEED) / speed, 1, "speed without them");
        p.discard();
        t.succeed();
    }

    /** Ring: 10% to burning ones. Four pieces: Pressure once per shot, however many pellets, with 1.5% each. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void ringAndPressure(GameTestHelper t) {
        ServerPlayer p = player(t, ArmorContent.CINDER_RING);
        arm(p);
        var husk = ElementGameTests.big(t, 4);
        near(t, shoot(t, p, husk, 1, 10), 10, "a hit on one that does not burn");
        husk.igniteForSeconds(100);
        near(t, shoot(t, p, husk, 2, 10), 11, "a hit on a burning one");
        near(t, Dragoon.pressure(p), 0, "Pressure with one piece");
        husk.clearFire();
        wear(p, ArmorContent.DRAKE_HELM, ArmorContent.DRAKESCALE_GREAVES, ArmorContent.TALON_BOOTS);
        Dragoon.tick(p);
        near(t, p.getAttributeValue(ElementAttributes.potencyOf(Element.FIRE)), 1.25, "stronger burns");
        for (int i = 0; i < 5; i++) shoot(t, p, husk, 3, 1);
        near(t, Dragoon.pressure(p), 1, "Pressure after five pellets of a shot");
        for (int i = 0; i < 20; i++) shoot(t, p, husk, 10 + i, 1);
        near(t, Dragoon.pressure(p), 10, "the most Pressure");
        near(t, shoot(t, p, husk, 50, 10), 11.5, "a hit with 10 Pressure");
        near(t, hurt(p, 10), 9, "damage taken with 10 Pressure");
        var far = ElementGameTests.big(t, 4);
        far.setPos(p.position().add(9, 0, 0));
        t.runAfterDelay(60, () -> shoot(t, p, far, 60, 1));
        t.runAfterDelay(85, () -> {
            near(t, Dragoon.pressure(p), 0, "Pressure 4 seconds after the last close hit");
            p.discard();
            t.succeed();
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void overpressureAndTheValve(GameTestHelper t) {
        ServerPlayer p = player(t, ArmorContent.DRAKE_HELM, ArmorContent.FURNACEHEART_CUIRASS, ArmorContent.DRAKESCALE_GREAVES, ArmorContent.TALON_BOOTS, ArmorContent.CINDER_RING);
        arm(p);
        var husk = ElementGameTests.big(t, 4);
        var far = ElementGameTests.big(t, 4);
        far.setPos(p.position().add(0, 0, 7));
        t.assertTrue(ArmorSets.tryUsePower(p, ArmorSet.DRAGOON) == Result.OK, "Overpressure");
        near(t, Mana.amount(p), 170, "mana after Overpressure");
        t.assertTrue(husk.isOnFire() && !far.isOnFire(), "burns within 5 blocks");
        t.assertTrue(husk.getDeltaMovement().horizontalDistance() > 0.3, "throws back");
        for (int i = 0; i < 10; i++) shoot(t, p, husk, i, 1);
        SkillSlots.get(p).readyAt().clear();
        ArmorSets.tryUsePower(p, ArmorSet.DRAGOON);
        near(t, Mana.amount(p), 140, "not free with five pieces");
        t.assertTrue(!far.isOnFire(), "nor larger");
        wear(p, ArmorContent.PILOT_LIGHT);
        SkillSlots.get(p).readyAt().clear();
        ArmorSets.tryUsePower(p, ArmorSet.DRAGOON);
        near(t, Mana.amount(p), 140, "free with the whole set");
        t.assertTrue(far.isOnFire(), "burns within 8 blocks");
        // A burning death gives mana and health, and spreads.
        var next = ElementGameTests.big(t, 4);
        next.setPos(husk.position().add(2, 0, 0));
        p.setHealth(10);
        husk.hurt(husk.damageSources().genericKill(), 10000);
        t.assertTrue(next.isOnFire(), "the fire spreads");
        near(t, Mana.amount(p), 148, "mana from a burning death");
        near(t, p.getHealth(), 12, "health from a burning death");
        p.discard();
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void chapsHeelsAndCell(GameTestHelper t) {
        ServerPlayer p = player(t, ArmorContent.LIVE_WIRE_HAIDATE, ArmorContent.STATIC_CELL);
        double speed = p.getAttributeValue(Attributes.MOVEMENT_SPEED);
        Stormrider.tick(p);
        near(t, p.getAttributeValue(Attributes.MOVEMENT_SPEED) / speed, 1.1, "speed with two pieces");
        near(t, p.getAttributeValue(ElementAttributes.potencyOf(Element.LIGHTNING)), 1.2, "stronger strikes");
        p.setOnGround(true);
        near(t, hurt(p, 5), 5, "damage on the ground");
        p.setOnGround(false);
        near(t, hurt(p, 5), 4, "damage in the air");
        p.setOnGround(true);
        p.setSprinting(true);
        near(t, hurt(p, 5), 4, "damage while sprinting");
        p.setHealth(20);
        p.causeFallDamage(10, 1, p.damageSources().fall());
        t.assertTrue(p.getHealth() < 20, "falling hurts without the boots");
        p.setHealth(20);
        wear(p, ArmorContent.SPRING_GETA);
        p.causeFallDamage(10, 1, p.damageSources().fall());
        near(t, p.getHealth(), 20, "health after a fall");
        // Four blocks, then far too many, then a teleport.
        p.tickCount = 1;
        for (int i = 0; i < 4; i++) step(p, 1);
        p.tickCount = 20;
        Stormrider.tick(p);
        near(t, Mana.amount(p), 201, "mana for 4 blocks");
        p.tickCount = 1;
        for (int i = 0; i < 20; i++) step(p, i % 2 == 0 ? 2 : -2);
        p.tickCount = 20;
        Stormrider.tick(p);
        near(t, Mana.amount(p), 203.5, "no more than 2.5 mana in a second");
        p.tickCount = 1;
        step(p, 50);
        p.tickCount = 20;
        Stormrider.tick(p);
        near(t, Mana.amount(p), 203.5, "none for a teleport");
        p.discard();
        t.succeed();
    }

    private static void step(ServerPlayer p, double blocks) {
        p.setPos(p.position().add(blocks, 0, 0));
        Stormrider.tick(p);
    }

    /** The ring's arc and the extra lightning of a charge, both once per shot of any number of pellets. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void bandAndRollingThunder(GameTestHelper t) {
        ServerPlayer p = player(t, ArmorContent.COPPER_BAND);
        arm(p);
        Stormrider.tick(p);
        var husk = ElementGameTests.big(t, 4);
        var other = ElementGameTests.big(t, 4);
        var third = ElementGameTests.big(t, 4);
        other.setPos(husk.position().add(0, 0, 2));
        third.setPos(husk.position().add(0, 0, 4));
        for (int i = 0; i < 4; i++) shoot(t, p, husk, 1, 5);
        near(t, 200 - husk.getHealth(), 20, "four pellets");
        Stormrider.tick(p);
        near(t, 200 - other.getHealth(), 4, "the arc of all four");
        near(t, 200 - third.getHealth(), 0, "only one arc");
        near(t, 200 - husk.getHealth(), 20, "no charge yet");
        p.getInventory().clearContent();
        arm(p);
        wear(p, ArmorContent.STORM_KABUTO, ArmorContent.DYNAMO_DOMARU, ArmorContent.SPRING_GETA, ArmorContent.STATIC_CELL);
        Vec3 at = p.position();
        for (int i = 0; i < 5; i++) step(p, i % 2 == 0 ? 2 : -2);
        near(t, Stormrider.charges(p), 0, "charges for walking");
        p.setSprinting(true);
        for (int i = 0; i < 40; i++) step(p, i % 2 == 0 ? 2 : -2);
        near(t, Stormrider.charges(p), 3, "charges for running");
        p.setPos(at);
        float before = husk.getHealth();
        for (int i = 0; i < 4; i++) shoot(t, p, husk, 5, 5);
        near(t, Stormrider.charges(p), 2, "one charge for one shot");
        Stormrider.tick(p);
        near(t, before - husk.getHealth(), 25, "a charged shot");
        p.discard();
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void arcDashAndEyeOfTheStorm(GameTestHelper t) {
        ServerPlayer p = player(t, ArmorContent.STORM_KABUTO, ArmorContent.DYNAMO_DOMARU, ArmorContent.LIVE_WIRE_HAIDATE, ArmorContent.SPRING_GETA, ArmorContent.COPPER_BAND);
        p.setYRot(-90);
        var husk = ElementGameTests.big(t, 4);
        husk.setTarget(p);
        t.assertTrue(Stormrider.stalkers(p).contains(husk), "the goggles find who is after the player");
        t.assertTrue(ArmorSets.tryUsePower(p, ArmorSet.STORMRIDER) == Result.OK, "Arc Dash");
        near(t, Mana.amount(p), 180, "mana after Arc Dash");
        for (int i = 0; i < 6; i++) Stormrider.tick(p);
        near(t, 200 - husk.getHealth(), 8, "one shock in a dash");
        near(t, p.getDeltaMovement().horizontalDistance(), 0.3, "speed after it");
        SkillSlots.get(p).readyAt().clear();
        wear(p, ArmorContent.STATIC_CELL);
        ArmorSets.tryUsePower(p, ArmorSet.STORMRIDER);
        for (int i = 0; i < 6; i++) Stormrider.tick(p);
        t.assertTrue(SkillSlots.get(p).onCooldown(ArmorSet.STORMRIDER.powerKey(), t.getLevel().getGameTime()), "cooldown without a kill");
        near(t, 200 - husk.getHealth(), 16, "the second dash");
        husk.setHealth(5);
        t.runAfterDelay(2, () -> {
            t.assertTrue(husk.isDeadOrDying(), "the strike where the dash ends kills");
            t.assertTrue(!SkillSlots.get(p).onCooldown(ArmorSet.STORMRIDER.powerKey(), t.getLevel().getGameTime()), "ready again after a kill");
            p.discard();
            t.succeed();
        });
    }

    /** Four pieces each of two sets, and never two whole ones. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void setsMix(GameTestHelper t) {
        ServerPlayer p = player(t, ArmorContent.DRAKE_HELM, ArmorContent.FURNACEHEART_CUIRASS, ArmorContent.LIVE_WIRE_HAIDATE, ArmorContent.SPRING_GETA, ArmorContent.CINDER_RING, ArmorContent.PILOT_LIGHT);
        ArmorGameTests.put(p, new ItemStack(ArmorContent.COPPER_BAND.get()), 1);
        ArmorGameTests.put(p, new ItemStack(ArmorContent.STATIC_CELL.get()), 1);
        near(t, ArmorSets.bonuses(p, ArmorSet.DRAGOON), 2, "Dragoon bonuses");
        near(t, ArmorSets.bonuses(p, ArmorSet.STORMRIDER), 2, "Stormrider bonuses");
        t.assertTrue(ArmorSets.power(p) == ArmorSet.DRAGOON, "the chestplate's power");
        p.discard();
        t.succeed();
    }
}
