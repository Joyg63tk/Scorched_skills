package net.scorchedskills.gametest;

import com.hollingsworth.arsnouveau.api.util.ManaUtil;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.Items;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.arcana.ActiveSkills;
import net.scorchedskills.arcana.ActiveSkills.Result;
import net.scorchedskills.arcana.ArcanaEvents;
import net.scorchedskills.arcana.Mana;
import net.scorchedskills.arcana.SkillSlots;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.event.Movement;
import net.scorchedskills.event.PlayerEvents;
import net.scorchedskills.event.Triggers;
import net.scorchedskills.item.ModItems;
import net.scorchedskills.gadget.BoilerPlate;
import net.scorchedskills.gadget.ClockworkSentry;
import net.scorchedskills.gadget.SatchelCharge;
import net.scorchedskills.gadget.TinDouble;
import net.scorchedskills.gun.FreeRounds;
import net.scorchedskills.gun.HammerFan;
import net.scorchedskills.keyword.Keywords;
import net.scorchedskills.player.PlayerSkills;
import net.scorchedskills.skill.SkillEffect;
import net.scorchedskills.skill.SkillTrees;
import net.scorchedskills.skill.Trigger;
import net.scorchedskills.status.Statuses;
import top.ribs.scguns.common.Gun;
import top.ribs.scguns.item.GunItem;
import top.ribs.scguns.util.GunModifierHelper;

import java.util.List;
import java.util.UUID;

/** Mana, active talents and the Arcana Gem. Run with: gradlew runGameTestServer */
@GameTestHolder(ScorchedSkills.MODID)
@PrefixGameTestTemplate(false)
public final class ArcanaGameTests {
    private static final String TEMPLATE = "igloo/top";
    private static final String NS = "minecraft";
    private static final String BACKBLAST = key("demolition", "backblast");
    private static final String FABRICATOR = key("engineering", "field_fabricator");

    private static String key(String tree, String node) {
        return PlayerSkills.key(ScorchedSkills.id(tree), node);
    }

    private static FakePlayer player(GameTestHelper t, ItemStack held) {
        FakePlayer p = new FakePlayer(t.getLevel(), new GameProfile(UUID.randomUUID(), "tester"));
        p.setPos(t.absoluteVec(new Vec3(2, 2, 2)));
        p.setItemInHand(InteractionHand.MAIN_HAND, held);
        return p;
    }

    private static ItemStack pistol(int ammo) {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("scguns", "defender_pistol")));
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt(ScorchedGunsCompat.AMMO_TAG, ammo));
        return stack;
    }

    /** Clears the igloo away, for a free view and way. Zombies burn in the sun then, husks do not. */
    private static void open(GameTestHelper t) {
        for (BlockPos pos : BlockPos.betweenClosed(0, 2, 0, 6, 5, 7)) t.setBlock(pos, Blocks.AIR);
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 6, 1, 7)) t.setBlock(pos, Blocks.STONE);
    }

    private static void learn(FakePlayer p, String key, int rank) {
        PlayerSkills.get(p).ranks().put(key, rank);
        PlayerEvents.refreshAttributes(p);
    }

    private static void near(GameTestHelper t, double actual, double expected, String what) {
        t.assertTrue(Math.abs(actual - expected) < 0.01, what + ": expected " + expected + ", got " + actual);
    }

    private static void same(GameTestHelper t, Object actual, Object expected, String what) {
        t.assertTrue(actual.equals(expected), what + ": expected " + expected + ", got " + actual);
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void talentsRaiseArsMana(GameTestHelper t) {
        FakePlayer p = player(t, ItemStack.EMPTY);
        near(t, Mana.max(p), 100, "Ars Nouveau's base maximum");
        near(t, ManaUtil.getManaRegen(p), 5, "Ars Nouveau's base regeneration");
        Mana.set(p, 98);
        near(t, Mana.add(p, 5), 2, "added up to the maximum");
        near(t, Mana.amount(p), 100, "full");
        t.assertFalse(Mana.spend(p, 101), "spent more than there is");
        near(t, Mana.amount(p), 100, "after spending too much");

        learn(p, key("engineering", "arcana_reserve"), 5);
        learn(p, key("engineering", "steady_current"), 5);
        near(t, Mana.max(p), 250, "maximum with Arcana Reserve");
        near(t, ManaUtil.getManaRegen(p), 10, "regeneration with Steady Current");
        Mana.set(p, 999);
        near(t, Mana.amount(p), 250, "no more than the maximum");
        PlayerSkills.get(p).reset();
        PlayerEvents.refreshAttributes(p);
        near(t, Mana.max(p), 100, "maximum after a reset");
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void blastCostsManaAndGoesOnCooldown(GameTestHelper t) {
        FakePlayer p = player(t, ItemStack.EMPTY);
        same(t, ActiveSkills.tryUse(p, 0), Result.EMPTY_SLOT, "empty slot");
        t.assertFalse(ActiveSkills.assign(p, 0, BACKBLAST), "assigned a talent that is not learned");
        learn(p, BACKBLAST, 1);
        learn(p, key("engineering", "arcana_reserve"), 1);
        t.assertFalse(ActiveSkills.assign(p, 1, key("engineering", "arcana_reserve")), "assigned a passive talent");
        t.assertTrue(ActiveSkills.assign(p, 0, BACKBLAST), "could not assign a learned talent");

        Zombie z = t.spawn(EntityType.ZOMBIE, 4, 2, 2);
        z.setNoAi(true);
        float health = z.getHealth();
        Mana.set(p, 54);
        same(t, ActiveSkills.tryUse(p, 0), Result.NOT_ENOUGH_MANA, "54 mana");
        near(t, z.getHealth(), health, "zombie untouched when there is too little mana");
        Mana.set(p, 100);
        same(t, ActiveSkills.tryUse(p, 0), Result.OK, "100 mana");
        near(t, Mana.amount(p), 45, "mana after using it");
        t.assertTrue(z.getHealth() < health, "the blast did not hurt the zombie");
        t.assertTrue(z.getDeltaMovement().x > 0, "the blast did not throw the zombie away");
        same(t, ActiveSkills.tryUse(p, 0), Result.COOLDOWN, "right after");
        near(t, Mana.amount(p), 45, "mana after a refused use");
        z.discard();
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void fabricatorFillsTheGunOnlyWhenItCan(GameTestHelper t) {
        FakePlayer p = player(t, ItemStack.EMPTY);
        learn(p, FABRICATOR, 1);
        Mana.set(p, 100);
        ActiveSkills.assign(p, 3, FABRICATOR);
        same(t, ActiveSkills.tryUse(p, 3), Result.NO_EFFECT, "without a gun");
        ItemStack gun = pistol(0);
        int capacity = GunModifierHelper.getModifiedAmmoCapacity(gun, ((GunItem) gun.getItem()).getModifiedGun(gun));
        p.setItemInHand(InteractionHand.MAIN_HAND, pistol(capacity));
        same(t, ActiveSkills.tryUse(p, 3), Result.NO_EFFECT, "with a full gun");
        near(t, Mana.amount(p), 100, "nothing was spent");
        p.setItemInHand(InteractionHand.MAIN_HAND, gun);
        same(t, ActiveSkills.tryUse(p, 3), Result.OK, "with an empty gun");
        same(t, Gun.getAmmoCount(p.getMainHandItem()), capacity, "rounds");
        near(t, Mana.amount(p), 30, "mana after using it");
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void timedSkillsGiveTheirStatus(GameTestHelper t) {
        FakePlayer p = player(t, pistol(6));
        for (String key : List.of(key("precision", "ace_in_the_hole"), key("assault", "overdrive"))) {
            learn(p, key, 1);
            ActiveSkills.assign(p, 0, key);
            Mana.set(p, 100);
            same(t, ActiveSkills.tryUse(p, 0), Result.OK, key);
            String status = key.substring(key.indexOf('#') + 1);
            t.assertTrue(Keywords.forHeld(p, p.getMainHandItem(),
                    PlayerSkills.get(p).activeEffects(SkillTrees.SERVER)).contains(status), "no status " + status);
        }
        t.succeed();
    }

    /** Learns a talent and uses it from the first slot, with 100 mana. */
    private static void use(GameTestHelper t, FakePlayer p, String key) {
        learn(p, key, 1);
        Mana.set(p, 100);
        t.assertTrue(ActiveSkills.assign(p, 0, key), "could not assign " + key);
        same(t, ActiveSkills.tryUse(p, 0), Result.OK, key);
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void blazeLoadBurnsUntilTheNextReload(GameTestHelper t) {
        open(t);
        FakePlayer p = player(t, pistol(6));
        use(t, p, key("demolition", "blaze_load"));
        List<PlayerSkills.ActiveEffect> effects = PlayerSkills.get(p).activeEffects(SkillTrees.SERVER);
        t.assertTrue(Keywords.forHeld(p, p.getMainHandItem(), effects).contains("fire"), "shots do not count as fire");
        Zombie z = t.spawn(EntityType.HUSK, 4, 2, 2);
        z.setNoAi(true);
        z.hurt(new DamageSource(t.getLevel().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(ScorchedGunsCompat.BULLET), p), 1);
        t.assertTrue(z.isOnFire(), "the target does not burn");
        Triggers.reloadFinished(p);
        t.assertFalse(Keywords.forHeld(p, p.getMainHandItem(), effects).contains("fire"), "still fire after a reload");
        z.discard();
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void platingGivesEightHearts(GameTestHelper t) {
        FakePlayer p = player(t, ItemStack.EMPTY);
        use(t, p, key("demolition", "reactive_plating"));
        near(t, p.getAbsorptionAmount(), 16, "absorption");
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void killsExtendSecondWindUpToItsFullTime(GameTestHelper t) {
        FakePlayer p = player(t, pistol(6));
        use(t, p, key("assault", "second_wind"));
        same(t, p.getEffect(MobEffects.REGENERATION).getDuration(), 100, "ticks of healing");
        same(t, Statuses.extend(p, "second_wind", 20), 0, "ticks gained right away");
        t.runAfterDelay(30, () -> {
            same(t, Statuses.extend(p, "second_wind", 20), 20, "ticks gained after 30");
            same(t, Statuses.extend(p, "second_wind", 20), 10, "ticks gained from the next kill");
            same(t, Statuses.extend(p, "ace_in_the_hole", 20), 0, "a status the player does not have");
            t.succeed();
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void wantedPosterMarksWhatYouLookAt(GameTestHelper t) {
        open(t);
        FakePlayer p = player(t, ItemStack.EMPTY);
        String key = key("precision", "wanted_poster");
        learn(p, key, 1);
        ActiveSkills.assign(p, 0, key);
        Mana.set(p, 100);
        Zombie z = t.spawn(EntityType.HUSK, 5, 2, 2);
        z.setNoAi(true);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, z.position().add(-10, 1, 0));
        same(t, ActiveSkills.tryUse(p, 0), Result.NO_EFFECT, "looking away");
        p.lookAt(EntityAnchorArgument.Anchor.EYES, z.position().add(0, 1, 0));
        same(t, ActiveSkills.tryUse(p, 0), Result.OK, "looking at a zombie");
        t.assertTrue(z.hasEffect(MobEffects.GLOWING), "it does not glow");
        float before = z.getHealth();
        z.hurt(t.getLevel().damageSources().magic(), 5);
        near(t, before - z.getHealth(), 6, "damage from any source");
        Mana.set(p, 10);
        z.kill();
        near(t, Mana.amount(p), 50, "mana after its death");
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void rocketJumpLandsSafelyOnce(GameTestHelper t) {
        FakePlayer p = player(t, ItemStack.EMPTY);
        use(t, p, key("precision", "rocket_jump"));
        near(t, p.getDeltaMovement().y, 1.1, "upward speed");
        near(t, p.getDeltaMovement().horizontalDistance(), 0.9, "forward speed");
        t.assertTrue(NeoForge.EVENT_BUS.post(new LivingFallEvent(p, 9, 1)).isCanceled(), "the landing hurts");
        t.assertFalse(NeoForge.EVENT_BUS.post(new LivingFallEvent(p, 9, 1)).isCanceled(), "a later fall is safe too");
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void sandBlindsThoseLeftBehind(GameTestHelper t) {
        open(t);
        FakePlayer p = player(t, ItemStack.EMPTY);
        Zombie z = t.spawn(EntityType.HUSK, 3, 2, 2);
        z.setNoAi(true);
        use(t, p, key("precision", "sand_in_the_eyes"));
        t.assertTrue(z.hasEffect(MobEffects.BLINDNESS) && z.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "the zombie sees and walks as before");
        // Standing still, so the roll goes backwards.
        t.assertTrue(p.getDeltaMovement().dot(p.getLookAngle()) < -0.5, "rolled toward " + p.getDeltaMovement());
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void gateCrasherHitsEachEnemyOnce(GameTestHelper t) {
        open(t);
        FakePlayer p = player(t, ItemStack.EMPTY);
        Zombie z = t.spawn(EntityType.HUSK, 3, 2, 2);
        z.setNoAi(true);
        float before = z.getHealth();
        use(t, p, key("assault", "gate_crasher"));
        for (int i = 0; i < 7; i++) {
            p.setDeltaMovement(Vec3.ZERO);
            Movement.tick(p);
            near(t, p.getDeltaMovement().horizontalDistance(), 1, "speed in tick " + i);
        }
        p.setDeltaMovement(Vec3.ZERO);
        Movement.tick(p);
        near(t, p.getDeltaMovement().horizontalDistance(), 0, "speed after the charge");
        float lost = before - z.getHealth();
        t.assertTrue(lost > 6 && lost <= 8, "a zombie, with its 2 armor, lost " + lost);
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void blinkStopsAtWalls(GameTestHelper t) {
        open(t);
        FakePlayer p = player(t, ItemStack.EMPTY);
        Vec3 from = t.absoluteVec(new Vec3(1.5, 2, 2.5));
        p.setPos(from);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, p.getEyePosition().add(1, 0, 0));
        Vec3 ground = t.absoluteVec(new Vec3(5, 2, 2.5));
        p.lookAt(EntityAnchorArgument.Anchor.EYES, ground);
        Vec3 landed = Movement.blinkSpot(p, 10);
        t.assertTrue(landed != null && landed.distanceTo(ground) < 0.1, "looked at the ground at " + ground + ", went to " + landed);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, p.getEyePosition().add(1, 0, 0));
        for (int y = 2; y <= 4; y++) for (int z = 1; z <= 3; z++) t.setBlock(6, y, z, Blocks.STONE);
        Vec3 to = Movement.blinkSpot(p, 10);
        t.assertTrue(to != null, "nowhere to go");
        double far = to.distanceTo(from);
        t.assertTrue(far > 3.5 && far < 4.25, "went " + far + " blocks toward a wall 4.5 blocks away");
        for (int y = 2; y <= 4; y++) for (int z = 1; z <= 3; z++) t.setBlock(2, y, z, Blocks.STONE);
        t.assertTrue(Movement.blinkSpot(p, 10) == null, "went through a wall right ahead");
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void arcanaShieldPaysForDamage(GameTestHelper t) {
        FakePlayer p = player(t, ItemStack.EMPTY);
        use(t, p, key("engineering", "arcana_shield"));
        Mana.set(p, 15);
        // Fake players can't be hurt, so this goes straight to the event.
        DamageContainer hit = new DamageContainer(p.damageSources().generic(), 3);
        LivingDamageEvent.Pre event = NeoForge.EVENT_BUS.post(new LivingDamageEvent.Pre(p, hit));
        near(t, event.getNewDamage(), 0, "damage with enough mana");
        near(t, Mana.amount(p), 6, "mana left");
        event = NeoForge.EVENT_BUS.post(new LivingDamageEvent.Pre(p, new DamageContainer(p.damageSources().generic(), 3)));
        near(t, event.getNewDamage(), 1, "damage with mana for 2 points");
        near(t, Mana.amount(p), 0, "mana left after both");
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void leadRainShotsAreFree(GameTestHelper t) {
        FakePlayer p = player(t, pistol(6));
        ScorchedGunsCompat.shoot(p, 0, 0);
        same(t, ScorchedGunsCompat.loadedAmmo(p.getMainHandItem()), 5, "rounds after a normal shot");
        use(t, p, key("assault", "lead_rain"));
        t.assertTrue(FreeRounds.covers(p, p.getMainHandItem()), "a pistol pays for its rounds");
        t.assertFalse(FreeRounds.covers(p, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("scguns:rocket_rifle")))), "rockets are free");
        t.runAfterDelay(30, () -> {
            ScorchedGunsCompat.shoot(p, 0, 0);
            same(t, ScorchedGunsCompat.loadedAmmo(p.getMainHandItem()), 5, "rounds after a free shot");
            t.succeed();
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void fanTheHammerEmptiesTheGun(GameTestHelper t) {
        open(t);
        FakePlayer p = player(t, pistol(6));
        // Bullets start halfway from where the shooter was a tick ago.
        p.setOldPosAndRot();
        String key = key("precision", "fan_the_hammer");
        learn(p, key, 1);
        ActiveSkills.assign(p, 0, key);
        Mana.set(p, 100);
        same(t, ActiveSkills.tryUse(p, 0), Result.NO_EFFECT, "with nobody in view");
        Zombie z = t.spawn(EntityType.HUSK, 5, 2, 2);
        z.setNoAi(true);
        z.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
        z.setHealth(500);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, z.position().add(0, 1, 0));
        float yaw = p.getYRot();
        same(t, ActiveSkills.tryUse(p, 0), Result.OK, "with a zombie in view");
        HammerFan.tick(p);
        t.assertTrue(ScorchedGunsCompat.loadedAmmo(p.getMainHandItem()) >= 5, "all rounds went at once");
        for (int i = 0; i < 25; i++) HammerFan.tick(p);
        same(t, ScorchedGunsCompat.loadedAmmo(p.getMainHandItem()), 0, "rounds left");
        near(t, p.getYRot(), yaw, "the player's view");
        t.runAfterDelay(10, () -> {
            t.assertTrue(z.getHealth() < 500, "no round hit");
            t.succeed();
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void fireMissionLandsAfterASecond(GameTestHelper t) {
        open(t);
        FakePlayer p = player(t, ItemStack.EMPTY);
        Zombie z = t.spawn(EntityType.HUSK, 5, 2, 2);
        z.setNoAi(true);
        z.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
        z.setHealth(100);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, z.position().add(0, 1, 0));
        use(t, p, key("demolition", "fire_mission"));
        t.runAfterDelay(15, () -> near(t, z.getHealth(), 100, "health before it lands"));
        t.runAfterDelay(25, () -> {
            float lost = 100 - z.getHealth();
            t.assertTrue(lost > 15 && lost <= 20, "lost " + lost);
            t.succeed();
        });
    }

    private static Zombie sturdyZombie(GameTestHelper t, int x, int z) {
        Zombie zombie = t.spawn(EntityType.HUSK, x, 2, z);
        zombie.setNoAi(true);
        zombie.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
        zombie.setHealth(100);
        return zombie;
    }

    private static <T extends Entity> T only(GameTestHelper t, Class<T> type, FakePlayer near) {
        List<T> found = t.getLevel().getEntitiesOfClass(type, near.getBoundingBox().inflate(8));
        same(t, found.size(), 1, type.getSimpleName() + "s near the player");
        return found.get(0);
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void sentryShootsWhatItSees(GameTestHelper t) {
        open(t);
        FakePlayer p = player(t, ItemStack.EMPTY);
        Zombie seen = sturdyZombie(t, 5, 2), hidden = sturdyZombie(t, 2, 6);
        for (int x = 0; x <= 5; x++) for (int y = 2; y <= 4; y++) t.setBlock(x, y, 5, Blocks.STONE);
        use(t, p, key("engineering", "clockwork_sentry"));
        only(t, ClockworkSentry.class, p);
        t.runAfterDelay(25, () -> {
            t.assertTrue(seen.getHealth() < 100, "it did not shoot the zombie in front of it");
            near(t, hidden.getHealth(), 100, "health of the zombie behind a wall");
            t.succeed();
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void boilerPlateStopsShotsOneWay(GameTestHelper t) {
        open(t);
        FakePlayer p = player(t, ItemStack.EMPTY);
        Zombie z = sturdyZombie(t, 6, 2);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, z.position().add(0, 1, 0));
        use(t, p, key("assault", "boiler_plate"));
        BoilerPlate plate = only(t, BoilerPlate.class, p);
        t.assertTrue(plate.getBoundingBox().getZsize() > 2.9 && plate.getBoundingBox().getXsize() < 0.3, "it stands the wrong way: " + plate.getBoundingBox());
        var types = t.getLevel().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE);
        // Armor would take some off, and other mods change how much.
        z.getAttribute(Attributes.ARMOR).setBaseValue(0);
        z.hurt(new DamageSource(types.getHolderOrThrow(ScorchedGunsCompat.BULLET), p), 10);
        float mine = 100 - z.getHealth();
        near(t, mine, 11.5, "damage of the owner's shot");
        Zombie behind = sturdyZombie(t, 2, 2);
        behind.hurt(new DamageSource(types.getHolderOrThrow(ScorchedGunsCompat.BULLET), z), 10);
        near(t, behind.getHealth(), 100, "health after a monster's shot through the wall");
        behind.hurt(t.getLevel().damageSources().mobAttack(z), 10);
        t.assertTrue(behind.getHealth() < 100, "it stopped a blow too");
        Arrow arrow = new Arrow(t.getLevel(), z, new ItemStack(Items.ARROW), null);
        arrow.setPos(t.absoluteVec(new Vec3(5.5, 3, 2)));
        arrow.shoot(-1, 0, 0, 1, 0);
        t.getLevel().addFreshEntity(arrow);
        t.runAfterDelay(10, () -> {
            t.assertTrue(arrow.isRemoved(), "a monster's arrow got through");
            t.succeed();
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void satchelWaitsForTheSecondPress(GameTestHelper t) {
        open(t);
        FakePlayer p = player(t, ItemStack.EMPTY);
        Zombie z = sturdyZombie(t, 5, 4);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, t.absoluteVec(new Vec3(5, 2, 3)));
        use(t, p, key("demolition", "satchel_charge"));
        SatchelCharge charge = only(t, SatchelCharge.class, p);
        t.runAfterDelay(10, () -> {
            near(t, z.getHealth(), 100, "health before the second press");
            Mana.set(p, 0);
            same(t, ActiveSkills.tryUse(p, 0), Result.OK, "the second press, on cooldown and without mana");
            t.assertTrue(charge.isRemoved() && z.getHealth() < 85, "health after the second press: " + z.getHealth());
            same(t, ActiveSkills.tryUse(p, 0), Result.COOLDOWN, "the third press");
            t.succeed();
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void microjetsFindTheirTarget(GameTestHelper t) {
        open(t);
        FakePlayer p = player(t, ItemStack.EMPTY);
        Zombie z = sturdyZombie(t, 5, 5);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, z.position().add(0, 1, 0));
        use(t, p, key("demolition", "microjet_salvo"));
        t.runAfterDelay(60, () -> {
            float lost = 100 - z.getHealth();
            // 6 x 7 on 2 armor
            t.assertTrue(lost > 30 && lost <= 42, "lost " + lost);
            t.succeed();
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void soulTetherPullsTogether(GameTestHelper t) {
        open(t);
        FakePlayer p = player(t, ItemStack.EMPTY);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, t.absoluteVec(new Vec3(4, 2, 4)));
        Zombie a = sturdyZombie(t, 5, 1), b = sturdyZombie(t, 1, 6);
        double before = a.distanceTo(b);
        // Creatures without a mind do not move at all, and need a moment to stand on the ground.
        a.setNoAi(false);
        b.setNoAi(false);
        t.runAfterDelay(5, () -> {
            use(t, p, key("engineering", "soul_tether"));
            t.assertTrue(a.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && b.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "they are not slowed");
            t.runAfterDelay(12, () -> {
                t.assertTrue(a.distanceTo(b) < before - 2, "apart by " + before + " before and " + a.distanceTo(b) + " after");
                t.succeed();
            });
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 220)
    public static void tinDoubleDrawsMonstersAndExplodes(GameTestHelper t) {
        open(t);
        FakePlayer p = player(t, ItemStack.EMPTY);
        Zombie z = sturdyZombie(t, 5, 5);
        z.setNoAi(false);
        z.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        use(t, p, key("engineering", "tin_double"));
        TinDouble copy = only(t, TinDouble.class, p);
        t.runAfterDelay(20, () -> t.assertTrue(z.getTarget() == copy, "the zombie goes for " + z.getTarget()));
        t.runAfterDelay(150, () -> {
            t.assertTrue(!copy.isRemoved(), "it did not last");
            near(t, z.getHealth(), 100, "health before it explodes");
        });
        t.runAfterDelay(170, () -> {
            t.assertTrue(copy.isRemoved() && z.getHealth() < 95, "health after it explodes: " + z.getHealth());
            t.succeed();
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void slotsHoldEachTalentOnceAndSurviveSaving(GameTestHelper t) {
        FakePlayer p = player(t, ItemStack.EMPTY);
        learn(p, BACKBLAST, 1);
        learn(p, FABRICATOR, 1);
        SkillSlots slots = SkillSlots.get(p);
        slots.fillSlot(BACKBLAST);
        slots.fillSlot(FABRICATOR);
        slots.fillSlot(BACKBLAST);
        same(t, slots.slots(), List.of(BACKBLAST, FABRICATOR, "", ""), "filled slots");
        ActiveSkills.assign(p, 2, BACKBLAST);
        same(t, slots.slots(), List.of("", FABRICATOR, BACKBLAST, ""), "moved to another slot");
        ActiveSkills.assign(p, 9, BACKBLAST);
        same(t, ActiveSkills.tryUse(p, -1), Result.EMPTY_SLOT, "slot -1");
        slots.startCooldown(BACKBLAST, 1000, 400);

        var saved = SkillSlots.CODEC.encodeStart(NbtOps.INSTANCE, slots).getOrThrow();
        SkillSlots loaded = SkillSlots.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow();
        same(t, loaded.slots(), slots.slots(), "saved slots");
        t.assertTrue(loaded.onCooldown(BACKBLAST, 1399) && !loaded.onCooldown(BACKBLAST, 1400), "saved cooldown");
        // Saves from before the mod used Ars Nouveau's mana also hold an amount.
        CompoundTag old = (CompoundTag) saved.copy();
        old.putFloat("amount", 33);
        same(t, SkillSlots.CODEC.parse(NbtOps.INSTANCE, old).getOrThrow().slots(), slots.slots(), "slots of an old save");
        same(t, SkillSlots.CODEC.parse(NbtOps.INSTANCE, new CompoundTag()).getOrThrow().slots(), List.of("", "", "", ""), "empty save");

        PlayerSkills.get(p).reset();
        ActiveSkills.dropLostSkills(p);
        same(t, slots.slots(), List.of("", "", "", ""), "slots after a reset");
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void gemRestoresManaUnlessFull(GameTestHelper t) {
        FakePlayer p = player(t, new ItemStack(ModItems.ARCANA_GEM.get(), 2));
        ItemStack gems = p.getMainHandItem();
        Mana.set(p, 100);
        gems.use(t.getLevel(), p, InteractionHand.MAIN_HAND);
        same(t, gems.getCount(), 2, "gems when full");
        Mana.set(p, 10);
        gems.use(t.getLevel(), p, InteractionHand.MAIN_HAND);
        same(t, gems.getCount(), 1, "gems after using one");
        near(t, Mana.amount(p), Math.min(100, 10 + SkillsConfig.MANA_PER_GEM.get()), "mana after a gem");
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void siphonDrainsNearbyDeaths(GameTestHelper t) {
        FakePlayer p = player(t, ItemStack.EMPTY);
        Mana.set(p, 0);
        Zombie z = t.spawn(EntityType.ZOMBIE, 4, 2, 2);
        near(t, ArcanaEvents.drain(p, z), 0, "without the talent");
        learn(p, key("engineering", "soul_siphon"), 2);
        near(t, ArcanaEvents.drain(p, z), 10, "a 20 health zombie at rank 2");

        Zombie caged = t.spawn(EntityType.ZOMBIE, 4, 2, 3);
        EventHooks.finalizeMobSpawn(caged, t.getLevel(), t.getLevel().getCurrentDifficultyAt(caged.blockPosition()), MobSpawnType.SPAWNER, null);
        near(t, ArcanaEvents.drain(p, caged), caged.getMaxHealth() * 0.5 * SkillsConfig.MANA_DRAIN_SPAWNER.get(), "a spawner zombie");

        z.setPos(z.position().add(40, 0, 0));
        near(t, ArcanaEvents.drain(p, z), 0, "a zombie out of range");
        z.discard();
        caged.discard();
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void newEffectsParseWithTheRightDefaults(GameTestHelper t) {
        SkillEffect blast = SkillEffect.parse(JsonParser.parseString("{\"type\": \"blast\", \"value\": 5}").getAsJsonObject());
        same(t, blast.trigger(), Trigger.ON_USE, "blast trigger");
        near(t, blast.radius(), 6, "blast radius");
        SkillEffect drain = SkillEffect.parse(JsonParser.parseString("{\"type\": \"arcana_drain\", \"value\": 0.1}").getAsJsonObject());
        t.assertTrue(drain.trigger() == null, "arcana_drain is passive");
        near(t, drain.radius(), 12, "drain radius");
        t.succeed();
    }
}
