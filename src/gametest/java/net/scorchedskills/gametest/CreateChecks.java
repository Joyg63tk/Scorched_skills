package net.scorchedskills.gametest;

import com.simibubi.create.api.boiler.BoilerHeater;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.fan.processing.AllFanProcessingTypes;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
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
import net.scorchedskills.core.SoulCoreBlockEntity;
import net.scorchedskills.core.SoulCoreContent;
import net.scorchedskills.item.ModItems;
import net.scorchedskills.machine.Extractor;
import net.scorchedskills.machine.MachineContent;

import static net.scorchedskills.gametest.MachineGameTests.HIGH;
import static net.scorchedskills.gametest.MachineGameTests.core;
import static net.scorchedskills.gametest.MachineGameTests.facing;
import static net.scorchedskills.gametest.SoulCoreGameTests.near;
import static net.scorchedskills.gametest.SoulCoreGameTests.same;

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
                float left = core.draw(1000, true);
                t.assertTrue(left > 97.5 && left < 99.5, "Arcana left after two to three seconds: " + left);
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
            t.assertTrue(extractor.output().amount() >= 150 && extractor.output().amount() <= 250, "mB after about four seconds: " + extractor.output().amount());
            t.succeed();
        });
    }

    /** Using an Extractor with a shaft places it, with a wrench turns it, and what it does is sent for goggles. */
    static void extractorLeavesClicksToCreate(GameTestHelper t) {
        BlockPos at = new BlockPos(2, HIGH + 1, 2);
        t.setBlock(at.below(), MachineContent.LEYLINE.get());
        t.setBlock(at, facing(MachineContent.EXTRACTOR.get(), Direction.DOWN));
        var p = new net.neoforged.neoforge.common.util.FakePlayer(t.getLevel(), new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "tester"));
        p.setPos(net.minecraft.world.phys.Vec3.atCenterOf(t.absolutePos(at.above(2))));
        use(t, p, create("shaft"), at, Direction.UP);
        t.assertTrue(t.getBlockState(at.above()).is(create("shaft")), "a shaft can be placed on its back");
        t.runAfterDelay(45, () -> {
            var tag = t.getBlockEntity(at).getUpdateTag(t.getLevel().registryAccess());
            Extractor.Readout sent = Extractor.Readout.load(tag);
            same(t, sent.status(), Extractor.Status.NO_POWER, "the state goggles show");
            t.assertTrue(sent.leyline() > 0 && sent.health() == 100, "leyline and health for goggles: " + sent);
            use(t, p, net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("create", "wrench")), at, Direction.EAST);
            t.assertTrue(t.getBlockState(at).getValue(BlockStateProperties.FACING) != Direction.DOWN, "a wrench turns it");
            t.succeed();
        });
    }

    private static void use(GameTestHelper t, net.minecraft.server.level.ServerPlayer p, net.minecraft.world.level.ItemLike item, BlockPos at, Direction side) {
        var stack = new net.minecraft.world.item.ItemStack(item);
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
        BlockPos pos = t.absolutePos(at);
        var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos).relative(side, 0.5), side, pos, false);
        p.gameMode.useItemOn(p, t.getLevel(), stack, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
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
            same(t, tank.fill(new FluidStack(SoulCoreContent.LIQUID_ARCANA.get(), 1000), FluidAction.EXECUTE), 1000, "mB in the basin");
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
                float before = core.draw(1000, true);
                t.assertTrue(before >= 197 && before <= 199, "Arcana left after two to three seconds: " + before);
                core.items().setStackInSlot(SoulCoreBlockEntity.EFFICIENCY, new ItemStack(SoulCoreContent.SUPERHEAT_UPGRADE.get()));
                t.runAfterDelay(40, () -> {
                    heat(t, at, HeatLevel.SEETHING, 2, "with the upgrade");
                    near(t, core.draw(1000, true), before - 6, "Arcana left after two seconds of superheat");
                    // Half a second of superheat costs 1.5 Arcana.
                    core.draw(core.draw(1000, true) - 1.2f, false);
                    t.runAfterDelay(10, () -> {
                        heat(t, at, HeatLevel.KINDLED, 1, "with too little Arcana to superheat");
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

    static void mixerMeltsGems(GameTestHelper t) {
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
            t.assertTrue(items.insertItem(0, new ItemStack(ModItems.ARCANA_GEM.get()), false).isEmpty(), "the basin takes no gem");
            t.runAfterDelay(200, () -> {
                t.assertTrue(speed(t, basin.above(2)) > 0, "the mixer does not turn");
                same(t, liquid(t, basin), 0, "mB without heat");
                core(t, at.west(), 5);
                t.succeedWhen(() -> same(t, liquid(t, basin), 1000, "mB in the basin"));
            });
        });
    }

    private static int liquid(GameTestHelper t, BlockPos basin) {
        var tank = t.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, t.absolutePos(basin), Direction.UP);
        int mb = 0;
        for (int i = 0; i < tank.getTanks(); i++) if (tank.getFluidInTank(i).is(SoulCoreContent.LIQUID_ARCANA.get())) mb += tank.getFluidInTank(i).getAmount();
        return mb;
    }
}
