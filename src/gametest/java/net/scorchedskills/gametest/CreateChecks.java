package net.scorchedskills.gametest;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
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
}
