package net.scorchedskills.fuel;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.compat.create.CreateContent;
import net.scorchedskills.item.ModItems;
import net.scorchedskills.machine.MachineContent;

import java.util.List;
import java.util.function.Supplier;

/**
 * Arcanojet, superheat Arcanojet and the machines that make them. Create Propulsion: Simulated burns both in its
 * thrusters, as data/scorched_skills/thruster_fuels tells it. Without that mod they can still be made and stored.
 */
public final class FuelContent {
    private static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, ScorchedSkills.MODID);
    private static final DeferredRegister<FluidType> FLUID_TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, ScorchedSkills.MODID);

    /** A liquid with everything that belongs to it. The color is RGB. */
    public record Fuel(int color, Supplier<FluidType> type, Supplier<FlowingFluid> still, Supplier<FlowingFluid> flowing,
                       DeferredBlock<LiquidBlock> block, DeferredItem<BucketItem> bucket) {}

    public static final Fuel ARCANOJET = fuel("arcanojet", 0xFF74DC, 10, Rarity.UNCOMMON);
    public static final Fuel SUPERHEAT_ARCANOJET = fuel("superheat_arcanojet", 0xB4E2FF, 15, Rarity.RARE);
    public static final List<Fuel> FUELS = List.of(ARCANOJET, SUPERHEAT_ARCANOJET);

    public static final DeferredBlock<RefinerBlock> REFINER = MachineContent.BLOCKS.register("arcana_refiner",
            () -> refiner(MachineContent.machine().noOcclusion().lightLevel(MachineContent.litLevel(9))));
    public static final DeferredBlock<RefineryBlock> REFINERY = MachineContent.BLOCKS.register("arcanojet_refinery",
            () -> new RefineryBlock(MachineContent.machine().noOcclusion().lightLevel(MachineContent.litLevel(15))));
    /** What the blocks around a Refinery turn into while it is complete. It has no item and drops the block it was. */
    public static final DeferredBlock<RefineryPartBlock> REFINERY_PART = MachineContent.BLOCKS.register("arcanojet_refinery_part",
            () -> refineryPart(MachineContent.machine().noOcclusion().isValidSpawn((s, l, p, e) -> false)));

    public static final DeferredItem<BlockItem> REFINER_ITEM = MachineContent.item(REFINER);
    public static final DeferredItem<BlockItem> REFINERY_ITEM = MachineContent.item(REFINERY);

    public static final Supplier<BlockEntityType<RefinerBlockEntity>> REFINER_ENTITY = MachineContent.BLOCK_ENTITIES.register("arcana_refiner",
            () -> BlockEntityType.Builder.of(FuelContent::refinerEntity, REFINER.get()).build(null));
    public static final Supplier<BlockEntityType<RefineryBlockEntity>> REFINERY_ENTITY = MachineContent.BLOCK_ENTITIES.register("arcanojet_refinery",
            () -> BlockEntityType.Builder.of(FuelContent::refineryEntity, REFINERY.get()).build(null));

    private FuelContent() {}

    private static Fuel fuel(String name, int color, int light, Rarity rarity) {
        // The fluids, their block and their bucket all refer to each other.
        Fuel[] fuel = new Fuel[1];
        Supplier<BaseFlowingFluid.Properties> properties = () -> new BaseFlowingFluid.Properties(fuel[0].type, fuel[0].still, fuel[0].flowing)
                .block(fuel[0].block).bucket(fuel[0].bucket);
        Supplier<FlowingFluid> still = FLUIDS.register(name, () -> new BaseFlowingFluid.Source(properties.get()));
        fuel[0] = new Fuel(color,
                FLUID_TYPES.register(name, () -> new FluidType(FluidType.Properties.create().lightLevel(light).viscosity(1200).rarity(rarity))),
                still,
                FLUIDS.register("flowing_" + name, () -> new BaseFlowingFluid.Flowing(properties.get())),
                MachineContent.BLOCKS.register(name, () -> new LiquidBlock(still.get(),
                        BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).mapColor(MapColor.COLOR_MAGENTA).lightLevel(s -> light))),
                ModItems.ITEMS.register(name + "_bucket",
                        () -> new BucketItem(still.get(), new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1).rarity(rarity))));
        return fuel[0];
    }

    private static RefinerBlock refiner(BlockBehaviour.Properties properties) {
        return MachineContent.CREATE ? CreateContent.refiner(properties) : new RefinerBlock(properties);
    }

    private static RefineryPartBlock refineryPart(BlockBehaviour.Properties properties) {
        return MachineContent.CREATE ? CreateContent.refineryPart(properties) : new RefineryPartBlock(properties);
    }

    static RefinerBlockEntity refinerEntity(BlockPos pos, BlockState state) {
        return MachineContent.CREATE ? CreateContent.refinerEntity(pos, state) : new RefinerBlockEntity(pos, state);
    }

    static RefineryBlockEntity refineryEntity(BlockPos pos, BlockState state) {
        return MachineContent.CREATE ? CreateContent.refineryEntity(pos, state) : new RefineryBlockEntity(pos, state);
    }

    /** Call before MachineContent and ModItems register, so that the blocks and items above are in their lists. */
    public static void register(IEventBus modBus) {
        FLUID_TYPES.register(modBus);
        FLUIDS.register(modBus);
        modBus.addListener(FuelContent::addCapabilities);
        modBus.addListener(FuelContent::addToCreativeTabs);
    }

    /** Every block of a machine leads to its tanks. */
    private static void addCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlock(Capabilities.FluidHandler.BLOCK, (level, pos, state, entity, side) ->
                level.getBlockEntity(RefinerBlock.lower(state, pos)) instanceof RefinerBlockEntity refiner ? refiner.tanks() : null, REFINER.get());
        event.registerBlock(Capabilities.FluidHandler.BLOCK, (level, pos, state, entity, side) ->
                entity instanceof RefineryBlockEntity refinery ? refinery.tanks() : null, REFINERY.get());
        event.registerBlock(Capabilities.FluidHandler.BLOCK, (level, pos, state, entity, side) ->
                level.getBlockEntity(RefineryPartBlock.middle(state, pos)) instanceof RefineryBlockEntity refinery ? refinery.tanks() : null, REFINERY_PART.get());
    }

    private static void addToCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(REFINER_ITEM);
            event.accept(REFINERY_ITEM);
        }
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            for (Fuel fuel : FUELS) event.accept(fuel.bucket());
        }
    }
}
