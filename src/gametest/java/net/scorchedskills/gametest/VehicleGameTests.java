package net.scorchedskills.gametest;

import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.level.ChunkPos;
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
import net.scorchedskills.core.AttackTarget;
import net.scorchedskills.core.Vehicles;
import net.scorchedskills.gadget.ClockworkSentry;
import net.scorchedskills.machine.Extractor;
import net.scorchedskills.machine.LeylineCompassBlockEntity;
import net.scorchedskills.machine.Leylines;
import net.scorchedskills.machine.MachineContent;
import net.scorchedskills.skill.SkillNode;
import net.scorchedskills.skill.SkillTrees;
import top.ribs.scguns.common.Gun;
import top.ribs.scguns.common.ProjectileManager;
import top.ribs.scguns.entity.projectile.ProjectileEntity;
import top.ribs.scguns.item.GunItem;

import java.util.Random;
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
    /** Where this run's vehicles go, in chunks. The world is kept, with the vehicles of earlier runs in it. */
    private static final int SITES_X = new Random().nextInt(-1000, 1000), SITES_Z = new Random().nextInt(-1000, 1000);
    private static int sites;

    /** {@code floor} is the corner of the floor it stands on, for the test helper. */
    private record Vehicle(SoulCoreBlockEntity core, UUID id, Vec3 center, BlockPos floor) {}

    /**
     * A corner for a floor in the air, a new one for each test. Tests run up to 15 million blocks from the center of
     * the world, where Sable's physics is too imprecise and vehicles fall through the floor, so these are close to it.
     */
    private static BlockPos site(GameTestHelper t) {
        BlockPos corner = new BlockPos(16 * SITES_X + 64 * sites++ + 4, -20, 16 * SITES_Z + 4);
        ChunkPos chunk = new ChunkPos(corner);
        // A chunk only ticks once the ones around it are there.
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) t.getLevel().getChunk(chunk.x + x, chunk.z + z);
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) t.getLevel().setChunkForced(chunk.x + x, chunk.z + z, true);
        return corner.subtract(t.absolutePos(BlockPos.ZERO));
    }

    private static void onVehicle(GameTestHelper t, Block hull, int fuel, Consumer<Vehicle> test) {
        if (!ModList.get().isLoaded("sable")) {
            ScorchedSkills.LOGGER.warn("Sable is not installed: vehicle test skipped");
            t.succeed();
            return;
        }
        // Sable puts away vehicles in chunks that do not tick yet.
        onSite(t, floor -> build(t, floor, hull, fuel, test));
    }

    /** Far from all other tests, so that a frenzy does not reach their mobs either. */
    static void onSite(GameTestHelper t, Consumer<BlockPos> test) {
        BlockPos floor = site(t);
        t.startSequence()
                .thenWaitUntil(() -> t.assertTrue(t.getLevel().isPositionEntityTicking(t.absolutePos(floor)), "the test's chunk does not tick"))
                .thenExecute(() -> test.accept(floor));
    }

    private static void build(GameTestHelper t, BlockPos floor, Block hull, int fuel, Consumer<Vehicle> test) {
        BlockPos at = floor.offset(3, 2, 3);
        for (BlockPos p : BlockPos.betweenClosed(floor, floor.offset(7, 0, 7))) t.setBlock(p, Blocks.OBSIDIAN);
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-1, -1, -1), at.offset(1, 1, 1))) t.setBlock(p, hull);
        t.setBlock(at, SoulCoreContent.SOUL_CORE.get());
        SoulCoreBlockEntity core = t.getBlockEntity(at);
        core.items().setStackInSlot(SoulCoreBlockEntity.FUEL, gems(fuel));
        core.items().setStackInSlot(SoulCoreBlockEntity.FIRST_UPGRADE, new ItemStack(SoulCoreContent.CAPACITY_UPGRADE.get()));
        UUID id = core.coreId();
        BlockPos a = t.absolutePos(at.offset(-1, -1, -1)), b = t.absolutePos(at.offset(1, 1, 1));
        var server = t.getLevel().getServer();
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withLevel(t.getLevel()).withPermission(4),
                "sable assemble area %d %d %d %d %d %d".formatted(a.getX(), a.getY(), a.getZ(), b.getX(), b.getY(), b.getZ()));
        t.runAfterDelay(45, () -> {
            SoulCoreBlockEntity moved = CoreShield.byId(id);
            t.assertTrue(moved != null, "the core is gone after assembly");
            UUID vehicle = Vehicles.at(t.getLevel(), moved.getBlockPos());
            t.assertTrue(vehicle != null, "the core is not on a vehicle");
            test.accept(new Vehicle(moved, vehicle, Vehicles.toWorld(t.getLevel(), Vec3.atCenterOf(moved.getBlockPos())), floor));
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
            AttackTarget target = v.core().target();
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
    public static void sentryRidesOnTheVehicle(GameTestHelper t) {
        onVehicle(t, Blocks.IRON_BLOCK, 5, v -> {
            FakePlayer p = new FakePlayer(t.getLevel(), new GameProfile(UUID.randomUUID(), "engineer"));
            p.moveTo(v.center().x + 1, v.center().y + 1.6, v.center().z, 0, 90);
            p.setOldPosAndRot();
            SkillNode talent = SkillTrees.SERVER.get(ScorchedSkills.id("engineering")).node("clockwork_sentry");
            ClockworkSentry.setUp(p, talent.effects().get(0), 1);
            var found = t.getLevel().getEntitiesOfClass(ClockworkSentry.class, new AABB(v.center(), v.center()).inflate(4));
            same(t, found.size(), 1, "sentries on the vehicle");
            ClockworkSentry sentry = found.get(0);
            Vec3 before = sentry.position().subtract(v.center());
            near(t, Math.round(before.y * 10) / 10.0, 1.5, "height on the hull");
            // The vehicle falls, and the sentry has to go along.
            for (BlockPos pos : BlockPos.betweenClosed(v.floor(), v.floor().offset(7, 0, 7))) t.setBlock(pos, Blocks.AIR);
            t.runAfterDelay(15, () -> {
                Vec3 center = Vehicles.toWorld(t.getLevel(), Vec3.atCenterOf(v.core().getBlockPos()));
                t.assertTrue(center.y < v.center().y - 1, "the vehicle did not fall");
                t.assertTrue(!sentry.isRemoved(), "the sentry is gone");
                double apart = sentry.position().subtract(center).distanceTo(before);
                t.assertTrue(apart < 1.5, "the sentry is " + apart + " blocks from its place");
                t.succeed();
            });
        });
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
            Zombie zombie = t.spawn(EntityType.ZOMBIE, v.floor().offset(6, 1, 3));
            zombie.setPersistenceRequired();
            zombie.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
            t.succeedWhen(() -> {
                t.assertTrue(zombie.getTarget() == v.core().target(), "the zombie does not attack the vehicle: " + zombie.getTarget());
                t.assertTrue(v.core().health() < 100, "the zombie does not hurt the core");
            });
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 400)
    public static void extractionVehicleTapsALeyline(GameTestHelper t) {
        onVehicle(t, Blocks.WHITE_WOOL, 5, v -> {
            // The drill sits under the core and looks down through the bottom of the vehicle, at the floor.
            BlockPos drill = v.core().getBlockPos().below();
            t.getLevel().setBlockAndUpdate(drill, MachineGameTests.facing(MachineContent.EXTRACTOR.get(), Direction.DOWN));
            BlockPos below = BlockPos.containing(v.center().x, t.absolutePos(v.floor()).getY(), v.center().z);
            for (BlockPos p : BlockPos.betweenClosed(below.offset(-1, 0, -1), below.offset(1, 0, 1))) {
                t.getLevel().setBlockAndUpdate(p, MachineContent.LEYLINE.get().defaultBlockState());
            }
            Extractor extractor = ((Extractor.Holder) t.getLevel().getBlockEntity(drill)).extractor();
            t.runAfterDelay(80, () -> {
                same(t, extractor.status(), Extractor.Status.WORKING, "the extractor on the vehicle");
                t.assertTrue(Leylines.left(t.getLevel(), below) < MachineGameTests.FULL, "the leyline is still full");
                t.assertTrue(v.core().tank().getFluidAmount() > 0, "the core got no liquid Arcana");
                // Monsters that go for the extractor hit the core that shields it.
                Zombie zombie = t.spawn(EntityType.ZOMBIE, v.floor().offset(6, 1, 3));
                float extractorHealth = extractor.health();
                float before = v.core().health();
                t.assertTrue(extractor.target() != null && zombie.doHurtTarget(extractor.target()), "the blow did nothing");
                t.assertTrue(v.core().health() < before, "the core did not take the blow");
                near(t, extractor.health(), extractorHealth, "health of the extractor");
                zombie.discard();
                t.succeed();
            });
        });
    }

    /** Assembled as a whole, with a core on its back, it stays a rig and works. */
    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 400)
    public static void rigsWorkOnVehicles(GameTestHelper t) {
        if (!ModList.get().isLoaded("sable")) {
            ScorchedSkills.LOGGER.warn("Sable is not installed: vehicle test skipped");
            t.succeed();
            return;
        }
        BlockPos floor = site(t), at = floor.offset(3, 2, 3);
        UUID[] id = new UUID[1];
        t.startSequence()
                .thenWaitUntil(() -> t.assertTrue(t.getLevel().isPositionEntityTicking(t.absolutePos(floor)), "the vehicle's chunk does not tick"))
                .thenExecute(() -> {
                    for (BlockPos p : BlockPos.betweenClosed(floor, floor.offset(7, 0, 7))) t.setBlock(p, Blocks.OBSIDIAN);
                    for (BlockPos p : BlockPos.betweenClosed(at.offset(-1, -2, -1), at.offset(1, -2, 1))) t.setBlock(p, MachineContent.LEYLINE.get());
                    MachineGameTests.rig(t, at, Direction.DOWN);
                    id[0] = MachineGameTests.core(t, at.above(), 5).coreId();
                })
                .thenIdle(25)
                .thenExecute(() -> {
                    t.assertTrue(t.getBlockState(at).getValue(Extractor.FORMED), "no rig before assembly");
                    BlockPos a = t.absolutePos(at.offset(-1, -1, -1)), b = t.absolutePos(at.offset(1, 1, 1));
                    var server = t.getLevel().getServer();
                    server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withLevel(t.getLevel()).withPermission(4),
                            "sable assemble area %d %d %d %d %d %d".formatted(a.getX(), a.getY(), a.getZ(), b.getX(), b.getY(), b.getZ()));
                })
                .thenIdle(60)
                .thenExecute(() -> {
                    SoulCoreBlockEntity core = CoreShield.byId(id[0]);
                    t.assertTrue(core != null && Vehicles.at(t.getLevel(), core.getBlockPos()) != null, "the core is not on a vehicle");
                    BlockPos middle = core.getBlockPos().below();
                    Extractor rig = Extractor.at(t.getLevel(), middle);
                    t.assertTrue(rig != null && rig.isRig(), "not a rig on the vehicle: " + t.getLevel().getBlockState(middle));
                    int parts = 0;
                    for (BlockPos p : BlockPos.betweenClosed(middle.offset(-1, -1, -1), middle.offset(1, 1, 1))) if (t.getLevel().getBlockState(p).is(MachineContent.RIG_PART)) parts++;
                    same(t, parts, 24, "parts on the vehicle");
                    same(t, rig.status(), Extractor.Status.WORKING, "the rig on the vehicle");
                    Vec3 center = Vehicles.toWorld(t.getLevel(), Vec3.atCenterOf(middle));
                    same(t, t.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(center, center).inflate(6)).size(), 0, "stacks dropped by assembling");
                })
                .thenSucceed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 200)
    public static void compassWorksOnAVehicle(GameTestHelper t) {
        onVehicle(t, Blocks.OAK_PLANKS, 5, v -> {
            BlockPos at = v.core().getBlockPos().above(2);
            t.getLevel().setBlockAndUpdate(at, MachineContent.LEYLINE_COMPASS.get().defaultBlockState());
            BlockPos leyline = BlockPos.containing(v.center()).offset(12, -2, 0);
            t.getLevel().setBlockAndUpdate(leyline, MachineContent.LEYLINE.get().defaultBlockState());
            t.runAfterDelay(30, () -> {
                same(t, ((LeylineCompassBlockEntity) t.getLevel().getBlockEntity(at)).target(), leyline, "target");
                int signal = t.getLevel().getSignal(at, Direction.WEST);
                t.assertTrue(signal >= 12, "signal on the side toward it: " + signal);
                t.getLevel().setBlockAndUpdate(leyline, Blocks.AIR.defaultBlockState());
                t.succeed();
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
