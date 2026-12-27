package net.scorchedskills.gametest;

import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.core.CoreShield;
import net.scorchedskills.core.SoulCoreBlockEntity;
import net.scorchedskills.core.SoulCoreContent;
import net.scorchedskills.core.SoulCoreTarget;
import net.scorchedskills.core.Vehicles;
import top.ribs.scguns.common.Gun;
import top.ribs.scguns.common.ProjectileManager;
import top.ribs.scguns.entity.projectile.ProjectileEntity;
import top.ribs.scguns.item.GunItem;

import java.util.UUID;
import java.util.function.Consumer;

import static net.scorchedskills.gametest.SoulCoreGameTests.gems;
import static net.scorchedskills.gametest.SoulCoreGameTests.near;
import static net.scorchedskills.gametest.SoulCoreGameTests.same;

/**
 * The Soul Core on a real vehicle: a cube with the core in the middle, turned into a vehicle by Sable's own command.
 * Put Sable and what it needs in run/mods. Without it these tests pass without checking anything, and say so.
 */
@GameTestHolder(ScorchedSkills.MODID)
@PrefixGameTestTemplate(false)
public final class VehicleGameTests {
    private static final String TEMPLATE = "igloo/top";
    private static final String NS = "minecraft";
    /** High above the test's structure: a floor, with the vehicle on it. */
    private static final int FLOOR = 40;
    private static final BlockPos CORE = new BlockPos(3, FLOOR + 2, 3);

    private record Vehicle(SoulCoreBlockEntity core, UUID id, Vec3 center) {}

    private static void onVehicle(GameTestHelper t, Block hull, int fuel, Consumer<Vehicle> test) {
        if (!ModList.get().isLoaded("sable")) {
            ScorchedSkills.LOGGER.warn("Sable is not installed: vehicle test skipped");
            t.succeed();
            return;
        }
        for (BlockPos p : BlockPos.betweenClosed(0, FLOOR, 0, 7, FLOOR, 7)) t.setBlock(p, Blocks.OBSIDIAN);
        for (BlockPos p : BlockPos.betweenClosed(CORE.offset(-1, -1, -1), CORE.offset(1, 1, 1))) t.setBlock(p, hull);
        t.setBlock(CORE, SoulCoreContent.SOUL_CORE.get());
        SoulCoreBlockEntity core = t.getBlockEntity(CORE);
        core.items().setStackInSlot(SoulCoreBlockEntity.FUEL, gems(fuel));
        core.items().setStackInSlot(SoulCoreBlockEntity.FIRST_UPGRADE, new ItemStack(SoulCoreContent.CAPACITY_UPGRADE.get()));
        UUID id = core.coreId();
        BlockPos a = t.absolutePos(CORE.offset(-1, -1, -1)), b = t.absolutePos(CORE.offset(1, 1, 1));
        var server = t.getLevel().getServer();
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withLevel(t.getLevel()).withPermission(4),
                "sable assemble area %d %d %d %d %d %d".formatted(a.getX(), a.getY(), a.getZ(), b.getX(), b.getY(), b.getZ()));
        t.runAfterDelay(45, () -> {
            SoulCoreBlockEntity moved = CoreShield.byId(id);
            t.assertTrue(moved != null, "the core is gone after assembly");
            UUID vehicle = Vehicles.at(t.getLevel(), moved.getBlockPos());
            t.assertTrue(vehicle != null, "the core is not on a vehicle");
            test.accept(new Vehicle(moved, vehicle, Vehicles.toWorld(t.getLevel(), Vec3.atCenterOf(moved.getBlockPos()))));
        });
    }

    private static int hullBlocks(GameTestHelper t, Vehicle v, Block hull) {
        int n = 0;
        BlockPos c = v.core().getBlockPos();
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-1, -1, -1), c.offset(1, 1, 1))) if (t.getLevel().getBlockState(p).is(hull)) n++;
        return n;
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 200)
    public static void assemblyMovesTheCoreWhole(GameTestHelper t) {
        onVehicle(t, Blocks.IRON_BLOCK, 5, v -> {
            same(t, v.core().items().getStackInSlot(SoulCoreBlockEntity.FUEL).getCount() >= 4, true, "gems moved");
            same(t, v.core().items().getStackInSlot(SoulCoreBlockEntity.FIRST_UPGRADE).is(SoulCoreContent.CAPACITY_UPGRADE.get()), true, "upgrade moved");
            int dropped = t.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(v.center(), v.center()).inflate(6)).size();
            same(t, dropped, 0, "stacks dropped by assembling");
            SoulCoreTarget target = v.core().target();
            t.assertTrue(target != null && !target.isRemoved(), "mobs have nothing to aim at");
            t.assertTrue(target.position().distanceTo(v.center()) < 1.5, "the target is away from the vehicle: " + target.position() + " " + v.center());
            t.succeed();
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 200)
    public static void arrowsOnTheHullHurtTheCore(GameTestHelper t) {
        onVehicle(t, Blocks.OAK_PLANKS, 5, v -> {
            Arrow arrow = new Arrow(t.getLevel(), v.center().x + 4, v.center().y, v.center().z, new ItemStack(Items.ARROW), null);
            arrow.setBaseDamage(5);
            arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
            arrow.shoot(-1, 0, 0, 2, 0);
            t.getLevel().addFreshEntity(arrow);
            // 10 damage on planks: (10 - 1.4) x 0.9
            t.runAfterDelay(20, () -> {
                t.assertTrue(v.core().health() < 95 && v.core().health() > 90, "health after an arrow: " + v.core().health());
                t.succeed();
            });
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 200)
    public static void bulletsOnTheHullHurtTheCore(GameTestHelper t) {
        onVehicle(t, Blocks.OAK_PLANKS, 5, v -> {
            FakePlayer owner = shoot(t, v);
            FakePlayer stranger = shoot(t, v);
            v.core().setOwner(owner.getUUID());
            t.runAfterDelay(10, () -> {
                float health = v.core().health();
                t.assertTrue(health < 100, "the stranger's bullet did nothing");
                v.core().setOwner(stranger.getUUID());
                shootFrom(t, v, stranger);
                t.runAfterDelay(10, () -> {
                    near(t, v.core().health(), health, "health after the owner's own bullet");
                    t.succeed();
                });
            });
        });
    }

    private static FakePlayer shoot(GameTestHelper t, Vehicle v) {
        FakePlayer p = new FakePlayer(t.getLevel(), new GameProfile(UUID.randomUUID(), "shooter"));
        shootFrom(t, v, p);
        return p;
    }

    /** Fires a real rifle bullet at the vehicle from four blocks away. */
    private static void shootFrom(GameTestHelper t, Vehicle v, FakePlayer p) {
        ItemStack rifle = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("scguns", "iron_spear")));
        p.setItemInHand(InteractionHand.MAIN_HAND, rifle);
        p.moveTo(v.center().x + 4, v.center().y - p.getEyeHeight(), v.center().z, 90, 0);
        p.setOldPosAndRot();
        GunItem item = (GunItem) rifle.getItem();
        Gun gun = item.getModifiedGun(rifle);
        ProjectileEntity bullet = ProjectileManager.getInstance().getFactory(BuiltInRegistries.ITEM.getKey(gun.getProjectile().getItem()))
                .create(t.getLevel(), p, rifle, item, gun);
        bullet.setWeapon(rifle);
        t.getLevel().addFreshEntity(bullet);
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 200)
    public static void workingCoreKeepsTheHullWhole(GameTestHelper t) {
        onVehicle(t, Blocks.OAK_PLANKS, 5, v -> {
            t.getLevel().explode(null, v.center().x + 2.5, v.center().y, v.center().z, 3, Level.ExplosionInteraction.TNT);
            same(t, hullBlocks(t, v, Blocks.OAK_PLANKS), 26, "hull blocks after a blast");
            t.assertTrue(v.core().health() < 60, "the core paid for it: " + v.core().health());
            t.getLevel().explode(null, v.center().x + 2.5, v.center().y, v.center().z, 3, Level.ExplosionInteraction.TNT);
            same(t, v.core().isDisabled(), true, "dead after two");
            same(t, hullBlocks(t, v, Blocks.OAK_PLANKS), 26, "hull blocks after the blast that killed it");
            t.getLevel().explode(null, v.center().x + 2.5, v.center().y, v.center().z, 3, Level.ExplosionInteraction.TNT);
            t.assertTrue(hullBlocks(t, v, Blocks.OAK_PLANKS) < 26, "without the shield the hull breaks");
            t.succeed();
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 400)
    public static void zombiesAttackAPoweredVehicle(GameTestHelper t) {
        // Wool is soft enough for a zombie's 3 damage.
        onVehicle(t, Blocks.WHITE_WOOL, 5, v -> {
            Zombie zombie = t.spawn(EntityType.ZOMBIE, new BlockPos(6, FLOOR + 1, 3));
            zombie.setPersistenceRequired();
            zombie.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
            t.succeedWhen(() -> {
                t.assertTrue(zombie.getTarget() == v.core().target(), "the zombie does not attack the vehicle: " + zombie.getTarget());
                t.assertTrue(v.core().health() < 100, "the zombie does not hurt the core");
            });
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 200)
    public static void unpoweredVehicleIsLeftAlone(GameTestHelper t) {
        onVehicle(t, Blocks.OAK_PLANKS, 0, v -> {
            t.assertTrue(v.core().target() == null, "mobs aim at a vehicle without power");
            near(t, v.core().health(), 100, "health");
            t.getLevel().explode(null, v.center().x + 2.5, v.center().y, v.center().z, 3, Level.ExplosionInteraction.TNT);
            t.assertTrue(hullBlocks(t, v, Blocks.OAK_PLANKS) < 26, "without power the hull breaks");
            near(t, v.core().health(), 100, "health after the blast");
            t.succeed();
        });
    }
}
