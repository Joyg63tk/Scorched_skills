package net.scorchedskills.gametest;

import com.mojang.authlib.GameProfile;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.dualwield.DualWield;
import net.scorchedskills.dualwield.OffHandReload;
import net.scorchedskills.event.PlayerEvents;
import net.scorchedskills.keyword.Keywords;
import net.scorchedskills.player.PlayerSkills;
import net.scorchedskills.skill.SkillEffect;
import net.scorchedskills.skill.SkillNode;
import net.scorchedskills.skill.SkillTree;
import net.scorchedskills.skill.SkillTrees;
import top.ribs.scguns.common.Gun;
import top.ribs.scguns.common.ProjectileManager;
import top.ribs.scguns.common.network.ServerPlayHandler;
import top.ribs.scguns.entity.projectile.ProjectileEntity;
import top.ribs.scguns.init.ModEnchantments;
import top.ribs.scguns.item.GunItem;
import top.ribs.scguns.network.message.C2SMessageShoot;
import top.ribs.scguns.util.GunModifierHelper;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Run with: gradlew runGameTestServer */
@GameTestHolder(ScorchedSkills.MODID)
@PrefixGameTestTemplate(false)
public final class SkillGameTests {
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

    private static Holder<Enchantment> registered(GameTestHelper t, Holder<Enchantment> h) {
        return t.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(h.getKey());
    }

    /** Asked the same way Scorched Guns asks when given a ModEnchantments holder. */
    private static int level(Holder<Enchantment> enchantment, ItemStack stack) {
        return EnchantmentHelper.getItemEnchantmentLevel(enchantment, stack);
    }

    private static void same(GameTestHelper t, int actual, int expected, String what) {
        t.assertTrue(actual == expected, what + ": expected " + expected + ", got " + actual);
    }

    private static ItemStack loaded(String id) {
        ItemStack stack = gun(id);
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt("AmmoCount", 6));
        return stack;
    }

    private static void shoot(FakePlayer p, boolean offHand) {
        DualWield.selectHand(p, offHand);
        ServerPlayHandler.handleShoot(new C2SMessageShoot(0f, 0f), p);
    }

    /** Both shots land in one tick, so this also checks that two of the same gun do not share a cooldown. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void dualWieldNeedsTheTalentAndFiresTheChosenHand(GameTestHelper t) {
        ItemStack main = loaded("defender_pistol"), off = loaded("defender_pistol");
        FakePlayer p = player(t, main);
        p.setItemInHand(InteractionHand.OFF_HAND, off);
        shoot(p, true);
        same(t, Gun.getAmmoCount(main), 5, "main hand, asked for the off hand without the talent");
        same(t, Gun.getAmmoCount(off), 6, "off hand without the talent");

        FakePlayer dual = player(t, loaded("defender_pistol"));
        dual.setItemInHand(InteractionHand.OFF_HAND, loaded("defender_pistol"));
        main = dual.getMainHandItem();
        off = dual.getOffhandItem();
        learn(dual, "precision", "akimbo", 1);
        shoot(dual, false);
        shoot(dual, true);
        same(t, Gun.getAmmoCount(main), 5, "main hand");
        same(t, Gun.getAmmoCount(off), 5, "off hand");
        t.assertTrue(dual.getMainHandItem() == main && dual.getOffhandItem() == off, "the guns did not end up back in their hands");
        shoot(dual, true);
        same(t, Gun.getAmmoCount(off), 5, "off hand fired again during its cooldown");
        t.succeed();
    }

@GameTest(template = TEMPLATE, templateNamespace = NS)
public static void offHandReloadFillsOnlyTheOffHand(GameTestHelper t) {
    // A magazine gun, and one loaded round by round. Both start with 6 rounds in the main hand.
    for (String id : List.of("defender_pistol", "sequoia")) {
        FakePlayer p = player(t, loaded(id));
        ItemStack main = p.getMainHandItem(), off = loaded(id);
        p.setItemInHand(InteractionHand.OFF_HAND, off);
        CustomData.update(DataComponents.CUSTOM_DATA, off, tag -> tag.putInt("AmmoCount", 4));
        Gun gun = ((GunItem) off.getItem()).getModifiedGun(off);
        var round = Gun.getSelectedProjectileItem(off, gun);
        int capacity = GunModifierHelper.getModifiedAmmoCapacity(off, gun);
        p.getInventory().add(new ItemStack(round, 40));

        OffHandReload.start(p);
        t.assertFalse(OffHandReload.isReloading(p), id + " reloaded without the talent");
        learn(p, "precision", "akimbo", 1);
        OffHandReload.start(p);
        t.assertTrue(OffHandReload.isReloading(p), id + " did not start reloading");
        shoot(p, true);
        same(t, Gun.getAmmoCount(off), 4, id + " fired while it was reloading");
        shoot(p, false);
        t.assertFalse(OffHandReload.isReloading(p), id + " kept reloading after a main-hand shot");

        OffHandReload.start(p);
        OffHandReload.tick(p);
        same(t, Gun.getAmmoCount(off), 4, id + " reloaded at once");
        for (int i = 0; i < 100; i++) OffHandReload.tick(p);
        same(t, Gun.getAmmoCount(off), capacity, id + " off hand after the reload");
        same(t, Gun.getAmmoCount(main), 5, id + " main hand after the reload");
        same(t, p.getInventory().countItem(round), 40 - (capacity - 4), id + " rounds left");
        t.assertFalse(OffHandReload.isReloading(p), id + " never finished");
    }
    t.succeed();
}

/** Akimbo SMGs pairs SMGs; an SMG with a pistol needs both Akimbo talents; Run and Gun doubles with two SMGs. */
@GameTest(template = TEMPLATE, templateNamespace = NS)
public static void akimboSmgsPairsSmgs(GameTestHelper t) {
    FakePlayer p = player(t, loaded("greaser_smg"));
    p.setItemInHand(InteractionHand.OFF_HAND, loaded("mak_mkii"));
    learn(p, "precision", "akimbo", 1);
    t.assertFalse(DualWield.canDualWield(p, PlayerSkills.get(p), SkillTrees.SERVER), "Akimbo alone paired two SMGs");
    learn(p, "assault", "akimbo_smgs", 1);
    t.assertTrue(DualWield.canDualWield(p, PlayerSkills.get(p), SkillTrees.SERVER), "Akimbo SMGs could not pair two SMGs");
    p.setItemInHand(InteractionHand.OFF_HAND, loaded("defender_pistol"));
    t.assertTrue(DualWield.canDualWield(p, PlayerSkills.get(p), SkillTrees.SERVER), "both talents: an SMG with a pistol");

    FakePlayer q = player(t, loaded("greaser_smg"));
    q.setItemInHand(InteractionHand.OFF_HAND, loaded("defender_pistol"));
    learn(q, "assault", "akimbo_smgs", 1);
    t.assertFalse(DualWield.canDualWield(q, PlayerSkills.get(q), SkillTrees.SERVER), "Akimbo SMGs alone paired an SMG with a pistol");
    for (String other : List.of("marlin", "combat_shotgun")) {
        q.setItemInHand(InteractionHand.OFF_HAND, loaded(other));
        t.assertFalse(DualWield.canDualWield(q, PlayerSkills.get(q), SkillTrees.SERVER), "paired an SMG with " + other);
    }

    var speed = net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED;
    q.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
    learn(q, "assault", "run_and_gun", 3);
    double one = q.getAttributeValue(speed);
    q.setItemInHand(InteractionHand.OFF_HAND, loaded("mak_mkii"));
    PlayerEvents.refreshAttributes(q);
    double two = q.getAttributeValue(speed);
    t.assertTrue(two > one, "Run and Gun with two SMGs: " + two + " vs " + one);
    t.succeed();
}

@GameTest(template = TEMPLATE, templateNamespace = NS)
public static void dualWieldOnlyPairsCoveredGuns(GameTestHelper t) {
        for (String other : List.of("combat_shotgun", "iron_spear", "rat_king_and_queen", "whizzbanger", "micina", "greaser_smg", "mak_mkii")) {
            FakePlayer p = player(t, loaded("defender_pistol"));
            p.setItemInHand(InteractionHand.OFF_HAND, loaded(other));
            learn(p, "precision", "akimbo", 1);
            t.assertFalse(DualWield.canDualWield(p, PlayerSkills.get(p), SkillTrees.SERVER), "paired a pistol with " + other);
        }
        for (String other : List.of("sequoia", "defender_pistol")) {
            FakePlayer p = player(t, loaded("defender_pistol"));
            p.setItemInHand(InteractionHand.OFF_HAND, loaded(other));
            learn(p, "precision", "akimbo", 1);
            t.assertTrue(DualWield.canDualWield(p, PlayerSkills.get(p), SkillTrees.SERVER), "could not pair a pistol with " + other);
        }
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void talentGrantsEnchantWithoutTouchingGun(GameTestHelper t) {
        ItemStack shotgun = gun("combat_shotgun");
        FakePlayer p = player(t, shotgun);
        same(t, level(ModEnchantments.QUICK_HANDS, shotgun), 0, "before the talent");
        learn(p, "engineering", "shell_juggler", 1);
        same(t, level(ModEnchantments.QUICK_HANDS, shotgun), 1, "Scorched Guns lookup");
        same(t, level(registered(t, ModEnchantments.QUICK_HANDS), shotgun), 1, "registry lookup");
        t.assertTrue(shotgun.get(DataComponents.ENCHANTMENTS).isEmpty(), "the gun was written to");
        same(t, level(ModEnchantments.QUICK_HANDS, shotgun.copy()), 0, "a copy nobody holds");

        FakePlayer other = player(t, shotgun.copy());
        PlayerEvents.refreshAttributes(other);
        same(t, level(ModEnchantments.QUICK_HANDS, other.getMainHandItem()), 0, "a player without the talent");

        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        same(t, level(ModEnchantments.QUICK_HANDS, shotgun), 0, "after putting the gun away");
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void talentAddsToExistingLevelUpToCap(GameTestHelper t) {
        ItemStack shotgun = gun("combat_shotgun");
        Holder<Enchantment> quickHands = registered(t, ModEnchantments.QUICK_HANDS);
        shotgun.enchant(quickHands, 1);
        FakePlayer p = player(t, shotgun);
        learn(p, "engineering", "shell_juggler", 1);
        same(t, level(ModEnchantments.QUICK_HANDS, shotgun), 2, "1 on the gun + 1 from the talent");
        learn(p, "engineering", "shell_juggler", 50);
        same(t, level(ModEnchantments.QUICK_HANDS, shotgun),
                quickHands.value().getMaxLevel() + SkillsConfig.MAX_ENCHANT_OVER_LIMIT.get(), "capped level");
        same(t, shotgun.get(DataComponents.ENCHANTMENTS).getLevel(quickHands), 1, "level stored on the gun");
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void talentOnlyAppliesToMatchingGuns(GameTestHelper t) {
        ItemStack pistol = gun("defender_pistol");
        learn(player(t, pistol), "engineering", "shell_juggler", 1);
        same(t, level(ModEnchantments.QUICK_HANDS, pistol), 0, "pistol with a shotgun talent");
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void bulletKeepsTalentLevelAfterWeaponSwitch(GameTestHelper t) {
        ItemStack sniper = gun("iron_spear");
        FakePlayer p = player(t, sniper);
        learn(p, "engineering", "armor_piercing", 2);
        GunItem item = (GunItem) sniper.getItem();
        Gun gun = item.getModifiedGun(sniper);
        ProjectileEntity bullet = ProjectileManager.getInstance()
                .getFactory(BuiltInRegistries.ITEM.getKey(gun.getProjectile().getItem()))
                .create(t.getLevel(), p, sniper, item, gun);
        bullet.setWeapon(sniper);
        t.getLevel().addFreshEntity(bullet);
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        PlayerEvents.refreshAttributes(p);
        same(t, level(ModEnchantments.PUNCTURING, bullet.getWeapon()), 2, "level on the bullet");
        t.assertTrue(sniper.get(DataComponents.ENCHANTMENTS).isEmpty(), "the player's gun was written to");
        bullet.discard();
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void gunBashIsMeleeAndOffhandSwordIsNot(GameTestHelper t) {
        FakePlayer p = player(t, gun("combat_shotgun"));
        Zombie z = t.spawn(EntityType.ZOMBIE, 3, 2, 3);
        Set<String> bash = Keywords.forAttack(p, z, p.damageSources().playerAttack(p), List.of());
        t.assertTrue(bash.containsAll(Set.of("gun", "shotgun", "melee")), "gun bash keywords: " + bash);
        t.assertFalse(bash.contains("bullet") || bash.contains("hip_fire") || bash.contains("aiming"), "gun bash keywords: " + bash);

        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.IRON_SWORD));
        p.swing(InteractionHand.OFF_HAND, true);
        t.assertTrue(Keywords.forAttack(p, z, p.damageSources().playerAttack(p), List.of()).isEmpty(), "off-hand sword counted as a gun hit");
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void gunsHaveTheRightDamageKeywords(GameTestHelper t) {
        for (String id : List.of("bomb_lance", "floundergat", "marlin", "sequoia", "spirulida")) {
            t.assertFalse(held(t, id).contains("fire"), id + " should not be fire");
        }
        for (String id : List.of("basker", "spitfire")) t.assertTrue(held(t, id).contains("fire"), id + " should be fire");
        t.assertTrue(held(t, "marlin").contains("advantage:fire"), "marlin should keep advantage:fire");
        t.assertFalse(held(t, "weevil").contains("explosive"), "weevil should not be explosive");
        for (String id : List.of("blooper", "cyclone", "dozier_rl", "hammer_gl", "rocket_rifle", "scratches",
                "terra_incognita", "thunderhead", "triquetra", "truant")) {
            t.assertTrue(held(t, id).contains("explosive"), id + " should be explosive");
        }
        t.succeed();
    }

    private static Set<String> held(GameTestHelper t, String id) {
        ItemStack stack = gun(id);
        return Keywords.forHeld(player(t, stack), stack, List.of());
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void allTreesLoad(GameTestHelper t) {
        List<String> ids = SkillTrees.SERVER.all().stream().map(tree -> tree.id().getPath()).toList();
        t.assertTrue(ids.equals(List.of("precision", "assault", "demolition", "engineering")), "specializations: " + ids);
        for (SkillTree tree : SkillTrees.SERVER.all()) {
            Set<String> cells = new HashSet<>();
            tree.nodes().values().forEach(n ->
                    t.assertTrue(cells.add(n.x() + "," + n.y()), "overlapping node " + tree.id() + "#" + n.id()));
        }
        t.succeed();
    }

    /** Several starters on the top row; a talent with arrows into it has no point gate, any other one is gated by its row. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void treesFollowTheUnlockRules(GameTestHelper t) {
        Map<String, Integer> totals = new HashMap<>();
        for (SkillTree tree : SkillTrees.SERVER.all()) {
            int starters = 0, points = 0, gated = 0;
            for (SkillNode node : tree.nodes().values()) {
                String name = tree.id() + "#" + node.id();
                points += node.cost() * node.maxRank();
                t.assertTrue(node.x() >= 0 && node.x() < 7 && node.y() >= 0 && node.y() < 7, name + " is off the grid");
                if (node.requires().isEmpty()) {
                    t.assertTrue(node.treePoints() == SkillNode.POINTS_PER_ROW * node.y(), name + " needs " + node.treePoints() + " points");
                    if (node.y() == 0) starters++;
                } else {
                    t.assertTrue(node.treePoints() == 0, name + " has arrows and a point gate");
                    gated++;
                }
                for (String req : node.requires()) {
                    t.assertTrue(tree.node(req).y() < node.y(), name + " is not below " + req);
                }
            }
            totals.put(tree.id().getPath(), points);
            t.assertTrue(gated >= 6, tree.id() + " has " + gated + " talents behind arrows");
            t.assertTrue(starters >= 2, tree.id() + " has " + starters + " starters");
            for (SkillNode node : tree.nodes().values()) {
                t.assertTrue(node.treePoints() <= points - node.cost() * node.maxRank(), node.id() + " can never unlock");
            }
        }
        // Filling any tree takes about as many points as filling Precision, and one tree fits within the level cap.
        totals.forEach((name, points) -> t.assertTrue(Math.abs(points - totals.get("precision")) <= 10, name + " takes " + points + " points: " + totals));
        t.assertTrue(SkillsConfig.MAX_LEVEL.getDefault() == 100, "level cap " + SkillsConfig.MAX_LEVEL.getDefault());
        t.succeed();
    }

    /** Arrows need any one source at max rank; other talents need 5 points in the tree per row. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void unlockRulesUseMaxRankAndRowPoints(GameTestHelper t) {
        SkillTree assault = SkillTrees.SERVER.get(ScorchedSkills.id("assault"));
        PlayerSkills s = new PlayerSkills();
        s.addPoints(100);
        SkillNode twin = assault.node("twin_loading"), quad = assault.node("quad_loading"), pointBlank = assault.node("point_blank");
        SkillNode crowd = assault.node("crowd_dispersal"), stand = assault.node("stand_your_ground");
        t.assertTrue(s.canAllocate(assault, pointBlank) == PlayerSkills.AllocateResult.NEEDS_TREE_POINTS, "row 1 needs 5 points");
        for (int i = 0; i < 5; i++) s.allocate(assault, assault.node("buckshot_training"));
        t.assertTrue(s.canAllocate(assault, pointBlank) == PlayerSkills.AllocateResult.OK, "5 points open row 1");
        t.assertTrue(s.canAllocate(assault, quad) == PlayerSkills.AllocateResult.MISSING_REQUIREMENT, "quad loading needs twin loading");
        s.allocate(assault, twin);
        t.assertTrue(s.canAllocate(assault, quad) == PlayerSkills.AllocateResult.OK, "maxed twin loading opens quad loading with no row gate");
        for (int i = 0; i < 3; i++) s.allocate(assault, pointBlank);
        for (int i = 0; i < 3; i++) s.allocate(assault, assault.node("pump_action"));
        t.assertTrue(s.pointsInTree(assault) == 12, "12 points spent");
        t.assertTrue(s.canAllocate(assault, crowd) == PlayerSkills.AllocateResult.NEEDS_TREE_POINTS, "row 4 needs 20 points");
        for (int i = 0; i < 3; i++) s.allocate(assault, assault.node("hip_shooter"));
        for (int i = 0; i < 5; i++) s.allocate(assault, assault.node("mobility"));
        t.assertTrue(s.pointsInTree(assault) == 20, "20 points spent");
        t.assertTrue(s.canAllocate(assault, crowd) == PlayerSkills.AllocateResult.OK, "20 points open row 4");
        for (int i = 0; i < 4; i++) s.allocate(assault, crowd);
        t.assertTrue(s.canAllocate(assault, stand) == PlayerSkills.AllocateResult.MISSING_REQUIREMENT, "crowd dispersal is not maxed");
        s.allocate(assault, crowd);
        t.assertTrue(s.canAllocate(assault, stand) == PlayerSkills.AllocateResult.OK, "maxed crowd dispersal opens stand your ground");
        SkillTree precision = SkillTrees.SERVER.get(ScorchedSkills.id("precision"));
        PlayerSkills p = new PlayerSkills();
        p.addPoints(100);
        for (int i = 0; i < 3; i++) p.allocate(precision, precision.node("side_arm"));
        t.assertTrue(p.canAllocate(precision, precision.node("ready_to_draw")) == PlayerSkills.AllocateResult.OK, "either arrow source is enough");
        t.succeed();
    }

    /** A typo in an id would otherwise just make a skill do nothing. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void treesOnlyUseThingsThatExist(GameTestHelper t) {
        var enchantments = t.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        for (SkillTree tree : SkillTrees.SERVER.all()) {
            t.assertTrue(BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(tree.icon())), "no item " + tree.icon());
            for (SkillNode node : tree.nodes().values()) {
                t.assertTrue(BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(node.icon())), "no item " + node.icon());
                for (SkillEffect e : node.effects()) {
                    boolean ok = switch (e.type()) {
                        case ATTRIBUTE -> BuiltInRegistries.ATTRIBUTE.containsKey(e.id());
                        case APPLY_EFFECT -> BuiltInRegistries.MOB_EFFECT.containsKey(e.id());
                        case ENCHANTMENT -> enchantments.get(net.minecraft.resources.ResourceKey.create(Registries.ENCHANTMENT, e.id())).isPresent();
                        default -> true;
                    };
                    t.assertTrue(ok, node.id() + " uses unknown " + e.type() + " " + e.id());
                }
            }
        }
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void engineeringTunesAnyGun(GameTestHelper t) {
        FakePlayer p = player(t, gun("defender_pistol"));
        var speed = BuiltInRegistries.ATTRIBUTE.getHolder(ResourceLocation.parse("scguns:projectile_speed")).orElseThrow();
        double before = p.getAttributeValue(speed);
        learn(p, "engineering", "high_velocity", 3);
        double after = p.getAttributeValue(speed);
        t.assertTrue(Math.abs(after - before * 1.24) < 1e-6, "projectile speed went from " + before + " to " + after);
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        PlayerEvents.refreshAttributes(p);
        t.assertTrue(Math.abs(p.getAttributeValue(speed) - before) < 1e-6, "the bonus stayed without a gun");
        t.succeed();
    }

    /** Saves from when there were classes still load, and get the points back that were in the old trees. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void oldClassSavesAreRefunded(GameTestHelper t) {
        CompoundTag ranks = new CompoundTag();
        ranks.putInt("scorched_skills:breacher#buckshot_training", 5);
        CompoundTag save = new CompoundTag();
        save.putString("class", "scorched_skills:breacher");
        save.putInt("level", 9);
        save.putInt("earned", 9);
        save.putInt("spent", 5);
        save.put("ranks", ranks);
        PlayerSkills skills = PlayerSkills.CODEC.parse(NbtOps.INSTANCE, save).getOrThrow();
        same(t, skills.level(), 9, "level");
        t.assertTrue(skills.refundRemovedTrees(SkillTrees.SERVER), "nothing was refunded");
        same(t, skills.unspentPoints(), 9, "unspent points");
        SkillTree assault = SkillTrees.SERVER.get(ScorchedSkills.id("assault"));
        skills.allocate(assault, assault.node("buckshot_training"));
        t.assertFalse(skills.refundRemovedTrees(SkillTrees.SERVER), "a current build was refunded");
        same(t, skills.unspentPoints(), 8, "unspent points after spending one");
        t.succeed();
    }
}
