package net.scorchedskills.gametest;

import com.mojang.authlib.GameProfile;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.event.PlayerEvents;
import net.scorchedskills.keyword.Keywords;
import net.scorchedskills.player.PlayerSkills;
import net.scorchedskills.skill.SkillTree;
import net.scorchedskills.skill.SkillTrees;
import top.ribs.scguns.common.Gun;
import top.ribs.scguns.common.ProjectileManager;
import top.ribs.scguns.entity.projectile.ProjectileEntity;
import top.ribs.scguns.init.ModEnchantments;
import top.ribs.scguns.item.GunItem;

import java.util.HashSet;
import java.util.List;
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

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void talentGrantsEnchantWithoutTouchingGun(GameTestHelper t) {
        ItemStack shotgun = gun("combat_shotgun");
        FakePlayer p = player(t, shotgun);
        same(t, level(ModEnchantments.QUICK_HANDS, shotgun), 0, "before the talent");
        learn(p, "breacher", "shell_juggler", 1);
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
        learn(p, "breacher", "shell_juggler", 1);
        same(t, level(ModEnchantments.QUICK_HANDS, shotgun), 2, "1 on the gun + 1 from the talent");
        learn(p, "breacher", "shell_juggler", 50);
        same(t, level(ModEnchantments.QUICK_HANDS, shotgun),
                quickHands.value().getMaxLevel() + SkillsConfig.MAX_ENCHANT_OVER_LIMIT.get(), "capped level");
        same(t, shotgun.get(DataComponents.ENCHANTMENTS).getLevel(quickHands), 1, "level stored on the gun");
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void talentOnlyAppliesToMatchingGuns(GameTestHelper t) {
        ItemStack pistol = gun("defender_pistol");
        learn(player(t, pistol), "breacher", "shell_juggler", 1);
        same(t, level(ModEnchantments.QUICK_HANDS, pistol), 0, "pistol with a shotgun talent");
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void bulletKeepsTalentLevelAfterWeaponSwitch(GameTestHelper t) {
        ItemStack sniper = gun("iron_spear");
        FakePlayer p = player(t, sniper);
        learn(p, "marksman", "armor_piercing", 2);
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
        same(t, SkillTrees.SERVER.all().size(), 6, "skill trees");
        for (SkillTree tree : SkillTrees.SERVER.all()) {
            Set<String> cells = new HashSet<>();
            tree.nodes().values().forEach(n ->
                    t.assertTrue(cells.add(n.x() + "," + n.y()), "overlapping node " + tree.id() + "#" + n.id()));
        }
        t.succeed();
    }
}
