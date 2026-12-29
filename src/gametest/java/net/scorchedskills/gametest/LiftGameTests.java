package net.scorchedskills.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.core.CoreShield;
import net.scorchedskills.core.SoulCoreBlockEntity;
import net.scorchedskills.core.SoulCoreContent;
import net.scorchedskills.core.Vehicles;
import net.scorchedskills.lift.KeelBlock;
import net.scorchedskills.lift.KeelBlock.Part;
import net.scorchedskills.lift.KeelBlockEntity;
import net.scorchedskills.lift.LiftBlockEntity;
import net.scorchedskills.lift.LiftBlockEntity.Status;
import net.scorchedskills.lift.LiftContent;
import net.scorchedskills.lift.SkidBlockEntity;
import net.scorchedskills.material.MagitekContent;

import java.util.UUID;
import java.util.function.Consumer;

import static net.scorchedskills.gametest.MachineGameTests.HIGH;
import static net.scorchedskills.gametest.MachineGameTests.core;
import static net.scorchedskills.gametest.SoulCoreGameTests.gems;
import static net.scorchedskills.gametest.SoulCoreGameTests.same;

/** Lift Keels and Hover Skids. Without Sable in run/mods the tests on vehicles pass without checking anything, and say so. */
@GameTestHolder(ScorchedSkills.MODID)
@PrefixGameTestTemplate(false)
public final class LiftGameTests {
    private static final String TEMPLATE = "igloo/top";
    private static final String NS = "minecraft";

    private static void keel(GameTestHelper t, BlockPos middle) {
        for (int z = -1; z <= 1; z++) t.setBlock(middle.south(z), LiftContent.KEEL.get().defaultBlockState().setValue(KeelBlock.FACING, Direction.NORTH));
    }

    private static Part part(GameTestHelper t, BlockPos at) {
        return t.getBlockState(at).getValue(KeelBlock.PART);
    }

    /**
     * Builds something above a floor, turns the box into a vehicle and hands over its core. The box is given from the
     * middle of the floor's top.
     */
    private static void onVehicle(GameTestHelper t, BlockPos from, BlockPos to, Consumer<BlockPos> build, BlockPos coreAt, Block coreBlock, Consumer<Ship> test) {
        if (!ModList.get().isLoaded("sable")) {
            ScorchedSkills.LOGGER.warn("Sable is not installed: vehicle test skipped");
            t.succeed();
            return;
        }
        BlockPos floor = VehicleGameTests.site(t), at = floor.offset(4, 1, 4);
        UUID[] id = new UUID[1];
        t.startSequence()
                .thenWaitUntil(() -> t.assertTrue(t.getLevel().isPositionEntityTicking(t.absolutePos(floor)), "the vehicle's chunk does not tick"))
                .thenExecute(() -> {
                    for (BlockPos p : BlockPos.betweenClosed(floor, floor.offset(8, 0, 8))) t.setBlock(p, Blocks.OBSIDIAN);
                    build.accept(at);
                    t.setBlock(at.offset(coreAt), coreBlock);
                    SoulCoreBlockEntity core = t.getBlockEntity(at.offset(coreAt));
                    core.items().setStackInSlot(SoulCoreBlockEntity.FUEL, gems(20));
                    id[0] = core.coreId();
                })
                .thenExecuteAfter(15, () -> {
                    BlockPos a = t.absolutePos(at.offset(from)), b = t.absolutePos(at.offset(to));
                    var server = t.getLevel().getServer();
                    server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withLevel(t.getLevel()).withPermission(4),
                            "sable assemble area %d %d %d %d %d %d".formatted(a.getX(), a.getY(), a.getZ(), b.getX(), b.getY(), b.getZ()));
                })
                .thenExecuteAfter(40, () -> {
                    SoulCoreBlockEntity core = CoreShield.byId(id[0]);
                    t.assertTrue(core != null && Vehicles.at(t.getLevel(), core.getBlockPos()) != null, "the core is not on a vehicle");
                    test.accept(new Ship(t, floor, core, core.getBlockPos().subtract(coreAt)));
                });
    }

    /** {@code origin} is where the middle of the floor's top went, in the vehicle's own blocks. */
    private record Ship(GameTestHelper t, BlockPos floor, SoulCoreBlockEntity core, BlockPos origin) {
        <T extends LiftBlockEntity> T lift(int x, int y, int z, Class<T> type) {
            var found = t.getLevel().getBlockEntity(origin.offset(x, y, z));
            t.assertTrue(type.isInstance(found), "no " + type.getSimpleName() + " on the vehicle but " + found);
            return type.cast(found);
        }

        Vec3 world(int x, int y, int z) {
            return Vehicles.toWorld(t.getLevel(), Vec3.atCenterOf(origin.offset(x, y, z)));
        }

        double height() {
            return world(0, 0, 0).y;
        }

        /** How much one block of its up is up in the world: 1 when it is level. */
        double level() {
            return world(0, 1, 0).y - height();
        }

        void set(int x, int y, int z, Block block) {
            t.getLevel().setBlockAndUpdate(origin.offset(x, y, z), block.defaultBlockState());
        }

        void removeFloor() {
            for (BlockPos p : BlockPos.betweenClosed(floor, floor.offset(8, 0, 8))) t.setBlock(p, Blocks.AIR);
        }

        void cutPower() {
            core.items().setStackInSlot(SoulCoreBlockEntity.FUEL, ItemStack.EMPTY);
            core.draw(100000, false);
        }
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 100)
    public static void keelsJoinInARow(GameTestHelper t) {
        BlockPos at = new BlockPos(3, HIGH, 3);
        keel(t, at);
        // One of them was placed from the other side.
        t.setBlock(at.north(), LiftContent.KEEL.get().defaultBlockState().setValue(KeelBlock.FACING, Direction.SOUTH));
        t.setBlock(at.east(3), LiftContent.KEEL.get());
        t.startSequence()
                .thenExecuteAfter(25, () -> {
                    same(t, part(t, at), Part.MIDDLE, "the middle block");
                    Direction front = t.getBlockState(at).getValue(KeelBlock.FACING);
                    same(t, part(t, at.relative(front)), Part.FRONT, "the block in front");
                    same(t, part(t, at.relative(front.getOpposite())), Part.BACK, "the block at the back");
                    same(t, ((KeelBlockEntity) t.getBlockEntity(at)).status(), Status.NO_VEHICLE, "status on the ground");
                    same(t, ((KeelBlockEntity) t.getBlockEntity(at.east(3))).status(), Status.INCOMPLETE, "status of a loose block");
                    same(t, core(t, at.north(2), 1) != null, true, "a core");
                })
                .thenExecuteAfter(15, () -> {
                    same(t, t.getBlockState(at.south()).getValue(KeelBlock.LIT), true, "the far end glows with a core at the other");
                    t.setBlock(at.south(), Blocks.AIR);
                })
                .thenExecuteAfter(25, () -> {
                    same(t, part(t, at), Part.NONE, "the middle block after losing an end");
                    same(t, part(t, at.north()), Part.NONE, "the other end after losing one");
                })
                .thenSucceed();
    }

    private static void keelShip(GameTestHelper t, Consumer<Ship> test) {
        onVehicle(t, new BlockPos(-1, 0, -1), new BlockPos(1, 1, 1), at -> {
            keel(t, at);
            for (BlockPos p : BlockPos.betweenClosed(at.offset(-1, 1, -1), at.offset(1, 1, 1))) t.setBlock(p, Blocks.OAK_PLANKS);
        }, new BlockPos(1, 0, 0), SoulCoreContent.SOUL_CORE.get(), test);
    }

    /** With a core on one side, so that the ship is out of balance. */
    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 600)
    public static void keelHoldsRaisesAndLowers(GameTestHelper t) {
        keelShip(t, ship -> {
            KeelBlockEntity keel = ship.lift(0, 0, 0, KeelBlockEntity.class);
            same(t, keel.status(), Status.WORKING, "status on a vehicle");
            t.assertTrue(keel.load() > 5 && keel.load() < 50, "weight of the ship: " + keel.load());
            double[] y = {ship.height(), 0, 0}, peak = {-1000};
            boolean[] watch = new boolean[1];
            Vec3[] start = {ship.world(0, 0, 0)};
            t.onEachTick(() -> {
                if (watch[0]) peak[0] = Math.max(peak[0], ship.height());
            });
            ship.removeFloor();
            t.startSequence()
                    .thenExecuteAfter(60, () -> {
                        t.assertTrue(Math.abs(ship.height() - y[0]) < 0.5, "it moved without a floor by " + (ship.height() - y[0]));
                        t.assertTrue(ship.level() > 0.98, "it leans: " + ship.level());
                        ship.set(0, 0, -2, Blocks.REDSTONE_BLOCK);
                    })
                    .thenExecuteAfter(60, () -> {
                        y[1] = ship.height();
                        t.assertTrue(y[1] - y[0] > 6 && y[1] - y[0] < 14, "climbed in 3 seconds: " + (y[1] - y[0]));
                        ship.set(0, 0, -2, Blocks.AIR);
                        watch[0] = true;
                    })
                    .thenExecuteAfter(40, () -> {
                        y[1] = ship.height();
                        watch[0] = false;
                        t.assertTrue(peak[0] - y[1] < 0.25, "it fell back after climbing by " + (peak[0] - y[1]));
                        ship.set(0, 0, 2, Blocks.REDSTONE_BLOCK);
                    })
                    .thenExecuteAfter(40, () -> {
                        y[2] = ship.height();
                        t.assertTrue(y[1] - y[2] > 4 && y[1] - y[2] < 10, "went down in 2 seconds: " + (y[1] - y[2]));
                        t.assertTrue(ship.level() > 0.98, "it leans after moving: " + ship.level());
                        double drift = ship.world(0, 0, 0).subtract(start[0]).horizontalDistance();
                        t.assertTrue(drift < 0.7, "it drifted sideways by " + drift);
                        ScorchedSkills.LOGGER.info("Lift Keel: fell back {}, drifted {}", peak[0] - y[1], drift);
                        ScorchedSkills.LOGGER.info("Lift Keel: weight {}, held at {}, up to {}, down to {}", keel.load(), y[0], y[1], y[2]);
                    })
                    .thenSucceed();
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 500)
    public static void keelSinksThenFallsWithoutPower(GameTestHelper t) {
        keelShip(t, ship -> {
            KeelBlockEntity keel = ship.lift(0, 0, 0, KeelBlockEntity.class);
            double[] y = new double[2];
            ship.removeFloor();
            t.startSequence()
                    .thenExecuteAfter(60, () -> {
                        ship.cutPower();
                        y[0] = ship.height();
                    })
                    .thenExecuteAfter(60, () -> {
                        same(t, keel.status(), Status.SINKING, "status 3 seconds after the power failed");
                        t.assertTrue(y[0] - ship.height() > 1 && y[0] - ship.height() < 5, "sank in 3 seconds: " + (y[0] - ship.height()));
                    })
                    .thenExecuteAfter(60, () -> {
                        same(t, keel.status(), Status.NO_ARCANA, "status after 6 seconds");
                        y[1] = ship.height();
                    })
                    .thenExecuteAfter(20, () -> t.assertTrue(y[1] - ship.height() > 4, "fell in a second: " + (y[1] - ship.height())))
                    .thenSucceed();
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 400)
    public static void keelCantCarryTooMuch(GameTestHelper t) {
        onVehicle(t, new BlockPos(-3, 0, -3), new BlockPos(3, 7, 3), at -> {
            keel(t, at);
            for (BlockPos p : BlockPos.betweenClosed(at.offset(-3, 1, -3), at.offset(3, 7, 3))) t.setBlock(p, Blocks.OBSIDIAN);
        }, new BlockPos(1, 0, 0), SoulCoreContent.SOUL_CORE.get(), ship -> {
            KeelBlockEntity keel = ship.lift(0, 0, 0, KeelBlockEntity.class);
            t.assertTrue(keel.load() > keel.capacity(), "weight of the ship: " + keel.load());
            same(t, keel.status(), Status.TOO_HEAVY, "status");
            double y = ship.height();
            ship.removeFloor();
            t.runAfterDelay(60, () -> {
                t.assertTrue(y - ship.height() > 1, "it only came down by " + (y - ship.height()));
                t.succeed();
            });
        });
    }

    private static void sled(GameTestHelper t, boolean water, Consumer<Ship> test) {
        onVehicle(t, new BlockPos(-1, 0, -1), new BlockPos(1, 2, 1), at -> {
            if (water) {
                for (BlockPos p : BlockPos.betweenClosed(at.offset(-4, -2, -4), at.offset(4, -2, 4))) t.setBlock(p, Blocks.OBSIDIAN);
                for (BlockPos p : BlockPos.betweenClosed(at.offset(-3, -1, -3), at.offset(3, -1, 3))) t.setBlock(p, Blocks.WATER);
            }
            for (int x = -1; x <= 1; x += 2) for (int z = -1; z <= 1; z += 2) t.setBlock(at.offset(x, 0, z), LiftContent.SKID.get());
            for (BlockPos p : BlockPos.betweenClosed(at.offset(-1, 1, -1), at.offset(1, 1, 1))) t.setBlock(p, MagitekContent.CONDUIT_PLATE.get());
        }, new BlockPos(0, 2, 0), SoulCoreContent.SOUL_CORE.get(), test);
    }

    /** From the underside of its skids to the top of the floor. */
    private static double gap(GameTestHelper t, Ship ship) {
        return ship.height() - 0.5 - t.absolutePos(ship.floor()).getY() - 1;
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 500)
    public static void skidsHoldTheirHeight(GameTestHelper t) {
        sled(t, false, ship -> t.startSequence()
                .thenExecuteAfter(60, () -> {
                    same(t, ship.lift(1, 0, 1, SkidBlockEntity.class).status(), Status.WORKING, "status over ground");
                    t.assertTrue(Math.abs(gap(t, ship) - 2) < 0.3, "hovers without a signal at " + gap(t, ship));
                    t.assertTrue(ship.level() > 0.98, "it leans: " + ship.level());
                    // Each of these touches two skids.
                    ship.set(0, 0, 1, Blocks.REDSTONE_BLOCK);
                    ship.set(0, 0, -1, Blocks.REDSTONE_BLOCK);
                })
                .thenExecuteAfter(80, () -> {
                    t.assertTrue(Math.abs(gap(t, ship) - 4) < 0.3, "hovers with a full signal at " + gap(t, ship));
                    ship.cutPower();
                })
                .thenExecuteAfter(60, () -> {
                    same(t, ship.lift(1, 0, 1, SkidBlockEntity.class).status(), Status.NO_ARCANA, "status without power");
                    t.assertTrue(gap(t, ship) < 0.3, "still in the air without power: " + gap(t, ship));
                })
                .thenSucceed());
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 400)
    public static void skidsRideOnWaterButCantFly(GameTestHelper t) {
        sled(t, true, ship -> t.startSequence()
                .thenExecuteAfter(60, () -> {
                    // The surface is a little below the top of its block.
                    t.assertTrue(Math.abs(gap(t, ship) - 1.9) < 0.35, "hovers over water at " + gap(t, ship));
                    ship.removeFloor();
                    for (BlockPos p : BlockPos.betweenClosed(ship.floor().below(), ship.floor().offset(8, -1, 8))) t.setBlock(p, Blocks.AIR);
                })
                .thenExecuteAfter(40, () -> {
                    same(t, ship.lift(1, 0, 1, SkidBlockEntity.class).status(), Status.NO_GROUND, "status over a drop");
                    t.assertTrue(gap(t, ship) < 0, "it flies: " + gap(t, ship));
                })
                .thenSucceed());
    }
}
