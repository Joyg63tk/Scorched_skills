package net.scorchedskills.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.SkillsConfig;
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

    /** Reaches as many blocks to the north of the middle as to the south. */
    private static void keel(GameTestHelper t, BlockPos middle, int ends) {
        for (int z = -ends; z <= ends; z++) t.setBlock(middle.south(z), LiftContent.KEEL.get().defaultBlockState().setValue(KeelBlock.FACING, Direction.NORTH));
    }

    private static Part part(GameTestHelper t, BlockPos at) {
        return t.getBlockState(at).getValue(KeelBlock.PART);
    }

    /**
     * Builds something above a floor, turns the box into a vehicle and hands over its core. The box is given from the
     * middle of the floor's top.
     */
    static void onVehicle(GameTestHelper t, BlockPos from, BlockPos to, Consumer<BlockPos> build, BlockPos coreAt, Block coreBlock, Consumer<Ship> test) {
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
    record Ship(GameTestHelper t, BlockPos floor, SoulCoreBlockEntity core, BlockPos origin) {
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
            core.draw(1000000, false);
        }
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 200)
    public static void keelsJoinInARow(GameTestHelper t) {
        BlockPos at = new BlockPos(3, HIGH, 3);
        keel(t, at, 1);
        // One of them was placed from the other side.
        t.setBlock(at.north(), LiftContent.KEEL.get().defaultBlockState().setValue(KeelBlock.FACING, Direction.SOUTH));
        t.setBlock(at.east(3), LiftContent.KEEL.get());
        t.startSequence()
                .thenExecuteAfter(25, () -> {
                    same(t, part(t, at), Part.MIDDLE, "the middle block");
                    Direction front = t.getBlockState(at).getValue(KeelBlock.FACING);
                    same(t, part(t, at.relative(front)), Part.FRONT, "the block in front");
                    same(t, part(t, at.relative(front.getOpposite())), Part.BACK, "the block at the back");
                    KeelBlockEntity keel = t.getBlockEntity(at.relative(front));
                    same(t, keel.status(), Status.NO_VEHICLE, "status on the ground");
                    same(t, keel.length(), 3, "blocks in the row");
                    same(t, ((KeelBlockEntity) t.getBlockEntity(at.east(3))).status(), Status.INCOMPLETE, "status of a loose block");
                    same(t, core(t, at.north(2), 1) != null, true, "a core");
                    t.setBlock(at.south(2), LiftContent.KEEL.get());
                    t.setBlock(at.south(3), LiftContent.KEEL.get());
                })
                .thenExecuteAfter(25, () -> {
                    int[] parts = new int[Part.values().length];
                    KeelBlockEntity front = null;
                    for (int z = -1; z <= 3; z++) {
                        parts[part(t, at.south(z)).ordinal()]++;
                        if (part(t, at.south(z)) == Part.FRONT) front = t.getBlockEntity(at.south(z));
                    }
                    t.assertTrue(parts[Part.FRONT.ordinal()] == 1 && parts[Part.MIDDLE.ordinal()] == 3 && parts[Part.BACK.ordinal()] == 1, "five in a row are not one keel");
                    same(t, front.length(), 5, "blocks in the longer row");
                    same(t, Math.round(front.capacity()), 500, "weight five blocks carry");
                    same(t, t.getBlockState(at.south(3)).getValue(KeelBlock.LIT), true, "the far end glows with a core at the other");
                    t.setBlock(at.south(), Blocks.AIR);
                })
                .thenExecuteAfter(25, () -> {
                    for (int z : new int[]{-1, 0, 2, 3}) same(t, part(t, at.south(z)), Part.NONE, "a block of a row of two");
                })
                .thenSucceed();
    }

    /** One with a core on one side, so that it is out of balance. */
    private static void keelShip(GameTestHelper t, int ends, Consumer<Ship> test) {
        onVehicle(t, new BlockPos(-1, 0, -ends), new BlockPos(1, 1, ends), at -> {
            keel(t, at, ends);
            for (BlockPos p : BlockPos.betweenClosed(at.offset(-1, 1, -ends), at.offset(1, 1, ends))) t.setBlock(p, Blocks.OAK_PLANKS);
        }, new BlockPos(1, 0, 0), SoulCoreContent.SOUL_CORE.get(), test);
    }

    /** The block of a keel along z that does the work. */
    private static KeelBlockEntity front(Ship ship, int x, int ends) {
        KeelBlockEntity keel = ship.lift(x, 0, -ends, KeelBlockEntity.class);
        return keel.getBlockState().getValue(KeelBlock.PART) == Part.FRONT ? keel : ship.lift(x, 0, ends, KeelBlockEntity.class);
    }

    /** Puts a signal of this strength at a block. A target only drops a signal it is placed with, not one it is given later. */
    private static void signal(Ship ship, int x, int y, int z, int strength) {
        ship.set(x, y, z, Blocks.TARGET);
        ship.t().getLevel().setBlockAndUpdate(ship.origin().offset(x, y, z), Blocks.TARGET.defaultBlockState().setValue(BlockStateProperties.POWER, strength));
    }

    private static double reach(int blocks, int signal) {
        return blocks * SkillsConfig.KEEL_HEIGHT.get() * signal / 15;
    }

    private static void near(GameTestHelper t, double actual, double expected, double by, String what) {
        t.assertTrue(Math.abs(actual - expected) < by, what + ": " + actual + " instead of " + expected);
    }

    /** The stronger the signal, the higher it goes. */
    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 900)
    public static void keelGoesToTheHeightOfItsSignal(GameTestHelper t) {
        keelShip(t, 3, ship -> {
            KeelBlockEntity keel = front(ship, 0, 3);
            int sea = KeelBlockEntity.seaLevel(t.getLevel());
            same(t, keel.status(), Status.NO_SIGNAL, "status without a signal");
            near(t, keel.highest(), sea + reach(7, 15), 0.01, "highest");
            double start = ship.height();
            // The lowest signal that lifts it off the floor by more than a block.
            int low = 1;
            while (sea + reach(7, low) < start + 1) low++;
            t.assertTrue(low < 14, "the test's floor is too high for the keel: " + start);
            int first = low;
            Vec3 at = ship.world(0, 0, 0);
            signal(ship, 0, 0, -4, first);
            t.startSequence()
                    .thenExecuteAfter(20, () -> {
                        same(t, keel.status(), Status.WORKING, "status with a signal");
                        ship.removeFloor();
                    })
                    .thenExecuteAfter(160, () -> {
                        near(t, ship.height(), sea + reach(7, first), 0.4, "height with signal " + first);
                        t.assertTrue(ship.level() > 0.98, "it leans: " + ship.level());
                        // At the middle of the row this time.
                        ship.set(0, 0, -4, Blocks.AIR);
                        signal(ship, -1, 0, 0, 15);
                    })
                    .thenExecuteAfter(240, () -> {
                        near(t, ship.height(), sea + reach(7, 15), 0.4, "height with a full signal");
                        signal(ship, -1, 0, 0, first - 1);
                    })
                    .thenExecuteAfter(260, () -> {
                        near(t, ship.height(), sea + reach(7, first - 1), 0.4, "height with a weaker signal");
                        t.assertTrue(ship.level() > 0.98, "it leans after moving: " + ship.level());
                        double drift = ship.world(0, 0, 0).subtract(at).horizontalDistance();
                        t.assertTrue(drift < 1, "it drifted sideways by " + drift);
                        ScorchedSkills.LOGGER.info("Lift Keel: weight {}, signal {} to 15 to {}, drifted {}", keel.load(), first, first - 1, drift);
                    })
                    .thenSucceed();
        });
    }

    /** Two rows of three, one on each side, reach as high as one row of six and carry as much. */
    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 900)
    public static void keelRowsAddUp(GameTestHelper t) {
        onVehicle(t, new BlockPos(-2, 0, -1), new BlockPos(2, 1, 1), at -> {
            keel(t, at.west(2), 1);
            keel(t, at.east(2), 1);
            for (BlockPos p : BlockPos.betweenClosed(at.offset(-2, 1, -1), at.offset(2, 1, 1))) t.setBlock(p, MagitekContent.CONDUIT_PLATE.get());
        }, new BlockPos(0, 0, 0), SoulCoreContent.SOUL_CORE.get(), ship -> {
            KeelBlockEntity left = front(ship, -2, 1), right = front(ship, 2, 1);
            int sea = KeelBlockEntity.seaLevel(t.getLevel());
            float all = left.load();
            signal(ship, -1, 0, 0, 15);
            signal(ship, 1, 0, 0, 15);
            t.startSequence()
                    .thenExecuteAfter(30, () -> {
                        same(t, left.status(), Status.WORKING, "status of the left row");
                        same(t, right.status(), Status.WORKING, "status of the right row");
                        near(t, left.highest(), sea + reach(6, 15), 0.01, "highest with two rows");
                        near(t, left.target(), sea + reach(6, 15), 0.01, "height with two full signals");
                        // Without a signal it counted itself as the only one. The two signals weigh something too.
                        near(t, left.load(), all / 2, 2, "weight on one of two rows");
                        near(t, left.load(), right.load(), 0.01, "weight on each row");
                        ship.removeFloor();
                    })
                    .thenExecuteAfter(260, () -> {
                        near(t, ship.height(), sea + reach(6, 15), 0.4, "height of the ship on two rows");
                        t.assertTrue(ship.level() > 0.98, "it leans: " + ship.level());
                        signal(ship, 1, 0, 0, 5);
                    })
                    .thenExecuteAfter(30, () -> near(t, left.target(), sea + reach(3, 15) + reach(3, 5), 0.01, "height with one weaker signal"))
                    .thenSucceed();
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 100)
    public static void eachKeelBlockCostsMore(GameTestHelper t) {
        keelShip(t, 1, ship -> {
            KeelBlockEntity small = front(ship, 0, 1);
            near(t, small.costPerSecond(3), Math.min(small.load(), small.capacity()) / SkillsConfig.KEEL_WEIGHT_PER_SOURCE.get(), 0.001, "cost of three blocks");
            near(t, small.costPerSecond(6), 2 * small.costPerSecond(3), 0.001, "cost of six blocks");
            t.succeed();
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 600)
    public static void keelSinksThenFallsWithoutPower(GameTestHelper t) {
        sinks(t, Ship::cutPower, Status.SINKING, Status.NO_ARCANA);
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 600)
    public static void keelSinksThenFallsWithoutSignal(GameTestHelper t) {
        sinks(t, ship -> ship.set(0, 0, -4, Blocks.AIR), Status.NO_SIGNAL, Status.NO_SIGNAL);
    }

    private static void sinks(GameTestHelper t, Consumer<Ship> stop, Status sinking, Status falling) {
        keelShip(t, 3, ship -> {
            KeelBlockEntity keel = front(ship, 0, 3);
            double[] y = new double[2];
            signal(ship, 0, 0, -4, 15);
            t.startSequence()
                    .thenExecuteAfter(20, ship::removeFloor)
                    .thenExecuteAfter(200, () -> {
                        stop.accept(ship);
                        y[0] = ship.height();
                    })
                    .thenExecuteAfter(60, () -> {
                        same(t, keel.status(), sinking, "status 3 seconds later");
                        t.assertTrue(y[0] - ship.height() > 1 && y[0] - ship.height() < 5, "sank in 3 seconds: " + (y[0] - ship.height()));
                    })
                    .thenExecuteAfter(60, () -> {
                        same(t, keel.status(), falling, "status after 6 seconds");
                        y[1] = ship.height();
                    })
                    .thenExecuteAfter(20, () -> t.assertTrue(y[1] - ship.height() > 4, "fell in a second: " + (y[1] - ship.height())))
                    .thenSucceed();
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 400)
    public static void keelCantCarryTooMuch(GameTestHelper t) {
        onVehicle(t, new BlockPos(-3, 0, -3), new BlockPos(3, 15, 3), at -> {
            keel(t, at, 3);
            for (BlockPos p : BlockPos.betweenClosed(at.offset(-3, 1, -3), at.offset(3, 15, 3))) t.setBlock(p, Blocks.OBSIDIAN);
        }, new BlockPos(1, 0, 0), SoulCoreContent.SOUL_CORE_MARK_3.get(), ship -> {
            KeelBlockEntity keel = front(ship, 0, 3);
            t.assertTrue(keel.load() > keel.capacity(), "weight of the ship: " + keel.load());
            signal(ship, 0, 0, -4, 15);
            double y = ship.height();
            t.runAfterDelay(20, () -> {
                same(t, keel.status(), Status.TOO_HEAVY, "status");
                t.assertTrue(keel.target() > y, "it would not rise anyway");
                ship.removeFloor();
            });
            t.runAfterDelay(80, () -> {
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
