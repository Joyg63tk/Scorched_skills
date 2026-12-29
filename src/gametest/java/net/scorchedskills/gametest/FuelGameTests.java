package net.scorchedskills.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.core.CoreShield;
import net.scorchedskills.core.SoulCoreBlockEntity;
import net.scorchedskills.core.SoulCoreContent;
import net.scorchedskills.fuel.FuelContent;
import net.scorchedskills.fuel.FuelMachineBlockEntity.Status;
import net.scorchedskills.fuel.RefinerBlock;
import net.scorchedskills.fuel.RefinerBlockEntity;
import net.scorchedskills.fuel.RefineryBlock;
import net.scorchedskills.fuel.RefineryBlockEntity;
import net.scorchedskills.fuel.RefineryPartBlock;
import net.scorchedskills.fuel.RefineryShape;
import net.scorchedskills.machine.MachineContent;
import net.scorchedskills.material.MagitekContent;

import java.util.List;
import java.util.UUID;

import static net.scorchedskills.gametest.MachineGameTests.HIGH;
import static net.scorchedskills.gametest.MachineGameTests.core;
import static net.scorchedskills.gametest.SoulCoreGameTests.gems;
import static net.scorchedskills.gametest.SoulCoreGameTests.player;
import static net.scorchedskills.gametest.SoulCoreGameTests.same;
import static net.scorchedskills.gametest.SoulCoreGameTests.use;

/** Arcanojet: the Arcana Refiner, the Arcanojet Refinery and, if it is in run/mods, Create Propulsion's thrusters. */
@GameTestHolder(ScorchedSkills.MODID)
@PrefixGameTestTemplate(false)
public final class FuelGameTests {
    private static final String TEMPLATE = "igloo/top";
    private static final String NS = "minecraft";

    static RefinerBlockEntity refiner(GameTestHelper t, BlockPos at) {
        BlockState state = FuelContent.REFINER.get().defaultBlockState();
        t.setBlock(at, state);
        t.setBlock(at.above(), state.setValue(RefinerBlock.HALF, DoubleBlockHalf.UPPER));
        return t.getBlockEntity(at);
    }

    /** Puts a Refinery and the blocks around it in the world, as a player would. */
    static RefineryBlockEntity refinery(GameTestHelper t, BlockPos middle) {
        t.setBlock(middle, FuelContent.REFINERY.get());
        RefineryShape.forEach(middle, (pos, part) -> t.setBlock(pos, RefineryPartBlock.original(part)));
        return t.getBlockEntity(middle);
    }

    private static IFluidHandler tank(GameTestHelper t, BlockPos at, Direction side) {
        IFluidHandler tank = t.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, t.absolutePos(at), side);
        t.assertTrue(tank != null, "no tank at " + at);
        return tank;
    }

    private static int count(GameTestHelper t, BlockPos around, Item item) {
        return t.getEntities(EntityType.ITEM, around, 4).stream().map(ItemEntity::getItem).filter(s -> s.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 200)
    public static void refinerMakesArcanojet(GameTestHelper t) {
        BlockPos at = new BlockPos(2, HIGH, 2);
        RefinerBlockEntity refiner = refiner(t, at);
        SoulCoreBlockEntity core = core(t, at.west(2), 2);
        int[] made = new int[1];
        t.startSequence()
                .thenExecuteAfter(15, () -> {
                    same(t, refiner.status(), Status.NO_ARCANA, "status without power");
                    t.setBlock(at.west(), MachineContent.ARCANA_PIPE.get());
                })
                .thenExecuteAfter(100, () -> {
                    same(t, refiner.status(), Status.WORKING, "status with power");
                    same(t, t.getBlockState(at).getValue(RefinerBlock.LIT) && t.getBlockState(at.above()).getValue(RefinerBlock.LIT), true, "both halves glow");
                    made[0] = refiner.output().amount();
                    float used = 200 - core.draw(1000, true);
                    t.assertTrue(made[0] >= 70 && made[0] <= 100, "mB in about 4 to 5 seconds: " + made[0]);
                    t.assertTrue(Math.abs(used * 10 - made[0]) < 1, "10 mB for each Arcana: " + made[0] + " mB from " + used);
                    same(t, tank(t, at.above(), Direction.NORTH).getFluidInTank(0).getAmount(), made[0], "the upper half leads to the same tank");
                    // A signal at the upper half counts too.
                    t.setBlock(at.above().east(), Blocks.REDSTONE_BLOCK);
                })
                .thenExecuteAfter(15, () -> {
                    same(t, refiner.status(), Status.STOPPED, "status with a signal");
                    same(t, t.getBlockState(at.above()).getValue(RefinerBlock.LIT), false, "glow with a signal");
                    ServerPlayer p = player(t);
                    refiner.output().make(1000);
                    int before = refiner.output().amount();
                    use(t, p, new ItemStack(Items.BUCKET), at.above(), Direction.NORTH);
                    same(t, before - refiner.output().amount(), 1000, "mB a bucket takes");
                    same(t, p.getInventory().contains(new ItemStack(FuelContent.ARCANOJET.bucket().get())), true, "a bucket of Arcanojet");
                    p.discard();
                })
                .thenSucceed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void refinerHalvesStayTogether(GameTestHelper t) {
        BlockPos at = new BlockPos(2, HIGH, 2);
        for (BlockPos half : List.of(at, at.above())) {
            t.setBlock(at.below(), Blocks.STONE);
            refiner(t, at);
            t.getLevel().destroyBlock(t.absolutePos(half), true);
            same(t, t.getBlockState(at).isAir() && t.getBlockState(at.above()).isAir(), true, "both halves are gone");
            same(t, count(t, at, FuelContent.REFINER_ITEM.get()), 1, "Refiners dropped");
            // Not killAllEntitiesOfClass: that only reaches the structure, far below.
            t.getEntities(EntityType.ITEM, at, 4).forEach(ItemEntity::discard);
        }
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 300)
    public static void refineryJoinsAndWorks(GameTestHelper t) {
        BlockPos at = new BlockPos(3, HIGH, 3), glass = at.offset(1, 2, 1);
        RefineryBlockEntity refinery = refinery(t, at);
        t.setBlock(glass, Blocks.AIR);
        t.setBlock(at.west(3), SoulCoreContent.SOUL_CORE_MARK_2.get());
        SoulCoreBlockEntity core = t.getBlockEntity(at.west(3));
        core.items().setStackInSlot(SoulCoreBlockEntity.FUEL, gems(10));
        t.setBlock(at.west(2), MachineContent.ARCANA_PIPE.get());
        int[] in = new int[1], out = new int[1];
        t.startSequence()
                .thenExecuteAfter(15, () -> {
                    same(t, refinery.isFormed(), false, "joined with a block missing");
                    same(t, refinery.status(), Status.INCOMPLETE, "status with a block missing");
                    same(t, RefineryShape.missing(t.getLevel(), t.absolutePos(at)).toString(),
                            java.util.Map.of(MagitekContent.ARCANA_GLASS.get(), 1).toString(), "what is missing");
                    t.setBlock(glass, MagitekContent.ARCANA_GLASS.get());
                })
                .thenExecuteAfter(15, () -> {
                    same(t, refinery.isFormed(), true, "joined");
                    same(t, t.getBlockState(glass).is(FuelContent.REFINERY_PART.get()), true, "the glass is a part now");
                    same(t, refinery.status(), Status.NO_FUEL, "status without Arcanojet");
                    IFluidHandler tank = tank(t, at.offset(1, 3, 0), Direction.UP);
                    same(t, tank.fill(new FluidStack(SoulCoreContent.LIQUID_ARCANA.get(), 1000), FluidAction.EXECUTE), 0, "liquid Arcana it takes");
                    same(t, tank.fill(new FluidStack(FuelContent.ARCANOJET.still().get(), 1000), FluidAction.EXECUTE), 1000, "Arcanojet it takes");
                })
                .thenExecuteAfter(100, () -> {
                    same(t, refinery.status(), Status.WORKING, "status with everything");
                    same(t, t.getBlockState(at).getValue(RefineryBlock.LIT), true, "it glows");
                    same(t, t.getBlockState(at.above(3)).getValue(RefineryPartBlock.LIT), true, "the crystal on its roof glows");
                    in[0] = 1000 - refinery.input().getFluidAmount();
                    out[0] = refinery.output().amount();
                    t.assertTrue(in[0] >= 160 && in[0] <= 220, "Arcanojet used in about 5 seconds: " + in[0]);
                    same(t, out[0] * 4, in[0] * 3, "three quarters come out");
                    float used = 1000 - core.draw(10000, true);
                    t.assertTrue(Math.abs(used - in[0] / 5f) < 0.5, "8 Arcana for 40 mB: " + used + " for " + in[0]);
                    t.getLevel().destroyBlock(t.absolutePos(glass), true);
                    same(t, count(t, glass, MagitekContent.ARCANA_GLASS.get().asItem()), 1, "the part drops the glass it was");
                })
                .thenExecuteAfter(15, () -> {
                    same(t, refinery.isFormed(), false, "joined after losing a block");
                    RefineryShape.forEach(at, (pos, part) -> {
                        if (!pos.equals(glass)) same(t, t.getBlockState(pos).getBlock(), RefineryPartBlock.original(part), "the block at " + pos);
                    });
                    t.assertTrue(refinery.output().amount() >= out[0], "it keeps its fuel");
                })
                .thenSucceed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 100)
    public static void refineryLetsGoWhenItsMiddleBreaks(GameTestHelper t) {
        BlockPos at = new BlockPos(3, HIGH, 3);
        RefineryBlockEntity refinery = refinery(t, at);
        t.startSequence()
                .thenExecuteAfter(15, () -> {
                    same(t, refinery.isFormed(), true, "joined");
                    t.setBlock(at, Blocks.AIR);
                })
                .thenExecuteAfter(15, () -> RefineryShape.forEach(at, (pos, part) ->
                        same(t, t.getBlockState(pos).getBlock(), RefineryPartBlock.original(part), "the block at " + pos)))
                .thenSucceed();
    }

    /** From live Arcana to superheat fuel without pipes for the liquids: each machine fills the next. */
    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 300)
    public static void refinerFeedsRefinery(GameTestHelper t) {
        BlockPos at = new BlockPos(3, HIGH, 3);
        RefineryBlockEntity refinery = refinery(t, at);
        refiner(t, at.north(2));
        t.setBlock(at.north(3), SoulCoreContent.SOUL_CORE_MARK_2.get());
        ((SoulCoreBlockEntity) t.getBlockEntity(at.north(3))).items().setStackInSlot(SoulCoreBlockEntity.FUEL, gems(10));
        t.setBlock(at.south(2), SoulCoreContent.SOUL_CORE_MARK_2.get());
        ((SoulCoreBlockEntity) t.getBlockEntity(at.south(2))).items().setStackInSlot(SoulCoreBlockEntity.FUEL, gems(10));
        t.succeedWhen(() -> t.assertTrue(refinery.output().amount() >= 30, "superheat Arcanojet: " + refinery.output().amount()));
    }

    /** On a vehicle all of it moves together and works on. */
    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 500)
    public static void refineryWorksOnVehicles(GameTestHelper t) {
        if (!ModList.get().isLoaded("sable")) {
            ScorchedSkills.LOGGER.warn("Sable is not installed: vehicle test skipped");
            t.succeed();
            return;
        }
        BlockPos floor = VehicleGameTests.site(t), at = floor.offset(4, 1, 3);
        UUID[] id = new UUID[1];
        t.startSequence()
                .thenWaitUntil(() -> t.assertTrue(t.getLevel().isPositionEntityTicking(t.absolutePos(floor)), "the vehicle's chunk does not tick"))
                .thenExecute(() -> {
                    for (BlockPos p : BlockPos.betweenClosed(floor, floor.offset(7, 0, 7))) t.setBlock(p, Blocks.OBSIDIAN);
                    refinery(t, at);
                    id[0] = core(t, at.west(2), 10).coreId();
                })
                .thenExecuteAfter(15, () -> {
                    RefineryBlockEntity refinery = t.getBlockEntity(at);
                    same(t, refinery.isFormed(), true, "joined on the ground");
                    refinery.tanks().fill(new FluidStack(FuelContent.ARCANOJET.still().get(), 2000), FluidAction.EXECUTE);
                    BlockPos a = t.absolutePos(at.offset(-2, 0, -1)), b = t.absolutePos(at.offset(1, 3, 1));
                    var server = t.getLevel().getServer();
                    server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withLevel(t.getLevel()).withPermission(4),
                            "sable assemble area %d %d %d %d %d %d".formatted(a.getX(), a.getY(), a.getZ(), b.getX(), b.getY(), b.getZ()));
                })
                .thenExecuteAfter(100, () -> {
                    SoulCoreBlockEntity core = CoreShield.byId(id[0]);
                    t.assertTrue(core != null && !core.getBlockPos().equals(t.absolutePos(at.west(2))), "the core did not move onto a vehicle");
                    t.assertTrue(t.getLevel().getBlockEntity(core.getBlockPos().east(2)) instanceof RefineryBlockEntity, "the Refinery did not come along");
                    RefineryBlockEntity refinery = (RefineryBlockEntity) t.getLevel().getBlockEntity(core.getBlockPos().east(2));
                    same(t, refinery.isFormed(), true, "still joined on the vehicle");
                    same(t, refinery.status(), Status.WORKING, "status on the vehicle");
                    t.assertTrue(refinery.output().amount() >= 60, "superheat Arcanojet: " + refinery.output().amount());
                    same(t, t.getBlockState(at).isAir(), true, "nothing is left on the ground");
                })
                .thenSucceed();
    }

    private static float thrust(GameTestHelper t, BlockPos at) {
        return t.getBlockEntity(at).saveWithoutMetadata(t.getLevel().registryAccess()).getFloat("Thrust");
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 400)
    public static void thrustersBurnBothFuels(GameTestHelper t) {
        if (!ModList.get().isLoaded("createpropulsion")) {
            ScorchedSkills.LOGGER.warn("Create Propulsion is not installed: test skipped");
            t.succeed();
            return;
        }
        Block thruster = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("createpropulsion", "thruster"));
        BlockPos plain = new BlockPos(2, HIGH, 2), hot = plain.north(4);
        for (BlockPos at : List.of(plain, hot)) t.setBlock(at, MachineGameTests.facing(thruster, Direction.EAST));
        same(t, tank(t, plain, Direction.EAST).fill(new FluidStack(FuelContent.ARCANOJET.still().get(), 1000), FluidAction.EXECUTE), 1000, "Arcanojet a thruster takes");
        same(t, tank(t, hot, Direction.EAST).fill(new FluidStack(FuelContent.SUPERHEAT_ARCANOJET.still().get(), 1000), FluidAction.EXECUTE), 1000, "superheat fuel a thruster takes");
        for (BlockPos at : List.of(plain, hot)) t.setBlock(at.above(), Blocks.REDSTONE_BLOCK);
        int[] left = new int[2];
        t.startSequence()
                .thenExecuteAfter(100, () -> {
                    left[0] = tank(t, plain, Direction.EAST).getFluidInTank(0).getAmount();
                    left[1] = tank(t, hot, Direction.EAST).getFluidInTank(0).getAmount();
                })
                .thenExecuteAfter(100, () -> {
                    int a = left[0] - tank(t, plain, Direction.EAST).getFluidInTank(0).getAmount(), b = left[1] - tank(t, hot, Direction.EAST).getFluidInTank(0).getAmount();
                    float weak = thrust(t, plain), strong = thrust(t, hot);
                    ScorchedSkills.LOGGER.info("Thrusters: Arcanojet {} thrust for {} mB in 5 s, superheat {} for {} mB", weak, a, strong, b);
                    t.assertTrue(weak > 0, "thrust on Arcanojet: " + weak);
                    t.assertTrue(Math.abs(strong / weak - 2.3 / 1.25) < 0.02, "superheat thrust " + strong + " against " + weak);
                    t.assertTrue(a >= 70 && a <= 90, "mB of Arcanojet in 5 seconds: " + a);
                    t.assertTrue(b >= 50 && b <= 70, "mB of superheat fuel in 5 seconds: " + b);
                })
                .thenSucceed();
    }

    /** Everything the machines say about themselves reads as a line of its own. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void fuelMachinesReport(GameTestHelper t) {
        BlockPos at = new BlockPos(3, HIGH, 3);
        t.setBlock(at, FuelContent.REFINERY.get());
        RefineryBlockEntity refinery = t.getBlockEntity(at);
        // Status, three kinds of missing blocks and grates, and two tanks.
        same(t, refinery.describe().size(), 7, "lines of an incomplete Refinery");
        same(t, refiner(t, at.east(3)).describe().stream().map(Component::getString).filter(String::isBlank).count(), 0L, "empty lines");
        t.succeed();
    }
}
