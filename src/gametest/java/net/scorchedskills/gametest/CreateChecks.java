package net.scorchedskills.gametest;

import com.simibubi.create.api.boiler.BoilerHeater;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.fan.processing.AllFanProcessingTypes;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.api.equipment.goggles.IProxyHoveringInformation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.scorchedskills.compat.create.ArcanaCombusterBlock;
import net.scorchedskills.compat.create.ArcanaDynoBlock;
import net.scorchedskills.compat.create.CreateContent;
import net.scorchedskills.compat.create.KineticExtractorBlockEntity;
import net.scorchedskills.core.CoreState;
import net.scorchedskills.core.SoulCoreBlockEntity;
import net.scorchedskills.core.SoulCoreContent;
import net.scorchedskills.defense.BarrierBlock;
import net.scorchedskills.defense.DefenseContent;
import net.scorchedskills.lift.KeelBlock;
import net.scorchedskills.lift.LiftContent;
import net.scorchedskills.item.ModItems;
import net.scorchedskills.machine.ArcanaPipeBlock;
import net.scorchedskills.machine.Extractor;
import net.scorchedskills.material.MagitekContent;
import net.scorchedskills.machine.MachineContent;
import net.scorchedskills.weapon.LanceBlock;
import net.scorchedskills.weapon.LanceBlockEntity;
import net.scorchedskills.weapon.MortarBlock;
import net.scorchedskills.weapon.RepeaterBlock;
import net.scorchedskills.weapon.WeaponContent;

import java.util.ArrayList;
import java.util.List;

import static net.scorchedskills.gametest.MachineGameTests.HIGH;
import static net.scorchedskills.gametest.MachineGameTests.core;
import static net.scorchedskills.gametest.MachineGameTests.facing;
import static net.scorchedskills.gametest.SoulCoreGameTests.near;
import static net.scorchedskills.gametest.SoulCoreGameTests.player;
import static net.scorchedskills.gametest.SoulCoreGameTests.same;
import static net.scorchedskills.gametest.SoulCoreGameTests.use;

/** The checks of CreateGameTests. Only loaded with Create installed. */
final class CreateChecks {
    private CreateChecks() {}

    private static Block create(String name) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("create", name));
    }

    private static BlockState shaft(Direction.Axis axis) {
        return create("shaft").defaultBlockState().setValue(BlockStateProperties.AXIS, axis);
    }

    private static float speed(GameTestHelper t, BlockPos at) {
        return Math.abs(((KineticBlockEntity) t.getBlockEntity(at)).getSpeed());
    }

    static void dynoTurnsShafts(GameTestHelper t) {
        BlockPos dyno = new BlockPos(2, HIGH, 2);
        t.setBlock(dyno, facing(CreateContent.ARCANA_DYNO.get(), Direction.EAST));
        t.setBlock(dyno.east(), shaft(Direction.Axis.X));
        t.runAfterDelay(20, () -> {
            near(t, speed(t, dyno.east()), 0, "shaft without power");
            t.setBlock(dyno.west(), MachineContent.ARCANA_PIPE.get());
            SoulCoreBlockEntity core = core(t, dyno.west(2), 1);
            t.runAfterDelay(60, () -> {
                near(t, speed(t, dyno.east()), 64, "shaft with power");
                same(t, t.getBlockState(dyno).getValue(ArcanaDynoBlock.LIT), true, "the Dyno glows");
                KineticBlockEntity entity = (KineticBlockEntity) t.getBlockEntity(dyno);
                near(t, entity.calculateAddedStressCapacity() * 64, 2048, "stress capacity");
                float left = core.draw(10000, true);
                t.assertTrue(left > 975 && left < 995, "Source left after two to three seconds: " + left);
                t.setBlock(dyno.above(), Blocks.REDSTONE_BLOCK);
                t.runAfterDelay(15, () -> {
                    near(t, speed(t, dyno.east()), 0, "shaft with a redstone signal");
                    t.setBlock(dyno.above(), Blocks.AIR);
                    t.runAfterDelay(15, () -> {
                        near(t, speed(t, dyno.east()), 64, "shaft after the signal");
                        t.succeed();
                    });
                });
            });
        });
    }

    /** Four in a line: the first three from the front join, and share one shaft and one pipe. */
    static void dynosJoinIntoTurbines(GameTestHelper t) {
        BlockPos front = new BlockPos(5, HIGH, 2), shaft = front.east();
        t.setBlock(shaft, shaft(Direction.Axis.X));
        for (int i = 0; i < 4; i++) t.setBlock(front.west(i), facing(CreateContent.ARCANA_DYNO.get(), Direction.EAST));
        // Next to the middle one only.
        SoulCoreBlockEntity core = core(t, front.west().above(), 2);
        t.runAfterDelay(80, () -> {
            parts(t, front, ArcanaDynoBlock.Part.FRONT, ArcanaDynoBlock.Part.MIDDLE, ArcanaDynoBlock.Part.BACK, ArcanaDynoBlock.Part.SINGLE);
            near(t, speed(t, shaft), 64, "the shaft of a turbine");
            near(t, capacity(t, shaft), 3 * 2048, "its stress capacity");
            for (int i = 0; i < 3; i++) same(t, t.getBlockState(front.west(i)).getValue(ArcanaDynoBlock.LIT), true, "Dyno " + i + " glows");
            same(t, t.getBlockState(front.west(3)).getValue(ArcanaDynoBlock.LIT), false, "the fourth glows");
            near(t, core.load(), 15, "Source per second it takes");
            // A signal at the back stops all three.
            t.setBlock(front.west(2).below(), Blocks.REDSTONE_BLOCK);
            t.runAfterDelay(25, () -> {
                near(t, speed(t, shaft), 0, "the shaft with a redstone signal");
                t.setBlock(front.west(2).below(), Blocks.AIR);
                t.setBlock(front.west(2), Blocks.AIR);
                t.runAfterDelay(40, () -> {
                    parts(t, front, ArcanaDynoBlock.Part.FRONT, ArcanaDynoBlock.Part.BACK);
                    near(t, speed(t, shaft), 64, "the shaft of two");
                    near(t, capacity(t, shaft), 2 * 2048, "the stress capacity of two");
                    t.setBlock(front, Blocks.AIR);
                    t.runAfterDelay(25, () -> {
                        parts(t, front.west(), ArcanaDynoBlock.Part.SINGLE);
                        near(t, speed(t, shaft), 0, "the shaft without a Dyno");
                        near(t, speed(t, front.west()), 64, "the Dyno that is left");
                        t.succeed();
                    });
                });
            });
        });
    }

    private static void parts(GameTestHelper t, BlockPos front, ArcanaDynoBlock.Part... parts) {
        for (int i = 0; i < parts.length; i++) same(t, t.getBlockState(front.west(i)).getValue(ArcanaDynoBlock.PART), parts[i], "place of Dyno " + i);
    }

    private static float capacity(GameTestHelper t, BlockPos at) {
        return ((KineticBlockEntity) t.getBlockEntity(at)).getOrCreateNetwork().calculateCapacity();
    }

    static void rotationDrivesTheExtractor(GameTestHelper t) {
        BlockPos at = new BlockPos(2, HIGH + 1, 2);
        t.setBlock(at.below(), MachineContent.LEYLINE.get());
        t.setBlock(at, facing(MachineContent.EXTRACTOR.get(), Direction.DOWN));
        t.setBlock(at.above(), shaft(Direction.Axis.Y));
        t.setBlock(at.above(2), facing(CreateContent.ARCANA_DYNO.get(), Direction.DOWN));
        core(t, at.above(3), 1);
        Extractor extractor = ((Extractor.Holder) t.getBlockEntity(at)).extractor();
        t.runAfterDelay(100, () -> {
            near(t, speed(t, at), 64, "speed of the extractor");
            same(t, extractor.status(), Extractor.Status.WORKING, "the extractor");
            same(t, t.getBlockState(at).getValue(Extractor.LIT), true, "it glows");
            t.assertTrue(extractor.output().amount() >= 150 && extractor.output().amount() <= 250, "mB after about four seconds: " + extractor.output().amount());
            t.succeed();
        });
    }

    private static ItemStack item(String name) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("create", name)));
    }

    private static int goggleLines(GameTestHelper t, BlockPos at) {
        List<Component> lines = new ArrayList<>();
        ((IHaveGoggleInformation) t.getBlockEntity(at)).addToGoggleTooltip(lines, false);
        return lines.size();
    }

    /** Using an Extractor with a shaft places it, with a wrench turns it, and what it does is sent for goggles. */
    static void extractorLeavesClicksToCreate(GameTestHelper t) {
        BlockPos at = new BlockPos(2, HIGH + 1, 2);
        t.setBlock(at.below(), MachineContent.LEYLINE.get());
        t.setBlock(at, facing(MachineContent.EXTRACTOR.get(), Direction.DOWN));
        ServerPlayer p = player(t);
        p.setPos(t.absoluteVec(Vec3.atCenterOf(at.above(3))));
        use(t, p, item("shaft"), at, Direction.UP);
        same(t, t.getBlockState(at.above()).is(create("shaft")), true, "a shaft placed on its back");
        t.runAfterDelay(45, () -> {
            Extractor.Readout sent = Extractor.Readout.load(t.getBlockEntity(at).getUpdateTag(t.getLevel().registryAccess()));
            same(t, sent, new Extractor.Readout(Extractor.Status.NO_POWER, 0, MachineGameTests.FULL, 100), "what goggles show");
            // Create's lines above these need a client.
            same(t, ((KineticExtractorBlockEntity) t.getBlockEntity(at)).describe().size(), 4, "lines on goggles");
            use(t, p, item("wrench"), at, Direction.EAST);
            t.assertTrue(t.getBlockState(at).getValue(BlockStateProperties.FACING) != Direction.DOWN, "a wrench turns it");
            p.discard();
            t.succeed();
        });
    }

    static void gogglesAndWrenchesWorkOnMachines(GameTestHelper t) {
        BlockPos at = new BlockPos(2, HIGH, 2);
        SoulCoreBlockEntity core = core(t, at, 3);
        BlockPos collector = at.east(2), compass = at.south(2);
        t.setBlock(collector, MachineContent.SOUL_COLLECTOR.get());
        t.setBlock(compass, MachineContent.LEYLINE_COMPASS.get());
        BlockPos keel = at.north(3), skid = at.west(3);
        t.setBlock(keel, LiftContent.KEEL.get());
        t.setBlock(skid, LiftContent.SKID.get());
        BlockPos barrier = at.offset(-3, 0, -3), interceptor = at.offset(3, 0, 3), veil = at.offset(3, 0, -3);
        t.setBlock(barrier, DefenseContent.BARRIER.get());
        t.setBlock(interceptor, DefenseContent.INTERCEPTOR.get());
        t.setBlock(veil, DefenseContent.VEIL.get());
        BlockPos station = at.offset(0, 0, 4), repeater = at.offset(-3, 0, 3), lance = at.offset(4, 0, 0), mortar = at.offset(-4, 0, -1);
        t.setBlock(station, WeaponContent.FIRE_CONTROL.get());
        t.setBlock(repeater, WeaponContent.REPEATER.get());
        t.setBlock(lance, WeaponContent.LANCE.get());
        t.setBlock(mortar, WeaponContent.MORTAR.get());
        core.damage(20);
        ServerPlayer p = player(t);
        p.setPos(t.absoluteVec(Vec3.atCenterOf(at.above(3))));
        t.runAfterDelay(25, () -> {
            same(t, goggleLines(t, at), 5, "lines for the core");
            same(t, goggleLines(t, collector), 1, "lines for the collector");
            same(t, goggleLines(t, compass), 1, "lines for the compass");
            same(t, goggleLines(t, keel), 1, "lines for a loose keel block");
            same(t, goggleLines(t, skid), 2, "lines for a skid on the ground");
            for (BlockPos pos : List.of(barrier, interceptor, veil, repeater, lance, mortar)) same(t, goggleLines(t, pos), 1, "lines for " + t.getBlockState(pos));
            same(t, goggleLines(t, station), 2, "lines for a Fire Control");
            use(t, p, item("shaft"), at, Direction.UP);
            same(t, t.getBlockState(at.above()).is(create("shaft")), true, "a shaft placed on the core");
            p.setShiftKeyDown(true);
            use(t, p, item("wrench"), at, Direction.EAST);
            same(t, t.getBlockState(at).isAir(), true, "a sneaking player picks the core up with a wrench");
            ItemStack kept = p.getInventory().items.stream().filter(s -> s.is(SoulCoreContent.SOUL_CORE.get().asItem())).findFirst().orElse(ItemStack.EMPTY);
            CoreState state = kept.get(SoulCoreContent.CORE_STATE.get());
            t.assertTrue(state != null, "the core in the inventory keeps its state");
            near(t, state.health(), 80, "its health");
            p.discard();
            t.succeed();
        });
    }

    /** A quarter around the side that was clicked. Loose blocks of larger machines too. */
    static void wrenchesTurnMachines(GameTestHelper t) {
        BlockPos keel = new BlockPos(0, HIGH, 1), interceptor = keel.east(3), repeater = keel.east(6), station = keel.south(3), barrier = station.east(3), lance = station.east(6);
        t.setBlock(keel, LiftContent.KEEL.get());
        t.setBlock(interceptor, DefenseContent.INTERCEPTOR.get());
        t.setBlock(repeater, WeaponContent.REPEATER.get());
        t.setBlock(station, WeaponContent.FIRE_CONTROL.get());
        t.setBlock(barrier, BarrierBlock.facing(DefenseContent.BARRIER.get().defaultBlockState(), Direction.NORTH, Direction.Axis.X));
        t.setBlock(lance, WeaponContent.LANCE.get());
        ServerPlayer p = player(t);
        p.setPos(t.absoluteVec(Vec3.atCenterOf(keel.offset(3, 3, 1))));
        ItemStack wrench = item("wrench");
        for (BlockPos pos : List.of(keel, repeater, station, lance)) use(t, p, wrench, pos, Direction.UP);
        same(t, t.getBlockState(keel).getValue(BlockStateProperties.HORIZONTAL_FACING), Direction.EAST, "the keel's front");
        same(t, t.getBlockState(repeater).getValue(RepeaterBlock.FRONT), Direction.EAST, "the repeater's front, clicked from above");
        same(t, t.getBlockState(repeater).getValue(BlockStateProperties.FACING), Direction.UP, "the repeater's mount, clicked from above");
        same(t, t.getBlockState(station).getValue(BlockStateProperties.HORIZONTAL_FACING), Direction.EAST, "where the seat faces");
        same(t, t.getBlockState(lance).getValue(BlockStateProperties.FACING), Direction.EAST, "where a loose lance block points");
        for (BlockPos pos : List.of(interceptor, repeater, barrier)) use(t, p, wrench, pos, Direction.EAST);
        same(t, t.getBlockState(interceptor).getValue(BlockStateProperties.FACING).getAxis(), Direction.Axis.Z, "how the interceptor lies");
        same(t, t.getBlockState(repeater).getValue(BlockStateProperties.FACING).getAxis(), Direction.Axis.Z, "how the repeater lies");
        BlockState wall = t.getBlockState(barrier);
        t.assertTrue(wall.getValue(BarrierBlock.FACING).getAxis().isVertical() && wall.getValue(BarrierBlock.ROW) == Direction.Axis.X, "the loose barrier block became " + wall);
        // A repeater on a wall has nothing to turn when it is clicked from the front.
        BlockState before = t.getBlockState(repeater);
        use(t, p, wrench, repeater, before.getValue(BlockStateProperties.FACING));
        same(t, t.getBlockState(repeater), before, "the repeater, clicked from the front");
        p.setShiftKeyDown(true);
        use(t, p, wrench, keel, Direction.UP);
        same(t, t.getBlockState(keel).isAir(), true, "a sneaking player picks the keel up");
        p.discard();
        t.succeed();
    }

    /** Machines of several blocks turn as one and stay joined. A keel, which can't, lets the block go. */
    static void wrenchesTurnJoinedMachines(GameTestHelper t) {
        BlockPos lance = new BlockPos(0, HIGH, 0), barrier = new BlockPos(1, HIGH, 3), mortar = new BlockPos(1, HIGH, 6), keel = new BlockPos(4, HIGH, 6);
        for (int i = 0; i < LanceBlockEntity.LENGTH; i++) t.setBlock(lance.east(i), WeaponContent.LANCE.get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        for (int i = 0; i < 3; i++) {
            t.setBlock(barrier.east(i), BarrierBlock.facing(DefenseContent.BARRIER.get().defaultBlockState(), Direction.NORTH, Direction.Axis.X));
            t.setBlock(keel.east(i), LiftContent.KEEL.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        }
        for (BlockPos pos : BlockPos.betweenClosed(mortar, mortar.offset(1, 0, 1))) t.setBlock(pos, WeaponContent.MORTAR.get());
        ServerPlayer p = player(t);
        p.setPos(t.absoluteVec(Vec3.atCenterOf(barrier.offset(1, 3, 1))));
        t.runAfterDelay(25, () -> {
            whole(t, lance, barrier, mortar, "before");
            same(t, t.getBlockState(keel.east()).getValue(KeelBlock.PART), KeelBlock.Part.MIDDLE, "the middle of the keel");
            ItemStack wrench = item("wrench");
            use(t, p, wrench, lance.east(3), Direction.UP);
            use(t, p, wrench, barrier.east(2), Direction.UP);
            use(t, p, wrench, mortar.south(), Direction.UP);
            use(t, p, wrench, keel.east(), Direction.UP);
        });
        t.runAfterDelay(50, () -> {
            whole(t, lance, barrier, mortar, "after");
            for (int i = 0; i < LanceBlockEntity.LENGTH; i++) same(t, t.getBlockState(lance.east(i)).getValue(BlockStateProperties.FACING), Direction.WEST, "where the lance points");
            for (int i = 0; i < 3; i++) t.assertTrue(t.getBlockState(barrier.east(i)).getValue(BarrierBlock.FACING).getAxis().isVertical(), "the wall is " + t.getBlockState(barrier.east(i)));
            for (BlockPos pos : BlockPos.betweenClosed(mortar, mortar.offset(1, 0, 1))) same(t, t.getBlockState(pos).getValue(BlockStateProperties.HORIZONTAL_FACING), Direction.EAST, "where the mortar points");
            for (int i = 0; i < 3; i++) same(t, t.getBlockState(keel.east(i)).getValue(KeelBlock.PART), KeelBlock.Part.NONE, "a part of the split keel");
            use(t, p, item("wrench"), keel.east(), Direction.UP);
        });
        t.runAfterDelay(75, () -> {
            for (int i = 0; i < 3; i++) t.assertTrue(t.getBlockState(keel.east(i)).getValue(KeelBlock.PART) != KeelBlock.Part.NONE, "turned back, the keel joins again");
            p.discard();
            t.succeed();
        });
    }

    private static void whole(GameTestHelper t, BlockPos lance, BlockPos barrier, BlockPos mortar, String when) {
        for (int i = 0; i < LanceBlockEntity.LENGTH; i++) t.assertTrue(t.getBlockState(lance.east(i)).getValue(LanceBlock.PART) != LanceBlock.Part.NONE, "the lance is whole " + when);
        for (int i = 0; i < 3; i++) t.assertTrue(t.getBlockState(barrier.east(i)).getValue(BarrierBlock.PART) != BarrierBlock.Part.NONE, "the barrier is whole " + when);
        for (BlockPos pos : BlockPos.betweenClosed(mortar, mortar.offset(1, 0, 1))) t.assertTrue(t.getBlockState(pos).getValue(MortarBlock.PART) != MortarBlock.Part.NONE, "the mortar is whole " + when);
    }

    /** From every block of a machine, not only the one that knows. */
    static void gogglesReadFuelMachines(GameTestHelper t) {
        BlockPos refiner = new BlockPos(2, HIGH, 7), refinery = new BlockPos(3, HIGH, 3), part = refinery.offset(1, 3, 1);
        FuelGameTests.refiner(t, refiner);
        FuelGameTests.refinery(t, refinery);
        t.runAfterDelay(15, () -> {
            for (BlockPos at : List.of(refiner.above(), part)) {
                BlockState state = t.getBlockState(at);
                t.assertTrue(state.getBlock() instanceof IProxyHoveringInformation, "goggles find nothing at " + state);
                BlockPos source = ((IProxyHoveringInformation) state.getBlock()).getInformationSource(t.getLevel(), t.absolutePos(at), state);
                same(t, source, t.absolutePos(at == part ? refinery : refiner), "where goggles look");
            }
            same(t, goggleLines(t, refiner), 2, "lines for the Refiner");
            same(t, goggleLines(t, refinery), 3, "lines for the Refinery");
            ServerPlayer p = player(t);
            p.setPos(t.absoluteVec(Vec3.atCenterOf(refiner.above(3))));
            p.setShiftKeyDown(true);
            use(t, p, item("wrench"), refiner.above(), Direction.NORTH);
            same(t, t.getBlockState(refiner).isAir() && t.getBlockState(refiner.above()).isAir(), true, "a wrench picks up both halves");
            p.discard();
            t.succeed();
        });
    }

    /** A casing on a pipe keeps its connections and closes the other sides, and a wrench takes it off again. */
    static void casingsGoOnPipes(GameTestHelper t) {
        BlockPos dyno = new BlockPos(2, HIGH, 2), pipe = dyno.west();
        t.setBlock(dyno, facing(CreateContent.ARCANA_DYNO.get(), Direction.EAST));
        t.setBlock(pipe, MachineContent.ARCANA_PIPE.get());
        core(t, pipe.west(), 5);
        ServerPlayer p = player(t);
        p.setPos(t.absoluteVec(Vec3.atCenterOf(pipe.above(3))));
        t.startSequence()
                .thenExecuteAfter(15, () -> {
                    same(t, t.getBlockState(dyno).getValue(ArcanaDynoBlock.LIT), true, "the Dyno runs on a pipe");
                    use(t, p, item("copper_casing"), pipe, Direction.UP);
                    BlockState state = t.getBlockState(pipe);
                    same(t, state.is(CreateContent.ENCASED_ARCANA_PIPE.get()), true, "a casing encases the pipe");
                    same(t, state.getValue(ArcanaPipeBlock.WEST) && state.getValue(ArcanaPipeBlock.EAST) && !state.getValue(ArcanaPipeBlock.UP), true, "it keeps its connections");
                    same(t, t.getBlockState(pipe.above()).isAir(), true, "no casing was placed next to it");
                    t.setBlock(pipe.above(), MachineContent.ARCANA_PIPE.get());
                })
                .thenExecuteAfter(25, () -> {
                    same(t, t.getBlockState(dyno).getValue(ArcanaDynoBlock.LIT), true, "the Dyno runs on an encased pipe");
                    same(t, t.getBlockState(pipe).getValue(ArcanaPipeBlock.LIT), true, "the encased pipe glows");
                    same(t, t.getBlockState(pipe.above()).getValue(ArcanaPipeBlock.DOWN), false, "a pipe does not connect to a closed side");
                    same(t, t.getBlockState(pipe.above()).getValue(ArcanaPipeBlock.LIT), false, "and gets no power from it");
                    List<ItemStack> drops = Block.getDrops(t.getBlockState(pipe), t.getLevel(), t.absolutePos(pipe), null);
                    same(t, drops.size() == 1 && drops.getFirst().is(MachineContent.ARCANA_PIPE_ITEM.get()), true, "it drops a pipe: " + drops);
                    use(t, p, item("wrench"), pipe, Direction.SOUTH);
                    same(t, t.getBlockState(pipe).is(MachineContent.ARCANA_PIPE.get()), true, "a wrench takes the casing off");
                    same(t, t.getBlockState(pipe).getValue(ArcanaPipeBlock.UP), true, "then it connects to the pipe above");
                })
                .thenExecuteAfter(5, () -> {
                    same(t, t.getBlockState(pipe.above()).getValue(ArcanaPipeBlock.LIT), true, "which now has power");
                    use(t, p, new ItemStack(MagitekContent.SOUL_IRON_CASING.get()), pipe, Direction.SOUTH);
                    same(t, t.getBlockState(pipe).is(CreateContent.SOUL_IRON_ENCASED_ARCANA_PIPE.get()), true, "a Soul Iron Casing goes on it too");
                    p.discard();
                })
                .thenSucceed();
    }

    static void pressMakesGems(GameTestHelper t) {
        BlockPos basin = new BlockPos(2, HIGH, 2);
        t.setBlock(basin.below(), Blocks.STONE);
        t.setBlock(basin, create("basin"));
        t.setBlock(basin.above(2), create("mechanical_press").defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
        t.setBlock(basin.above(2).west(), facing(CreateContent.ARCANA_DYNO.get(), Direction.EAST));
        core(t, basin.above(2).west(2), 5);
        // The press may take its shaft along the other axis.
        BlockPos press = basin.above(2);
        t.setBlock(press.north(), facing(CreateContent.ARCANA_DYNO.get(), Direction.SOUTH));
        core(t, press.north(2), 5);
        t.runAfterDelay(20, () -> {
            var tank = t.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, t.absolutePos(basin), Direction.UP);
            same(t, tank.fill(new FluidStack(SoulCoreContent.LIQUID_SOURCE.get(), 1000), FluidAction.EXECUTE), 1000, "mB in the basin");
            t.succeedWhen(() -> {
                var items = t.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, t.absolutePos(basin), Direction.UP);
                int gems = 0;
                for (int i = 0; i < items.getSlots(); i++) if (items.getStackInSlot(i).is(ModItems.ARCANA_GEM.get())) gems += items.getStackInSlot(i).getCount();
                same(t, gems, 1, "gems in the basin");
            });
        });
    }

    private static void heat(GameTestHelper t, BlockPos combuster, HeatLevel heat, int boiler, String when) {
        BlockState state = t.getBlockState(combuster);
        BlockPos pos = t.absolutePos(combuster);
        same(t, state.getValue(ArcanaCombusterBlock.HEAT), heat, "heat " + when);
        same(t, (int) BoilerHeater.findHeat(t.getLevel(), pos, state), boiler, "boiler heat " + when);
        same(t, BasinBlockEntity.getHeatLevelOf(state), heat, "basin heat " + when);
        same(t, AllFanProcessingTypes.BLASTING.isValidAt(t.getLevel(), pos), heat != HeatLevel.NONE, "a fan blasts " + when);
    }

    static void combusterHeats(GameTestHelper t) {
        BlockPos at = new BlockPos(2, HIGH, 2);
        t.setBlock(at, CreateContent.ARCANA_COMBUSTER.get());
        t.setBlock(at.west(), MachineContent.ARCANA_PIPE.get());
        // Its top takes no power, so this core does not count.
        core(t, at.above(), 5);
        t.runAfterDelay(25, () -> {
            heat(t, at, HeatLevel.NONE, -1, "without power");
            t.setBlock(at.above(), Blocks.AIR);
            SoulCoreBlockEntity core = core(t, at.west(2), 2);
            t.runAfterDelay(60, () -> {
                heat(t, at, HeatLevel.KINDLED, 1, "with power");
                float before = core.draw(10000, true);
                t.assertTrue(before >= 1970 && before <= 1990, "Source left after two to three seconds: " + before);
                core.items().setStackInSlot(SoulCoreBlockEntity.EFFICIENCY, new ItemStack(SoulCoreContent.SUPERHEAT_UPGRADE.get()));
                t.runAfterDelay(40, () -> {
                    heat(t, at, HeatLevel.SEETHING, 2, "with the upgrade");
                    near(t, core.draw(10000, true), before - 60, "Source left after two seconds of superheat");
                    // Half a second of superheat costs 15 Source.
                    core.draw(core.draw(10000, true) - 12, false);
                    t.runAfterDelay(10, () -> {
                        heat(t, at, HeatLevel.KINDLED, 1, "with too little Source to superheat");
                        core.items().setStackInSlot(SoulCoreBlockEntity.FUEL, SoulCoreGameTests.gems(2));
                        t.setBlock(at.south(), Blocks.REDSTONE_BLOCK);
                        t.runAfterDelay(11, () -> {
                            heat(t, at, HeatLevel.NONE, -1, "with a redstone signal");
                            t.succeed();
                        });
                    });
                });
            });
        });
    }

    static void combusterRunsASteamEngine(GameTestHelper t) {
        BlockPos at = new BlockPos(2, HIGH, 2);
        t.setBlock(at, CreateContent.ARCANA_COMBUSTER.get());
        for (int i = 1; i <= 4; i++) t.setBlock(at.above(i), create("fluid_tank"));
        BlockPos shaft = at.above(2).east(3);
        t.setBlock(shaft, shaft(Direction.Axis.Z));
        // The tanks join up first.
        t.runAfterDelay(20, () -> {
            t.setBlock(at.above(2).east(), create("steam_engine").defaultBlockState()
                    .setValue(BlockStateProperties.ATTACH_FACE, AttachFace.WALL).setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
            core(t, at.west(), 5);
        });
        t.onEachTick(() -> {
            if (t.getTick() < 30) return;
            var tank = t.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, t.absolutePos(at.above()), Direction.WEST);
            if (tank != null) tank.fill(new FluidStack(Fluids.WATER, 20), FluidAction.EXECUTE);
        });
        t.startSequence()
                .thenWaitUntil(() -> {
                    same(t, ((FluidTankBlockEntity) t.getBlockEntity(at.above())).boiler.activeHeat, 1, "boiler heat");
                    t.assertTrue(speed(t, shaft) > 0, "the engine does not turn");
                })
                // Without Arcana the boiler notices by itself.
                .thenExecute(() -> t.setBlock(at.west(), Blocks.AIR))
                .thenWaitUntil(() -> {
                    same(t, ((FluidTankBlockEntity) t.getBlockEntity(at.above())).boiler.activeHeat, 0, "boiler heat without power");
                    near(t, speed(t, shaft), 0, "shaft without power");
                })
                .thenSucceed();
    }

    /** Nine under one boiler look like one bed, one next to them under another tank does not belong to it, and each still burns on its own. */
    static void combustersJoinUnderABoiler(GameTestHelper t) {
        BlockPos at = new BlockPos(2, HIGH, 2), other = at.east(2);
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-1, 0, -1), at.offset(1, 0, 1))) {
            t.setBlock(p, CreateContent.ARCANA_COMBUSTER.get());
            t.setBlock(p.above(), create("fluid_tank"));
        }
        t.setBlock(other, CreateContent.ARCANA_COMBUSTER.get());
        core(t, other.east(), 5);
        t.runAfterDelay(40, () -> {
            for (BlockPos p : BlockPos.betweenClosed(at.offset(-1, 0, -1), at.offset(1, 0, 1))) {
                BlockState state = t.getBlockState(p);
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    BlockPos next = p.relative(side);
                    boolean inside = Math.abs(next.getX() - at.getX()) <= 1 && Math.abs(next.getZ() - at.getZ()) <= 1;
                    same(t, state.getValue(ArcanaCombusterBlock.JOINED.get(side)), inside, "joined to the " + side + " at " + p.subtract(at));
                    for (Rotation r : Rotation.values()) same(t, state.rotate(r).getValue(ArcanaCombusterBlock.JOINED.get(r.rotate(side))), inside, "joined after " + r);
                }
                same(t, state.getValue(ArcanaCombusterBlock.HEAT), HeatLevel.NONE, "heat without power of its own");
            }
            same(t, t.getBlockState(other).getValue(ArcanaCombusterBlock.JOINED.get(Direction.WEST)), false, "one without a boiler joined");
            same(t, t.getBlockState(other).getValue(ArcanaCombusterBlock.HEAT), HeatLevel.KINDLED, "heat of the one with power");
            t.setBlock(at.north(), Blocks.AIR);
            t.runAfterDelay(15, () -> {
                same(t, t.getBlockState(at).getValue(ArcanaCombusterBlock.JOINED.get(Direction.NORTH)), false, "joined to a gap");
                same(t, t.getBlockState(at).getValue(ArcanaCombusterBlock.JOINED.get(Direction.SOUTH)), true, "joined to the one that is left");
                t.succeed();
            });
        });
    }

    static void mixerMeltsGems(GameTestHelper t) {
        mixerMelts(t, new ItemStack(ModItems.ARCANA_GEM.get()), false, 1000);
    }

    static void superheatedMixerMeltsCrystals(GameTestHelper t) {
        mixerMelts(t, new ItemStack(MachineContent.CRYSTALLIZED_ARCANA_ITEM.get()), true, 9000);
    }

    /** With superheat, it first checks that plain heat is not enough. */
    private static void mixerMelts(GameTestHelper t, ItemStack stack, boolean superheat, int mb) {
        BlockPos at = new BlockPos(2, HIGH, 2);
        t.setBlock(at, CreateContent.ARCANA_COMBUSTER.get());
        BlockPos basin = at.above();
        t.setBlock(basin, create("basin"));
        t.setBlock(basin.above(2), create("mechanical_mixer"));
        BlockPos cog = basin.above(2).west();
        t.setBlock(cog, create("cogwheel").defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Y));
        t.setBlock(cog.above(), facing(CreateContent.ARCANA_DYNO.get(), Direction.DOWN));
        core(t, cog.above(2), 5);
        t.runAfterDelay(20, () -> {
            var items = t.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, t.absolutePos(basin), Direction.UP);
            t.assertTrue(items.insertItem(0, stack, false).isEmpty(), "the basin takes no " + stack);
            t.runAfterDelay(200, () -> {
                t.assertTrue(speed(t, basin.above(2)) > 0, "the mixer does not turn");
                same(t, liquid(t, basin), 0, "mB without heat");
                SoulCoreBlockEntity core = core(t, at.west(), 5);
                if (!superheat) {
                    t.succeedWhen(() -> same(t, liquid(t, basin), mb, "mB in the basin"));
                    return;
                }
                t.runAfterDelay(200, () -> {
                    same(t, liquid(t, basin), 0, "mB with plain heat");
                    core.items().setStackInSlot(SoulCoreBlockEntity.EFFICIENCY, new ItemStack(SoulCoreContent.SUPERHEAT_UPGRADE.get()));
                    t.succeedWhen(() -> same(t, liquid(t, basin), mb, "mB in the basin"));
                });
            });
        });
    }

    private static int liquid(GameTestHelper t, BlockPos basin) {
        var tank = t.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, t.absolutePos(basin), Direction.UP);
        int mb = 0;
        for (int i = 0; i < tank.getTanks(); i++) if (tank.getFluidInTank(i).is(SoulCoreContent.LIQUID_SOURCE.get())) mb += tank.getFluidInTank(i).getAmount();
        return mb;
    }

    /** A rig is as heavy as four Extractors, so one Dyno only just turns it, and goggles read it off its frame. */
    static void rotationDrivesARig(GameTestHelper t) {
        VehicleGameTests.onSite(t, floor -> turnRig(t, floor.offset(2, 3, 2)));
    }

    private static void turnRig(GameTestHelper t, BlockPos at) {
        t.setBlock(at.below(2), MachineContent.LEYLINE.get());
        Extractor rig = MachineGameTests.rig(t, at, Direction.DOWN);
        // It is turning when its frame joins, as when a player builds one around a running Extractor.
        t.setBlock(at.above(), shaft(Direction.Axis.Y));
        t.setBlock(at.above(2), facing(CreateContent.ARCANA_DYNO.get(), Direction.DOWN));
        core(t, at.above(3), 1);
        t.runAfterDelay(100, () -> {
            KineticExtractorBlockEntity entity = (KineticExtractorBlockEntity) t.getBlockEntity(at);
            same(t, rig.isRig(), true, "a rig");
            near(t, speed(t, at), 64, "its speed");
            near(t, entity.calculateStressApplied() * 64, 2048, "its stress");
            near(t, entity.getOrCreateNetwork().calculateStress(), 2048, "stress of everything on the shaft");
            same(t, rig.status(), Extractor.Status.WORKING, "the rig");
            t.assertTrue(rig.output().amount() >= 600 && rig.output().amount() <= 1000, "mB after about four seconds: " + rig.output().amount());
            same(t, entity.describe().size(), 5, "lines on goggles");
            BlockPos corner = t.absolutePos(at.offset(1, 1, 1));
            BlockState part = t.getLevel().getBlockState(corner);
            same(t, ((IProxyHoveringInformation) part.getBlock()).getInformationSource(t.getLevel(), corner, part), t.absolutePos(at), "what goggles read at a corner");
            t.setBlock(at.offset(1, 1, 1), Blocks.AIR);
            t.runAfterDelay(15, () -> {
                near(t, entity.getOrCreateNetwork().calculateStress(), 512, "stress once it came apart");
                t.succeed();
            });
        });
    }
}
