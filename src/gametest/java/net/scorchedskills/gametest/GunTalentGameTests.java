package net.scorchedskills.gametest;

import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.event.PlayerEvents;
import net.scorchedskills.event.Triggers;
import net.scorchedskills.compat.Headshots;
import net.scorchedskills.enchant.EnchantBonuses;
import net.scorchedskills.keyword.Keywords;
import net.scorchedskills.skill.SkillTrees;
import net.scorchedskills.status.Statuses;
import net.minecraft.world.effect.MobEffectInstance;
import top.ribs.scguns.cache.HotBarrelCache;
import net.scorchedskills.arcana.PlayerArcana;
import net.scorchedskills.dualwield.OffHandReload;
import net.scorchedskills.gun.ArcanaRounds;
import net.scorchedskills.gun.FireModes;
import net.scorchedskills.gun.FireRates;
import net.scorchedskills.gun.GunAttributes;
import net.scorchedskills.player.PlayerSkills;
import net.scorchedskills.skill.SkillEffect;
import net.scorchedskills.skill.Trigger;
import top.ribs.scguns.common.FireMode;
import top.ribs.scguns.common.Gun;
import top.ribs.scguns.common.ReloadTracker;
import top.ribs.scguns.common.network.ServerPlayHandler;
import top.ribs.scguns.init.ModSyncedDataKeys;
import top.ribs.scguns.item.GunItem;
import top.ribs.scguns.network.message.C2SMessageShoot;
import top.ribs.scguns.util.GunModifierHelper;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Triggers, ammo on kill, fire rate and full auto. Run with: gradlew runGameTestServer */
@GameTestHolder(ScorchedSkills.MODID)
@PrefixGameTestTemplate(false)
public final class GunTalentGameTests {
    private static final String TEMPLATE = "igloo/top";
    private static final String NS = "minecraft";

    private static ItemStack gun(String id) {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("scguns", id)));
        if (!(stack.getItem() instanceof GunItem)) throw new IllegalStateException("no such gun: " + id);
        return stack;
    }

    private static FakePlayer player(GameTestHelper t, ItemStack held) {
        FakePlayer p = new FakePlayer(t.getLevel(), new GameProfile(UUID.randomUUID(), "tester"));
        p.setPos(t.absoluteVec(new Vec3(2, 2, 2)));
        p.setItemInHand(InteractionHand.MAIN_HAND, held);
        return p;
    }

    private static void learn(FakePlayer p, String tree, String node, int rank) {
        PlayerSkills.get(p).ranks().put(PlayerSkills.key(ScorchedSkills.id(tree), node), rank);
        PlayerEvents.refreshAttributes(p);
    }

    private static SkillEffect effect(String json) {
        return SkillEffect.parse(JsonParser.parseString(json).getAsJsonObject());
    }

    private static void setAmmo(ItemStack stack, int ammo) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        tag.putInt(ScorchedGunsCompat.AMMO_TAG, ammo);
        CustomData.set(DataComponents.CUSTOM_DATA, stack, tag);
    }

    private static FireMode mode(ItemStack stack) {
        return ((GunItem) stack.getItem()).getModifiedGun(stack).getGeneral().getFireMode();
    }

    private static void same(GameTestHelper t, Object actual, Object expected, String what) {
        t.assertTrue(actual.equals(expected), what + ": expected " + expected + ", got " + actual);
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void effectsParseWithTheRightDefaults(GameTestHelper t) {
        SkillEffect ammo = effect("{\"type\": \"load_ammo\"}");
        same(t, ammo.trigger(), Trigger.ON_KILL, "load_ammo trigger");
        same(t, (int) ammo.value(), 1, "load_ammo rounds");
        SkillEffect hit = effect("{\"type\": \"apply_effect\", \"effect\": \"minecraft:slowness\"}");
        same(t, hit.trigger(), Trigger.ON_HIT, "apply_effect trigger");
        t.assertFalse(hit.self(), "apply_effect on hit should hit the target");
        t.assertTrue(effect("{\"type\": \"apply_effect\", \"effect\": \"minecraft:speed\", \"trigger\": \"on_kill\"}").self(),
                "apply_effect on kill should default to the player");
        t.assertTrue(effect("{\"type\": \"damage_percent\", \"value\": 0.1}").trigger() == null, "passive effects have no trigger");
        for (String bad : List.of(
                "{\"type\": \"damage_percent\", \"value\": 0.1, \"trigger\": \"on_kill\"}",
                "{\"type\": \"apply_effect\", \"effect\": \"minecraft:speed\", \"trigger\": \"on_reload\", \"target\": \"target\"}",
                "{\"type\": \"fire_mode\", \"mode\": \"burst\"}",
                "{\"type\": \"load_ammo\", \"value\": 0}")) {
            boolean refused = false;
            try {
                effect(bad);
            } catch (IllegalArgumentException e) {
                refused = true;
            }
            t.assertTrue(refused, "should be refused: " + bad);
        }
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void loadAmmoStopsAtMagazineSize(GameTestHelper t) {
        ItemStack pistol = gun("defender_pistol");
        FakePlayer p = player(t, pistol);
        Gun stats = ((GunItem) pistol.getItem()).getModifiedGun(pistol);
        int capacity = GunModifierHelper.getModifiedAmmoCapacity(pistol, stats);
        t.assertTrue(capacity > 3, "pistol capacity " + capacity);
        setAmmo(pistol, capacity - 3);
        List<PlayerSkills.ActiveEffect> effects = List.of(new PlayerSkills.ActiveEffect(
                effect("{\"type\": \"load_ammo\", \"value\": 2, \"when\": [\"pistol\"]}"), 1));
        Zombie z = t.spawn(EntityType.ZOMBIE, 3, 2, 3);

        Triggers.fire(Trigger.ON_KILL, p, Set.of("gun", "pistol"), z, pistol, effects, p.getRandom());
        same(t, ScorchedGunsCompat.loadedAmmo(pistol), capacity - 1, "after one kill");
        Triggers.fire(Trigger.ON_KILL, p, Set.of("gun", "pistol"), z, pistol, effects, p.getRandom());
        same(t, ScorchedGunsCompat.loadedAmmo(pistol), capacity, "after two kills");
        Triggers.fire(Trigger.ON_KILL, p, Set.of("gun", "rifle"), z, pistol, effects, p.getRandom());
        Triggers.fire(Trigger.ON_HIT, p, Set.of("gun", "pistol"), z, pistol, effects, p.getRandom());
        same(t, ScorchedGunsCompat.loadedAmmo(pistol), capacity, "at capacity, wrong keywords or wrong trigger");

        // A kill made with a gun the player has since put away loads nothing.
        setAmmo(pistol, 0);
        Triggers.fire(Trigger.ON_KILL, p, Set.of("gun", "pistol"), z, gun("krauser"), effects, p.getRandom());
        same(t, ScorchedGunsCompat.loadedAmmo(pistol), 0, "kill with another gun");
        t.succeed();
    }

    /** Gives the player effects that no talent in the trees has (yet), for the fire rate and fire mode mechanics. */
    private static void grantHeld(FakePlayer p, List<PlayerSkills.ActiveEffect> effects) {
        EnchantBonuses.refresh(p, effects, Keywords.forHeld(p, p.getMainHandItem(), effects));
    }

    private static Zombie zombie(GameTestHelper t, int x, int z) {
        Zombie zombie = t.spawn(EntityType.ZOMBIE, x, 2, z);
        zombie.setNoAi(true);
        return zombie;
    }

    /** A skeleton has no armor, so the damage it takes is exact. */
    private static Skeleton skeleton(GameTestHelper t, int x, int z) {
        Skeleton s = t.spawn(EntityType.SKELETON, x, 2, z);
        s.setNoAi(true);
        return s;
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void onHitCanTargetThePlayer(GameTestHelper t) {
        ItemStack pistol = gun("defender_pistol");
        FakePlayer p = player(t, pistol);
        Zombie z = zombie(t, 3, 3);
        List<PlayerSkills.ActiveEffect> effects = List.of(
                new PlayerSkills.ActiveEffect(effect("{\"type\": \"apply_effect\", \"target\": \"self\", \"effect\": \"minecraft:regeneration\", \"when\": [\"gun\"]}"), 1),
                new PlayerSkills.ActiveEffect(effect("{\"type\": \"apply_effect\", \"effect\": \"minecraft:slowness\", \"when\": [\"gun\"]}"), 1));
        Triggers.fire(Trigger.ON_HIT, p, Set.of("gun"), z, pistol, effects, p.getRandom());
        t.assertTrue(p.hasEffect(MobEffects.REGENERATION), "player should regenerate");
        t.assertFalse(z.hasEffect(MobEffects.REGENERATION), "target should not regenerate");
        t.assertTrue(z.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "target should be slowed");
        t.succeed();
    }

    /** Ready to Draw: a reload can load a round into another pistol in the hotbar. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void readyToDrawLoadsAnotherHotbarPistol(GameTestHelper t) {
        ItemStack pistol = gun("defender_pistol"), spare = gun("defender_pistol"), rifle = gun("marlin");
        FakePlayer p = player(t, pistol);
        p.getInventory().setItem(1, rifle);
        p.getInventory().setItem(2, spare);
        learn(p, "precision", "ready_to_draw", 1);
        int loads = 0;
        for (int i = 0; i < 60; i++) {
            setAmmo(spare, 0);
            setAmmo(pistol, 0);
            ModSyncedDataKeys.RELOADING.setValue(p, true);
            Triggers.watchReload(p);
            setAmmo(pistol, 5);
            ModSyncedDataKeys.RELOADING.setValue(p, false);
            Triggers.watchReload(p);
            loads += ScorchedGunsCompat.loadedAmmo(spare);
        }
        // 25% a reload: none in 60 would happen about once in 30 million runs.
        t.assertTrue(loads > 0 && loads < 60, "rounds loaded into the spare pistol: " + loads + " in 60 reloads");
        same(t, ScorchedGunsCompat.loadedAmmo(rifle), 0, "the rifle");
        same(t, ScorchedGunsCompat.loadedAmmo(pistol), 5, "the pistol that reloaded");
        t.succeed();
    }

    /** Rattlesnake: reloading slows enemies within 8 blocks, and only enemies. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void counterMeasureSlowsNearbyEnemiesOnReload(GameTestHelper t) {
        ItemStack smg = gun("greaser_smg");
        FakePlayer p = player(t, smg);
        learn(p, "precision", "counter_measure", 1);
        Zombie near = zombie(t, 4, 4), far = zombie(t, 14, 14);
        var cow = t.spawn(EntityType.COW, 2, 2, 4);
        setAmmo(smg, 0);
        ModSyncedDataKeys.RELOADING.setValue(p, true);
        Triggers.watchReload(p);
        t.assertFalse(near.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "slowed before the reload finished");
        setAmmo(smg, 10);
        ModSyncedDataKeys.RELOADING.setValue(p, false);
        Triggers.watchReload(p);
        t.assertTrue(near.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "the near zombie should be slowed");
        t.assertFalse(far.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "the far zombie should not be slowed");
        t.assertFalse(cow.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "the cow is no enemy");
        t.succeed();
    }

    /** Side Arm: switching from a rifle to a pistol gives the status for 10 seconds; other swaps do not. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void sideArmNeedsARifleToPistolSwap(GameTestHelper t) {
        FakePlayer p = player(t, gun("marlin"));
        learn(p, "precision", "side_arm", 3);
        Triggers.watchSwap(p);
        p.setItemInHand(InteractionHand.MAIN_HAND, gun("greaser_smg"));
        Triggers.watchSwap(p);
        t.assertFalse(Statuses.of(p).containsKey("side_arm"), "rifle to SMG");
        p.setItemInHand(InteractionHand.MAIN_HAND, gun("defender_pistol"));
        Triggers.watchSwap(p);
        t.assertFalse(Statuses.of(p).containsKey("side_arm"), "SMG to pistol");
        p.setItemInHand(InteractionHand.MAIN_HAND, gun("marlin"));
        Triggers.watchSwap(p);
        p.setItemInHand(InteractionHand.MAIN_HAND, gun("defender_pistol"));
        Triggers.watchSwap(p);
        t.assertTrue(Statuses.of(p).containsKey("side_arm"), "rifle to pistol");
        t.assertTrue(Keywords.forHeld(p, p.getMainHandItem(), PlayerSkills.get(p).activeEffects(SkillTrees.SERVER)).contains("side_arm"),
                "the status is a keyword");
        Statuses.forget(p);
        t.succeed();
    }

    /** Stand Your Ground: one stack per enemy hit, carried by the next shot's bullets, then spent. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void standYourGroundStacksPerEnemyAndEndsOnTheNextShot(GameTestHelper t) {
        FakePlayer p = player(t, gun("combat_shotgun"));
        learn(p, "assault", "stand_your_ground", 1);
        List<PlayerSkills.ActiveEffect> effects = PlayerSkills.get(p).activeEffects(SkillTrees.SERVER);
        Zombie a = zombie(t, 3, 3), b = zombie(t, 4, 3);
        Set<String> hit = Set.of("gun", "shotgun", "bullet");
        Triggers.fire(Trigger.ON_HIT, p, hit, a, p.getMainHandItem(), effects, p.getRandom());
        Triggers.fire(Trigger.ON_HIT, p, hit, a, p.getMainHandItem(), effects, p.getRandom());
        Triggers.fire(Trigger.ON_HIT, p, hit, b, p.getMainHandItem(), effects, p.getRandom());
        same(t, Statuses.of(p).get("stand_your_ground"), 2, "stacks after hitting 2 enemies with 3 pellets");
        Zombie bullet = zombie(t, 1, 1); // stands in for the next shot's bullet
        Statuses.stamp(p, bullet);
        Statuses.consume(p, "shot");
        t.assertFalse(Statuses.of(p).containsKey("stand_your_ground"), "spent by the shot");
        same(t, Statuses.forHit(p, bullet).get("stand_your_ground"), 2, "the bullet still carries the stacks");
        Statuses.forget(p);
        t.succeed();
    }

    /** Explode, ricochet and fragment hit other enemies, and their damage sets off no more talents. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void explosionsRicochetsAndFragmentsHitOtherEnemies(GameTestHelper t) {
        ItemStack pistol = gun("defender_pistol");
        FakePlayer p = player(t, pistol);
        p.setPos(t.absoluteVec(new Vec3(1.5, 2, 3.5)));
        Skeleton target = skeleton(t, 4, 3), beside = skeleton(t, 5, 3), behind = skeleton(t, 7, 3), away = skeleton(t, 4, 12);
        float full = beside.getHealth();

        Triggers.fire(Trigger.ON_HIT, p, Set.of("gun"), target, pistol, List.of(new PlayerSkills.ActiveEffect(
                effect("{\"type\": \"explode\", \"value\": 0.5, \"radius\": 2.5}"), 1)), p.getRandom(), 8f);
        same(t, beside.getHealth(), full - 4f, "the explosion next to the target");
        same(t, away.getHealth(), full, "far from the explosion");

        float behindBefore = behind.getHealth();
        Triggers.fire(Trigger.ON_HIT, p, Set.of("gun"), target, pistol, List.of(new PlayerSkills.ActiveEffect(
                effect("{\"type\": \"fragment\", \"radius\": 6}"), 1)), p.getRandom(), 8f);
        same(t, behind.getHealth(), behindBefore - 2f, "a fragment flying on behind the target");

        float awayBefore = away.getHealth(), besideBefore = beside.getHealth();
        Triggers.fire(Trigger.ON_HIT, p, Set.of("gun"), target, pistol, List.of(new PlayerSkills.ActiveEffect(
                effect("{\"type\": \"ricochet\", \"value\": 1.0}"), 1)), p.getRandom(), 3f);
        same(t, beside.getHealth(), besideBefore - 3f, "the ricochet hits the nearest other enemy");
        same(t, away.getHealth(), awayBefore, "and only that one");
        t.assertFalse(Triggers.isSecondary(), "talent damage finished");
        t.succeed();
    }

    /** Targeted Harassment: more damage from any source for each effect the player put on the enemy. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void targetedHarassmentCountsOnlyYourEffects(GameTestHelper t) {
        FakePlayer p = player(t, gun("defender_pistol"));
        learn(p, "precision", "targeted_harassment", 5);
        Zombie mine = zombie(t, 3, 3), theirs = zombie(t, 5, 5);
        List<PlayerSkills.ActiveEffect> apply = List.of(
                new PlayerSkills.ActiveEffect(effect("{\"type\": \"apply_effect\", \"effect\": \"minecraft:slowness\", \"duration\": 200}"), 1),
                new PlayerSkills.ActiveEffect(effect("{\"type\": \"apply_effect\", \"effect\": \"minecraft:glowing\", \"duration\": 200}"), 1));
        Triggers.fire(Trigger.ON_HIT, p, Set.of("gun"), mine, p.getMainHandItem(), apply, p.getRandom());
        theirs.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200));
        theirs.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200));
        float m = mine.getHealth(), o = theirs.getHealth();
        mine.hurt(t.getLevel().damageSources().magic(), 4f);
        theirs.hurt(t.getLevel().damageSources().magic(), 4f);
        // 5 ranks x 5% x 2 effects = +50%.
        same(t, m - mine.getHealth(), 6f, "damage to the enemy you slowed and lit up");
        same(t, o - theirs.getHealth(), 4f, "damage to an enemy someone else slowed");
        t.succeed();
    }

    /** Twin and Quad Loading: guns that load a round at a time take extra rounds from the inventory. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void twinAndQuadLoadingAddRoundsPerReloadStep(GameTestHelper t) {
        ItemStack shotgun = null;
        for (String id : List.of("boomstick", "mangalitsa")) {
            ItemStack s = gun(id);
            Set<String> kw = new java.util.HashSet<>();
            ScorchedGunsCompat.addWeaponKeywords(s, kw);
            if (kw.contains("shotgun") && ScorchedGunsCompat.loadsOneAtATime(s)
                    && GunModifierHelper.getModifiedAmmoCapacity(s, ((GunItem) s.getItem()).getModifiedGun(s)) >= 6) {
                shotgun = s;
                break;
            }
        }
        t.assertTrue(shotgun != null, "no shotgun that loads shells one at a time");
        FakePlayer p = player(t, shotgun);
        p.getAbilities().instabuild = true; // creative: no shells needed
        learn(p, "assault", "twin_loading", 1);
        setAmmo(shotgun, 0);
        ModSyncedDataKeys.RELOADING.setValue(p, true);
        Triggers.watchReload(p);
        setAmmo(shotgun, 1); // Scorched Guns loads one shell
        Triggers.watchReload(p);
        same(t, ScorchedGunsCompat.loadedAmmo(shotgun), 2, "one shell plus Twin Loading");
        learn(p, "assault", "quad_loading", 1);
        setAmmo(shotgun, 3);
        Triggers.watchReload(p);
        same(t, ScorchedGunsCompat.loadedAmmo(shotgun), 6, "one more shell plus Twin and Quad Loading");
        ModSyncedDataKeys.RELOADING.setValue(p, false);
        Triggers.watchReload(p);

        ItemStack smg = gun("greaser_smg");
        p.setItemInHand(InteractionHand.MAIN_HAND, smg);
        setAmmo(smg, 0);
        ModSyncedDataKeys.RELOADING.setValue(p, true);
        Triggers.watchReload(p);
        setAmmo(smg, 20);
        Triggers.watchReload(p);
        same(t, ScorchedGunsCompat.loadedAmmo(smg), 20, "magazine guns get nothing extra");
        ModSyncedDataKeys.RELOADING.setValue(p, false);
        Triggers.watchReload(p);
        t.succeed();
    }

    /** Firm Grip: while aiming, Spray and Pray's hip-fire spread increase becomes a decrease. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void firmGripFlipsHipFireSpreadWhileAiming(GameTestHelper t) {
        FakePlayer p = player(t, gun("greaser_smg"));
        var spread = BuiltInRegistries.ATTRIBUTE.getHolderOrThrow(net.minecraft.resources.ResourceKey.create(
                net.minecraft.core.registries.Registries.ATTRIBUTE, ResourceLocation.fromNamespaceAndPath("scguns", "spread_multiplier")));
        double base = p.getAttributeValue(spread);
        learn(p, "assault", "spray_and_pray", 3);
        ModSyncedDataKeys.AIMING.setValue(p, false);
        PlayerEvents.refreshAttributes(p);
        t.assertTrue(p.getAttributeValue(spread) > base, "hip fire spreads more: " + p.getAttributeValue(spread));
        ModSyncedDataKeys.AIMING.setValue(p, true);
        PlayerEvents.refreshAttributes(p);
        same(t, p.getAttributeValue(spread), base, "aiming without Firm Grip");
        learn(p, "precision", "firm_grip", 1);
        ModSyncedDataKeys.AIMING.setValue(p, true);
        PlayerEvents.refreshAttributes(p);
        t.assertTrue(p.getAttributeValue(spread) < base, "aiming with Firm Grip spreads less: " + p.getAttributeValue(spread));
        t.succeed();
    }

    /** Advanced Thermals gives SMGs, rifles and LMGs Hot Barrel, which Scorched Guns then sees. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void advancedThermalsGivesHotBarrel(GameTestHelper t) {
        ItemStack smg = gun("greaser_smg");
        FakePlayer p = player(t, smg);
        t.assertFalse(HotBarrelCache.hasHotBarrelEnchantment(smg), "before the talent");
        learn(p, "assault", "advanced_thermals", 1);
        t.assertTrue(HotBarrelCache.hasHotBarrelEnchantment(smg), "an SMG with the talent");
        ItemStack pistol = gun("defender_pistol");
        p.setItemInHand(InteractionHand.MAIN_HAND, pistol);
        PlayerEvents.refreshAttributes(p);
        t.assertFalse(HotBarrelCache.hasHotBarrelEnchantment(pistol), "a pistol is not covered");
        t.succeed();
    }

    /** Keywords from how the gun is held and fired. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void heldGunKeywords(GameTestHelper t) {
        FakePlayer p = player(t, gun("defender_pistol"));
        Set<String> pistol = Keywords.forHeld(p, p.getMainHandItem(), List.of());
        t.assertTrue(pistol.contains("one_handed") && !pistol.contains("full_auto"), "pistol: " + pistol);
        p.setItemInHand(InteractionHand.MAIN_HAND, gun("greaser_smg"));
        Set<String> smg = Keywords.forHeld(p, p.getMainHandItem(), List.of());
        t.assertTrue(smg.contains("full_auto") && !smg.contains("dual_wielding"), "SMG: " + smg);
        Zombie z = zombie(t, 3, 3);
        Headshots.begin(z, true);
        t.assertTrue(Headshots.isHeadshot(z), "headshot during the hit");
        Headshots.end();
        t.assertFalse(Headshots.isHeadshot(z), "no headshot after it");
        t.succeed();
    }

    /** A player with an empty Arcana Feed gun and this much Arcana. */
    private static FakePlayer fed(GameTestHelper t, String gun, int level, float arcana) {
        ItemStack stack = gun(gun);
        stack.enchant(t.getLevel().registryAccess().holderOrThrow(ArcanaRounds.ENCHANTMENT), level);
        setAmmo(stack, 0);
        FakePlayer p = player(t, stack);
        PlayerEvents.refreshAttributes(p);
        PlayerArcana.get(p).set(arcana);
        return p;
    }

    private static void close(GameTestHelper t, double actual, double expected, String what) {
        t.assertTrue(Math.abs(actual - expected) < 0.01, what + ": expected " + expected + ", got " + actual);
    }

    private static int ammoCarried(FakePlayer p, ItemStack stack) {
        return p.getInventory().countItem(ScorchedGunsCompat.reloadAmmo(stack));
    }

    /** Arcana Feed: a reload takes Arcana for the missing rounds and leaves the ammo in the inventory alone. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void arcanaFeedReloadsWithArcana(GameTestHelper t) {
        FakePlayer p = fed(t, "defender_pistol", 1, 100);
        ItemStack pistol = p.getMainHandItem();
        t.assertFalse(Gun.hasAmmo(pistol), "an empty gun can't fire, however much Arcana there is");
        int size = ScorchedGunsCompat.magazineSize(pistol);
        float full = ArcanaRounds.fullCost(pistol);
        close(t, full, size * 8.5 * 0.2 * 1.25, "Arcana for a full reload");
        p.getInventory().add(new ItemStack(ScorchedGunsCompat.reloadAmmo(pistol), 20));

        ReloadTracker tracker = new ReloadTracker(p);
        t.assertFalse(tracker.hasNoAmmo(p), "the reload can start");
        tracker.increaseMagAmmo(p);
        same(t, ScorchedGunsCompat.loadedAmmo(pistol), size, "rounds after the reload");
        same(t, ammoCarried(p, pistol), 20, "ammo in the inventory");
        close(t, PlayerArcana.get(p).amount(p), 100 - full, "Arcana after the reload");

        ServerPlayHandler.handleShoot(new C2SMessageShoot(0f, 0f), p);
        same(t, ScorchedGunsCompat.loadedAmmo(pistol), size - 1, "rounds after a shot");
        close(t, PlayerArcana.get(p).amount(p), 100 - full, "a shot costs no Arcana");
        new ReloadTracker(p).increaseMagAmmo(p);
        close(t, PlayerArcana.get(p).amount(p), 100 - full - full / size, "topping up costs one round");

        // Unloading gives back Arcana, never items.
        ServerPlayHandler.handleUnload(p);
        same(t, ScorchedGunsCompat.loadedAmmo(pistol), 0, "rounds after unloading");
        same(t, ammoCarried(p, pistol), 20, "ammo in the inventory after unloading");
        close(t, PlayerArcana.get(p).amount(p), 100 - full / size, "Arcana after unloading");
        t.succeed();
    }

    /** Arcana Feed with too little Arcana for all missing rounds: ammo from the inventory, or no reload at all. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void arcanaFeedFallsBackToAmmo(GameTestHelper t) {
        FakePlayer p = fed(t, "defender_pistol", 1, 10);
        ItemStack pistol = p.getMainHandItem();
        t.assertTrue(ArcanaRounds.lacksArcana(p, pistol), "10 Arcana is too little");
        t.assertTrue(new ReloadTracker(p).hasNoAmmo(p), "no reload without ammo and Arcana");
        new ReloadTracker(p).increaseMagAmmo(p);
        same(t, ScorchedGunsCompat.loadedAmmo(pistol), 0, "rounds without ammo and Arcana");

        int size = ScorchedGunsCompat.magazineSize(pistol);
        p.getInventory().add(new ItemStack(ScorchedGunsCompat.reloadAmmo(pistol), 20));
        t.assertFalse(new ReloadTracker(p).hasNoAmmo(p), "a reload with ammo");
        new ReloadTracker(p).increaseMagAmmo(p);
        same(t, ScorchedGunsCompat.loadedAmmo(pistol), size, "rounds from the inventory");
        same(t, ammoCarried(p, pistol), 20 - size, "ammo left in the inventory");
        close(t, PlayerArcana.get(p).amount(p), 10, "Arcana after a reload with ammo");
        ServerPlayHandler.handleUnload(p);
        same(t, ammoCarried(p, pistol), 20, "real rounds come back as items");

        // A mixed magazine gives back only the real rounds.
        setAmmo(pistol, 5);
        PlayerArcana.get(p).set(100);
        new ReloadTracker(p).increaseMagAmmo(p);
        same(t, ArcanaRounds.arcanaRounds(pistol), size - 5, "rounds from Arcana");
        ServerPlayHandler.handleShoot(new C2SMessageShoot(0f, 0f), p);
        same(t, ArcanaRounds.arcanaRounds(pistol), size - 5, "real rounds are fired first");
        ServerPlayHandler.handleUnload(p);
        same(t, ammoCarried(p, pistol), 24, "ammo after unloading a mixed magazine");
        t.succeed();
    }

    /** Guns loaded round by round need Arcana for all missing rounds to start, but pay for each as it goes in. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void arcanaFeedLoadsRoundByRound(GameTestHelper t) {
        FakePlayer p = fed(t, "winnie", 1, 100);
        ItemStack rifle = p.getMainHandItem();
        float round = ArcanaRounds.roundCost(rifle, ScorchedGunsCompat.reloadAmmo(rifle));
        ModSyncedDataKeys.RELOADING.setValue(p, true);
        ReloadTracker tracker = new ReloadTracker(p);
        t.assertFalse(tracker.hasNoAmmo(p), "the reload can start");
        tracker.increaseAmmo(p);
        int first = ScorchedGunsCompat.loadedAmmo(rifle);
        t.assertTrue(first > 0 && first < ScorchedGunsCompat.magazineSize(rifle), "the first rounds only: " + first);
        close(t, PlayerArcana.get(p).amount(p), 100 - first * round, "Arcana after the first rounds");
        PlayerArcana.get(p).set(0); // used by a skill halfway
        tracker.increaseAmmo(p);
        same(t, ScorchedGunsCompat.loadedAmmo(rifle), first, "rounds once the Arcana is gone");
        t.assertTrue(tracker.hasNoAmmo(p), "the reload ends");
        t.succeed();
    }

    /** One fuel can fills the whole gun. With Arcana every missing round counts, and no can is used. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void arcanaFeedFillsFuelGuns(GameTestHelper t) {
        FakePlayer p = fed(t, "basker", 1, 100);
        ItemStack gun = p.getMainHandItem();
        float full = ArcanaRounds.fullCost(gun);
        new ReloadTracker(p).reloadItem(p);
        same(t, ScorchedGunsCompat.loadedAmmo(gun), ScorchedGunsCompat.magazineSize(gun), "fuel after the reload");
        close(t, PlayerArcana.get(p).amount(p), 100 - full, "Arcana after the reload");
        t.succeed();
    }

    /** What an off-hand reload runs on is settled when it starts, even if the Arcana comes back before it ends. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void arcanaFeedSettlesOffHandReloadAtStart(GameTestHelper t) {
        FakePlayer p = fed(t, "defender_pistol", 1, 1);
        ItemStack off = p.getMainHandItem(), main = gun("defender_pistol");
        setAmmo(main, 12);
        p.setItemInHand(InteractionHand.MAIN_HAND, main);
        p.setItemInHand(InteractionHand.OFF_HAND, off);
        learn(p, "precision", "akimbo", 1);
        var round = ScorchedGunsCompat.reloadAmmo(off);
        p.getInventory().add(new ItemStack(round, 40));
        OffHandReload.start(p);
        t.assertTrue(OffHandReload.isReloading(p), "the off hand reloads");
        PlayerArcana.get(p).set(100);
        for (int i = 0; i < 100; i++) OffHandReload.tick(p);
        same(t, ScorchedGunsCompat.loadedAmmo(off), 12, "off hand after the reload");
        same(t, p.getInventory().countItem(round), 28, "rounds left");
        close(t, PlayerArcana.get(p).amount(p), 100, "Arcana after the reload");
        t.succeed();
    }

    /** Stronger ammo costs more in the same gun, higher levels cost less, and all of Scorched Guns' ammo has a price. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void arcanaFeedPricesAmmo(GameTestHelper t) {
        ItemStack gun = fed(t, "thunderhead", 1, 100).getMainHandItem();
        Gun data = ((GunItem) gun.getItem()).getModifiedGun(gun);
        var types = data.getAcceptedProjectiles();
        same(t, types.size(), 2, "ammo types of the Thunderhead");
        t.assertTrue(ArcanaRounds.roundCost(gun, types.get(1).getItem()) > 2 * ArcanaRounds.roundCost(gun, types.get(0).getItem()), "Krahg rounds cost much more than shatter rounds");
        float rocket = ArcanaRounds.roundCost(fed(t, "dozier_rl", 1, 0).getMainHandItem(), ScorchedGunsCompat.reloadAmmo(gun("dozier_rl")));
        float pistol = ArcanaRounds.roundCost(fed(t, "defender_pistol", 1, 0).getMainHandItem(), ScorchedGunsCompat.reloadAmmo(gun("defender_pistol")));
        t.assertTrue(rocket > 10 * pistol, "a rocket costs " + rocket + ", a pistol round " + pistol);
        close(t, ArcanaRounds.fullCost(fed(t, "defender_pistol", 3, 0).getMainHandItem()),
                ArcanaRounds.fullCost(fed(t, "defender_pistol", 1, 0).getMainHandItem()) / 2, "level III costs half");

        Set<String> unpriced = new java.util.TreeSet<>();
        for (var item : BuiltInRegistries.ITEM) {
            if (!(item instanceof GunItem g)) continue;
            for (var type : g.getGun().getAcceptedProjectiles()) {
                if (type.getItem().builtInRegistryHolder().getData(ArcanaRounds.AMMO_COST) == null) unpriced.add(type.getItem().toString());
            }
        }
        t.assertTrue(unpriced.isEmpty(), "ammo without a price: " + unpriced);
        t.succeed();
    }

    /** The fire rate attribute counts like a talent. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void fireRateAttributeFiresFaster(GameTestHelper t) {
        ItemStack pistol = gun("defender_pistol");
        FakePlayer p = player(t, pistol);
        p.getAttribute(GunAttributes.FIRE_RATE).setBaseValue(1.5);
        PlayerEvents.refreshAttributes(p);
        same(t, GunModifierHelper.getModifiedRate(pistol, 6), 4, "6 ticks at 50% more fire rate");
        same(t, GunModifierHelper.getModifiedRate(gun("krauser"), 6), 6, "a gun nobody holds");
        t.succeed();
    }

    /** The headshot damage attribute counts for hits on the head only. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void headshotDamageAttributeNeedsAHeadshot(GameTestHelper t) {
        FakePlayer p = player(t, gun("defender_pistol"));
        float normal = damageBy(t, p, false), plainHeadshot = damageBy(t, p, true);
        p.getAttribute(GunAttributes.HEADSHOT_DAMAGE).setBaseValue(1.5);
        t.assertTrue(normal > 0, "the hit deals damage");
        t.assertTrue(Math.abs(damageBy(t, p, false) - normal) < 0.001f, "a hit elsewhere stays the same");
        float headshot = damageBy(t, p, true);
        t.assertTrue(Math.abs(headshot - plainHeadshot * 1.5f) < 0.001f, "a headshot deals 50% more: " + headshot + " instead of " + plainHeadshot);
        t.succeed();
    }

    /** What a bullet that deals 2 takes from a cow, which wears no armor. */
    private static float damageBy(GameTestHelper t, FakePlayer p, boolean head) {
        var cow = t.spawn(EntityType.COW, 3, 2, 3);
        var bullet = EntityType.ARROW.create(t.getLevel());
        float before = cow.getHealth();
        Headshots.begin(bullet, head);
        try {
            cow.hurt(new DamageSource(p.registryAccess().holderOrThrow(ScorchedGunsCompat.BULLET), bullet, p), 2f);
        } finally {
            Headshots.end();
        }
        float dealt = before - cow.getHealth();
        cow.discard();
        return dealt;
    }

    /** The fire_rate effect (no talent uses it right now). */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void fireRateEffectFiresFaster(GameTestHelper t) {
        ItemStack pistol = gun("defender_pistol");
        FakePlayer p = player(t, pistol);
        same(t, GunModifierHelper.getModifiedRate(pistol, 4), 4, "before the effect");
        grantHeld(p, List.of(new PlayerSkills.ActiveEffect(effect("{\"type\": \"fire_rate\", \"value\": 0.08, \"when_any\": [\"pistol\", \"magnum\"]}"), 3)));
        // +24%: 4 ticks becomes 3.23, which the server rounds down so it never refuses a shot.
        same(t, GunModifierHelper.getModifiedRate(pistol, 4), 3, "with the effect");
        same(t, GunModifierHelper.getModifiedRate(pistol, 1), 1, "never below one tick");
        same(t, GunModifierHelper.getModifiedRate(gun("defender_pistol"), 4), 4, "a pistol nobody holds");

        // The client carries the leftover so the average comes out right.
        double exact = FireRates.exact(4, 0.24);
        double carry = 0;
        int total = 0;
        for (int i = 0; i < 100; i++) {
            int[] step = FireRates.step(carry, exact);
            t.assertTrue(step[0] == 3 || step[0] == 4, "wait " + step[0]);
            total += step[0];
            carry = step[1] / 1_000_000.0;
        }
        t.assertTrue(Math.abs(total - exact * 100) < 1.0, "100 shots took " + total + " ticks, expected about " + exact * 100);
        same(t, FireRates.step(0, 0.8)[0], 1, "never below one tick on the client");
        EnchantBonuses.forget(p);
        t.succeed();
    }

    /** The fire_mode effect (no talent uses it right now). */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void fireModeEffectMakesPistolsFullAuto(GameTestHelper t) {
        ItemStack pistol = gun("defender_pistol");
        FakePlayer p = player(t, pistol);
        same(t, mode(pistol), FireMode.SEMI_AUTO, "before the effect");
        List<PlayerSkills.ActiveEffect> auto = List.of(new PlayerSkills.ActiveEffect(effect("{\"type\": \"fire_mode\", \"when\": [\"pistol\"]}"), 1));
        grantHeld(p, auto);
        same(t, mode(pistol), FireMode.AUTOMATIC, "with the effect");
        same(t, ((GunItem) pistol.getItem()).getGun().getGeneral().getFireMode(), FireMode.SEMI_AUTO, "the pistol's own stats");
        same(t, mode(gun("defender_pistol")), FireMode.SEMI_AUTO, "a pistol nobody holds");
        t.assertTrue(pistol.get(DataComponents.CUSTOM_DATA) == null || !pistol.get(DataComponents.CUSTOM_DATA).copyTag().contains("Gun"),
                "the effect wrote to the pistol");
        p.setItemInHand(InteractionHand.MAIN_HAND, gun("micina"));
        grantHeld(p, List.of(new PlayerSkills.ActiveEffect(effect("{\"type\": \"fire_mode\"}"), 1)));
        same(t, mode(p.getMainHandItem()), FireMode.BURST, "a burst gun keeps its mode");
        EnchantBonuses.forget(p);
        FireModes.forget(p);
        t.succeed();
    }
}
