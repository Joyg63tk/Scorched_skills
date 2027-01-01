package net.scorchedskills.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.worldtier.MobArsenal;
import net.scorchedskills.worldtier.WorldTiers;
import top.ribs.scguns.common.Gun;
import top.ribs.scguns.entity.projectile.ProjectileEntity;
import top.ribs.scguns.entity.weapon.ScGunsWeapon;
import top.ribs.scguns.item.GunItem;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Mob guns, raids and Invaders by world tier. What needs Apotheosis is in WorldTierChecks and passes unchecked without it. */
@GameTestHolder(ScorchedSkills.MODID)
@PrefixGameTestTemplate(false)
public final class WorldTierGameTests {
    private static final String TEMPLATE = "igloo/top";
    private static final String NS = "minecraft";

    private static void withApotheosis(GameTestHelper t, Runnable test) {
        if (ModList.get().isLoaded("apotheosis")) {
            test.run();
            return;
        }
        ScorchedSkills.LOGGER.warn("Apotheosis is not installed: test skipped");
        t.succeed();
    }

    /** A gun that only players can fire would leave the mob standing there. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void mobsCanFireEveryGun(GameTestHelper t) {
        List<String> problems = new ArrayList<>();
        Zombie mob = t.spawnWithNoFreeWill(EntityType.ZOMBIE, 3, 3, 3);
        List<ProjectileEntity> shots = new ArrayList<>();
        Consumer<EntityJoinLevelEvent> watch = event -> {
            if (event.getEntity() instanceof ProjectileEntity shot && shot.getShooter() == mob) shots.add(shot);
        };
        NeoForge.EVENT_BUS.addListener(EntityJoinLevelEvent.class, watch);
        int guns = 0;
        for (int tier = 0; tier < MobArsenal.TIERS.size(); tier++) {
            MobArsenal.Arsenal arsenal = MobArsenal.get(tier);
            if (arsenal.guns().size() < 6 || arsenal.eliteGuns().size() < 4 || arsenal.eliteArmor().size() != 4) problems.add(MobArsenal.TIERS.get(tier) + " is incomplete");
            List<Item> all = new ArrayList<>(arsenal.guns());
            all.addAll(arsenal.eliteGuns());
            for (Item item : all) {
                guns++;
                if (!(item instanceof GunItem gunItem)) {
                    problems.add(item + " is no gun");
                    continue;
                }
                ItemStack stack = new ItemStack(item);
                CompoundTag tag = new CompoundTag();
                tag.putInt("AmmoCount", gunItem.getModifiedGun(stack).getReloads().getMaxAmmo());
                tag.putBoolean("scguns:MobGun", true);
                stack.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(tag));
                mob.setItemSlot(EquipmentSlot.MAINHAND, stack);
                shots.clear();
                int ammo = Gun.getAmmoCount(stack);
                try {
                    ScGunsWeapon weapon = new ScGunsWeapon(stack);
                    weapon.performRangedAttackIWeapon(mob, mob.getX(), mob.getY() + 30, mob.getZ(), weapon.getProjectileSpeed());
                } catch (RuntimeException e) {
                    problems.add(item + " throws " + e);
                    continue;
                }
                if (shots.isEmpty()) problems.add(item + " fires nothing");
                if (Gun.getAmmoCount(stack) >= ammo) problems.add(item + " uses no ammo");
                shots.forEach(ProjectileEntity::discard);
            }
        }
        if (guns < 60) problems.add("only " + guns + " guns: some ids are wrong");
        NeoForge.EVENT_BUS.unregister(watch);
        mob.discard();
        t.assertTrue(problems.isEmpty(), String.join("; ", problems));
        t.succeed();
    }

    /** Level 5 has no raids in Scorched Guns; it must not fall back to the Redcoats. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void everyTierHasRaids(GameTestHelper t) {
        for (int level = 1; level <= 4; level++) t.assertTrue(WorldTiers.highestRaidLevel(level) == level, "no raids of level " + level);
        t.assertTrue(WorldTiers.highestRaidLevel(5) == 4, "level 5 uses level " + WorldTiers.highestRaidLevel(5));
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void mobGunsFollowTheWorldTier(GameTestHelper t) {
        withApotheosis(t, () -> WorldTierChecks.mobGunsFollowTheWorldTier(t));
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void newPlayersAreProtected(GameTestHelper t) {
        withApotheosis(t, () -> WorldTierChecks.newPlayersAreProtected(t));
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void invadersCarryGuns(GameTestHelper t) {
        withApotheosis(t, () -> WorldTierChecks.invadersCarryGuns(t));
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void enemiesGetHealthByTier(GameTestHelper t) {
        withApotheosis(t, () -> WorldTierChecks.enemiesGetHealthByTier(t));
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void raidWinsUnlockTiers(GameTestHelper t) {
        withApotheosis(t, () -> WorldTierChecks.raidWinsUnlockTiers(t));
    }
}
