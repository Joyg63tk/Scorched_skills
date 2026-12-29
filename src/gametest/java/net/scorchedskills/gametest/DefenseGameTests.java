package net.scorchedskills.gametest;

import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.core.AttackTarget;
import net.scorchedskills.core.SoulCoreContent;
import net.scorchedskills.defense.BarrierBlock;
import net.scorchedskills.defense.BarrierBlock.Part;
import net.scorchedskills.defense.BarrierBlockEntity;
import net.scorchedskills.defense.Barriers;
import net.scorchedskills.machine.DeviceBlockEntity.Status;
import net.scorchedskills.defense.DefenseContent;
import net.scorchedskills.defense.InterceptorBlock;
import net.scorchedskills.defense.InterceptorBlockEntity;
import net.scorchedskills.defense.VeilBlockEntity;
import top.ribs.scguns.common.Gun;
import top.ribs.scguns.common.ProjectileManager;
import top.ribs.scguns.entity.projectile.ProjectileEntity;
import top.ribs.scguns.item.GunItem;

import java.util.UUID;
import java.util.function.Consumer;

import static net.scorchedskills.gametest.MachineGameTests.core;
import static net.scorchedskills.gametest.SoulCoreGameTests.near;
import static net.scorchedskills.gametest.SoulCoreGameTests.same;

/** Barrier Projectors, Interceptors and Veil Projectors. The tests on vehicles skip themselves without Sable. */
@GameTestHolder(ScorchedSkills.MODID)
@PrefixGameTestTemplate(false)
public final class DefenseGameTests {
    private static final String TEMPLATE = "igloo/top";
    private static final String NS = "minecraft";

    private static void projector(GameTestHelper t, BlockPos middle) {
        for (int x = -1; x <= 1; x++) t.setBlock(middle.east(x), BarrierBlock.facing(DefenseContent.BARRIER.get().defaultBlockState(), Direction.SOUTH, Direction.Axis.X));
    }

    private static Part part(GameTestHelper t, BlockPos at) {
        return t.getBlockState(at).getValue(BarrierBlock.PART);
    }

    /** A powered projector in the air that faces south, once its wall is up. */
    private static void withBarrier(GameTestHelper t, Consumer<BarrierBlockEntity> test) {
        VehicleGameTests.onSite(t, floor -> {
            BlockPos at = floor.offset(4, 4, 0);
            projector(t, at);
            core(t, at.north(), 20);
            t.startSequence()
                    .thenWaitUntil(() -> t.assertTrue(((BarrierBlockEntity) t.getBlockEntity(at)).isUp(), "the wall is not up"))
                    .thenExecuteAfter(2, () -> test.accept(t.getBlockEntity(at)));
        });
    }

    /** Where it is for the test helper, whose own relativePos turns positions around by half a turn. */
    private static BlockPos relative(GameTestHelper t, BarrierBlockEntity barrier) {
        return barrier.getBlockPos().subtract(t.absolutePos(BlockPos.ZERO));
    }

    private static Vec3 center(BarrierBlockEntity barrier) {
        return Vec3.atCenterOf(barrier.getBlockPos());
    }

    private static Arrow arrow(GameTestHelper t, Vec3 from, Vec3 speed) {
        Arrow arrow = new Arrow(EntityType.ARROW, t.getLevel());
        arrow.setNoGravity(true);
        return launch(t, arrow, from, speed);
    }

    private static <T extends Entity> T launch(GameTestHelper t, T shot, Vec3 from, Vec3 speed) {
        shot.setPos(from);
        shot.setOldPosAndRot();
        shot.setDeltaMovement(speed);
        t.getLevel().addFreshEntity(shot);
        return shot;
    }

    private static FakePlayer shooter(GameTestHelper t, Vec3 eyes, float yaw, String gun) {
        FakePlayer p = new FakePlayer(t.getLevel(), new GameProfile(UUID.randomUUID(), "shooter"));
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("scguns", gun)));
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt(ScorchedGunsCompat.AMMO_TAG, 5));
        p.setItemInHand(InteractionHand.MAIN_HAND, stack);
        p.moveTo(eyes.x, eyes.y - p.getEyeHeight(), eyes.z, yaw, 0);
        p.setOldPosAndRot();
        return p;
    }

    /** What the player's gun fires, without the spread. */
    private static ProjectileEntity fire(GameTestHelper t, FakePlayer p, Vec3 speed) {
        ItemStack stack = p.getMainHandItem();
        GunItem item = (GunItem) stack.getItem();
        Gun gun = item.getModifiedGun(stack);
        ProjectileEntity shot = ProjectileManager.getInstance().getFactory(BuiltInRegistries.ITEM.getKey(gun.getProjectile().getItem())).create(t.getLevel(), p, stack, item, gun);
        shot.setWeapon(stack);
        return launch(t, shot, p.getEyePosition(), speed);
    }

    /**
     * Fires a beam that does damage. Scorched Guns counts the time since a player's last beam damage from their first beam
     * ever, so that one does none. It goes straight up here, from a second body of the same player, which has its own cooldown.
     */
    private static void beam(GameTestHelper t, FakePlayer p, float yaw) {
        FakePlayer first = new FakePlayer(t.getLevel(), p.getGameProfile());
        first.setItemInHand(InteractionHand.MAIN_HAND, p.getMainHandItem().copy());
        first.setPos(p.position());
        ScorchedGunsCompat.shoot(first, yaw, -90);
        try {
            // Real time, not ticks. The laser musket needs 10 milliseconds between hits.
            Thread.sleep(30);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        ScorchedGunsCompat.shoot(p, yaw, 0);
    }

    /** Strong enough to break any wall. */
    private static void breakWall(GameTestHelper t, BarrierBlockEntity barrier) {
        Vec3 c = center(barrier);
        Barriers.Crossing hit = Barriers.between(t.getLevel(), c.add(0, 0, 5), c);
        t.assertTrue(hit != null, "no wall to break");
        hit.absorb(1000);
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 300)
    public static void barrierJoinsAndComesApart(GameTestHelper t) {
        withBarrier(t, barrier -> {
            BlockPos at = relative(t, barrier);
            same(t, part(t, at), Part.MIDDLE, "the middle block");
            same(t, part(t, at.east()), Part.LEFT, "the block on the left, looking out");
            same(t, part(t, at.west()), Part.RIGHT, "the block on the right");
            t.setBlock(at.above(), Blocks.REDSTONE_BLOCK);
            t.startSequence()
                    .thenExecuteAfter(15, () -> {
                        same(t, barrier.status(), Status.STOPPED, "status with a signal");
                        t.setBlock(at.above(), Blocks.AIR);
                    })
                    .thenExecuteAfter(15, () -> {
                        same(t, barrier.status(), Status.WORKING, "status without a signal");
                        t.setBlock(at.east(), Blocks.AIR);
                    })
                    .thenExecuteAfter(25, () -> {
                        same(t, part(t, at), Part.NONE, "the middle block after losing an end");
                        same(t, part(t, at.west()), Part.NONE, "the other end after losing one");
                        t.assertTrue(Barriers.between(t.getLevel(), center(barrier).add(0, 0, 5), center(barrier)) == null, "the wall still stands");
                    })
                    .thenSucceed();
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 300)
    public static void barrierStopsShotsFromInFront(GameTestHelper t) {
        withBarrier(t, barrier -> {
            Vec3 c = center(barrier);
            // 4 blocks up and to the side: past the projector itself, but within the wall.
            Arrow out = arrow(t, c.add(3.5, 3.5, 0), new Vec3(0, 0, 1.5)), beside = arrow(t, c.add(6, 0, 6), new Vec3(0, 0, -1.5));
            FakePlayer behind = shooter(t, c.add(-3, 3, 0), 0, "iron_spear"), before = shooter(t, c.add(-3, 3, 7), 180, "iron_spear");
            ProjectileEntity bulletOut = fire(t, behind, new Vec3(0, 0, 2));
            double[] farthest = {c.z, c.z};
            t.onEachTick(() -> {
                farthest[0] = Math.max(farthest[0], out.getZ());
                farthest[1] = Math.max(farthest[1], bulletOut.getZ());
            });
            t.startSequence()
                    .thenExecuteAfter(8, () -> {
                        t.assertTrue(farthest[0] > c.z + 4, "an arrow from behind did not get out: " + (farthest[0] - c.z));
                        t.assertTrue(farthest[1] > c.z + 4, "a bullet from behind did not get out: " + (farthest[1] - c.z));
                        t.assertTrue(beside.getZ() < c.z, "an arrow past the edge was stopped");
                        near(t, barrier.health(), 100, "health after shots that missed the wall");
                        arrow(t, c.add(3.5, 3.5, 6), new Vec3(0, 0, -1.5));
                    })
                    .thenExecuteAfter(6, () -> {
                        // 1.5 blocks per tick times 2 damage.
                        near(t, barrier.health(), 97, "health after an arrow");
                        ProjectileEntity bullet = fire(t, before, new Vec3(0, 0, -7));
                        t.runAfterDelay(4, () -> {
                            t.assertTrue(bullet.isRemoved(), "the bullet got through");
                            near(t, barrier.health(), 97 - bullet.getDamage(), "health after a bullet");
                            t.succeed();
                        });
                    });
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 700)
    public static void brokenBarrierComesBack(GameTestHelper t) {
        withBarrier(t, barrier -> {
            Vec3 c = center(barrier);
            breakWall(t, barrier);
            same(t, barrier.status(), Status.BROKEN, "status after too much damage");
            Arrow in = arrow(t, c.add(3.5, 3.5, 5), new Vec3(0, 0, -1.5));
            t.startSequence()
                    .thenExecuteAfter(8, () -> t.assertTrue(in.getZ() < c.z, "a broken wall stopped an arrow"))
                    .thenExecuteAfter(180, () -> same(t, barrier.isUp(), false, "up after 9 seconds"))
                    .thenExecuteAfter(20, () -> {
                        same(t, barrier.isUp(), true, "up after 10 seconds");
                        t.assertTrue(barrier.health() >= 25 && barrier.health() <= 32, "health it came back with: " + barrier.health());
                    })
                    .thenExecuteAfter(100, () -> {
                        same(t, barrier.status(), Status.RECHARGING, "status while it recovers");
                        t.assertTrue(barrier.health() >= 45 && barrier.health() <= 60, "health 5 seconds later: " + barrier.health());
                    })
                    .thenSucceed();
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 300)
    public static void barrierShieldsFromBlasts(GameTestHelper t) {
        withBarrier(t, barrier -> {
            BlockPos glass = relative(t, barrier).offset(3, 0, 1);
            t.setBlock(glass, Blocks.GLASS);
            Vec3 c = center(barrier), blast = c.add(3, 0, 3.5);
            t.getLevel().explode(null, blast.x, blast.y, blast.z, 3, Level.ExplosionInteraction.TNT);
            t.assertBlockPresent(Blocks.GLASS, glass);
            t.assertTrue(barrier.health() < 90 && barrier.health() > 40, "health after a blast: " + barrier.health());
            breakWall(t, barrier);
            t.getLevel().explode(null, blast.x, blast.y, blast.z, 3, Level.ExplosionInteraction.TNT);
            t.assertBlockNotPresent(Blocks.GLASS, glass);
            t.succeed();
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 300)
    public static void barrierStopsBeams(GameTestHelper t) {
        withBarrier(t, barrier -> {
            Vec3 c = center(barrier);
            // A husk, since other zombies burn in the sun.
            Zombie zombie = EntityType.HUSK.create(t.getLevel());
            zombie.setNoAi(true);
            zombie.setNoGravity(true);
            launch(t, zombie, c.add(3, 1, 0), Vec3.ZERO);
            FakePlayer p = shooter(t, c.add(3, 2, 7), 180, "laser_musket");
            t.runAfterDelay(2, () -> {
                beam(t, p, 180);
                same(t, zombie.getHealth(), zombie.getMaxHealth(), "health of a zombie behind the wall");
                t.assertTrue(barrier.health() <= 90 && barrier.health() > 60, "the wall after a beam: " + barrier.health());
                breakWall(t, barrier);
                FakePlayer second = shooter(t, c.add(3, 2, 7), 180, "laser_musket");
                beam(t, second, 180);
                t.assertTrue(zombie.getHealth() < zombie.getMaxHealth(), "a beam misses the zombie without a wall");
                t.succeed();
            });
        });
    }

    private static void shipWithBarrier(GameTestHelper t, Consumer<LiftGameTests.Ship> test) {
        LiftGameTests.onVehicle(t, new BlockPos(-1, 0, -1), new BlockPos(1, 1, 1), at -> {
            for (BlockPos p : BlockPos.betweenClosed(at.offset(-1, 0, -1), at.offset(1, 0, 1))) t.setBlock(p, Blocks.OAK_PLANKS);
            projector(t, at.offset(0, 1, 1));
        }, new BlockPos(0, 1, 0), SoulCoreContent.SOUL_CORE.get(), test);
    }

    private static BarrierBlockEntity barrier(GameTestHelper t, LiftGameTests.Ship ship) {
        return (BarrierBlockEntity) t.getLevel().getBlockEntity(ship.origin().offset(0, 1, 1));
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 400)
    public static void barrierProtectsAVehicle(GameTestHelper t) {
        shipWithBarrier(t, ship -> {
            BarrierBlockEntity barrier = barrier(t, ship);
            same(t, barrier.isUp(), true, "the wall on a vehicle is up");
            Vec3 at = ship.world(0, 1, 1), ahead = ship.world(0, 1, 2).subtract(at);
            arrow(t, at.add(ahead.scale(6)), ahead.scale(-1.5));
            t.runAfterDelay(6, () -> {
                near(t, barrier.health(), 97, "the wall after an arrow");
                near(t, ship.core().health(), 100, "the core behind it");
                // While the vehicle falls.
                ship.removeFloor();
                t.runAfterDelay(8, () -> {
                    Vec3 now = ship.world(0, 1, 1), out = ship.world(0, 1, 2).subtract(now);
                    t.assertTrue(now.y < at.y - 0.5, "the vehicle does not fall");
                    float before = barrier.health();
                    arrow(t, now.add(out.scale(5)), out.scale(-1.5));
                    t.runAfterDelay(4, () -> {
                        near(t, barrier.health(), before - 3, "the wall after an arrow while falling");
                        near(t, ship.core().health(), 100, "the core while falling");
                        t.succeed();
                    });
                });
            });
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 400)
    public static void beamsHurtTheCore(GameTestHelper t) {
        shipWithBarrier(t, ship -> {
            // From the back, where there is no wall.
            Vec3 at = ship.world(0, 0, 0);
            beam(t, shooter(t, at.add(0, 0, -5), 0, "laser_musket"), 0);
            t.assertTrue(ship.core().health() < 95, "the core after a beam: " + ship.core().health());
            t.succeed();
        });
    }

    private static void withInterceptor(GameTestHelper t, Consumer<InterceptorBlockEntity> test) {
        VehicleGameTests.onSite(t, floor -> {
            BlockPos at = floor.offset(4, 5, 0);
            t.setBlock(at, DefenseContent.INTERCEPTOR.get());
            core(t, at.below(), 20);
            t.startSequence()
                    .thenWaitUntil(() -> same(t, ((InterceptorBlockEntity) t.getBlockEntity(at)).status(), Status.READY, "status"))
                    .thenExecute(() -> test.accept(t.getBlockEntity(at)));
        });
    }

    /** One that does not speed up, so that it is still on its way after a second. */
    private static LargeFireball fireball(GameTestHelper t, Vec3 from, Vec3 speed) {
        LargeFireball ball = EntityType.FIREBALL.create(t.getLevel());
        ball.accelerationPower = 0;
        return launch(t, ball, from, speed);
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 300)
    public static void interceptorShootsRocketsAndFireballs(GameTestHelper t) {
        withInterceptor(t, interceptor -> {
            Vec3 c = Vec3.atCenterOf(interceptor.getBlockPos());
            LargeFireball away = fireball(t, c.add(0, 2, 4), new Vec3(0, 0, 0.1)), first = fireball(t, c.add(0, 2, 10), new Vec3(0, 0, -0.1)),
                    second = fireball(t, c.add(2, 2, 11), new Vec3(0, 0, -0.1));
            t.startSequence()
                    .thenExecuteAfter(5, () -> {
                        same(t, interceptor.shots(), 1, "shots right away");
                        same(t, first.isRemoved(), true, "the closest one is gone");
                        same(t, second.isRemoved(), false, "the second one is gone before a second passed");
                    })
                    .thenExecuteAfter(30, () -> {
                        same(t, interceptor.shots(), 2, "shots after a second");
                        same(t, second.isRemoved(), true, "the second one is gone");
                        same(t, away.isRemoved(), false, "one that flies away is gone");
                        fire(t, shooter(t, c.add(1, 2, 12), 180, "rocket_rifle"), new Vec3(0, 0, -1));
                    })
                    .thenExecuteAfter(15, () -> {
                        same(t, interceptor.shots(), 3, "shots after a rocket");
                        same(t, interceptor.getBlockState().getValue(InterceptorBlock.LIT), true, "it glows");
                    })
                    .thenSucceed();
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 300)
    public static void interceptorLeavesBulletsAndItsOwner(GameTestHelper t) {
        withInterceptor(t, interceptor -> {
            Vec3 c = Vec3.atCenterOf(interceptor.getBlockPos());
            FakePlayer owner = shooter(t, c.add(1, 2, 12), 180, "rocket_rifle");
            interceptor.setOwner(owner.getUUID());
            fire(t, owner, new Vec3(0, 0, -1));
            fire(t, shooter(t, c.add(-1, 2, 12), 180, "iron_spear"), new Vec3(0, 0, -1));
            arrow(t, c.add(2, 2, 10), new Vec3(0, 0, -1));
            t.runAfterDelay(20, () -> {
                same(t, interceptor.shots(), 0, "shots at bullets, arrows and its owner's rocket");
                t.succeed();
            });
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 600)
    public static void veilHidesAVehicle(GameTestHelper t) {
        LiftGameTests.onVehicle(t, new BlockPos(-1, 0, -1), new BlockPos(1, 1, 1), at -> {
            for (BlockPos p : BlockPos.betweenClosed(at.offset(-1, 0, -1), at.offset(1, 0, 1))) t.setBlock(p, Blocks.OAK_PLANKS);
            t.setBlock(at.offset(1, 1, 0), DefenseContent.VEIL.get());
        }, new BlockPos(0, 1, 0), SoulCoreContent.SOUL_CORE.get(), ship -> {
            VeilBlockEntity veil = (VeilBlockEntity) t.getLevel().getBlockEntity(ship.origin().offset(1, 1, 0));
            same(t, veil.status(), Status.WORKING, "status on a vehicle");
            Zombie zombie = EntityType.ZOMBIE.create(t.getLevel());
            zombie.setPos(ship.world(0, 1, 8));
            FakePlayer aboard = shooter(t, ship.world(-1, 2, 0), 0, "iron_spear"), away = shooter(t, ship.world(8, 2, 0), 0, "iron_spear");
            AttackTarget target = ship.core().target();
            t.assertTrue(target != null, "mobs have nothing to attack");
            double player = aboard.getVisibilityPercent(zombie), vehicle = target.getVisibilityPercent(zombie);
            near(t, player / away.getVisibilityPercent(zombie), 0.25, "how far someone on board is noticed, against someone else");
            VeilBlockEntity.fired(away);
            same(t, veil.status(), Status.WORKING, "status after a shot from elsewhere");
            VeilBlockEntity.fired(aboard);
            same(t, veil.status(), Status.REVEALED, "status after a shot from on board");
            near(t, vehicle / target.getVisibilityPercent(zombie), 0.25, "how far the vehicle is noticed, against without a veil");
            t.startSequence()
                    .thenExecuteAfter(185, () -> same(t, veil.status(), Status.REVEALED, "status after 9 seconds"))
                    .thenExecuteAfter(30, () -> same(t, veil.status(), Status.WORKING, "status after 10 seconds"))
                    .thenSucceed();
        });
    }
}
