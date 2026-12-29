package net.scorchedskills.lift;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.scorchedskills.compat.create.CreateContent;
import net.scorchedskills.machine.MachineContent;

import java.util.function.Supplier;

/** The Lift Keel and the Hover Skid. They only do something on Sable's vehicles, so without Sable they can't be crafted. */
public final class LiftContent {
    public static final DeferredBlock<KeelBlock> KEEL = MachineContent.BLOCKS.register("lift_keel",
            () -> new KeelBlock(MachineContent.machine().noOcclusion().lightLevel(MachineContent.litLevel(8))));
    public static final DeferredBlock<SkidBlock> SKID = MachineContent.BLOCKS.register("hover_skid",
            () -> new SkidBlock(MachineContent.machine().noOcclusion().lightLevel(MachineContent.litLevel(10))));
    public static final DeferredItem<BlockItem> KEEL_ITEM = MachineContent.item(KEEL);
    public static final DeferredItem<BlockItem> SKID_ITEM = MachineContent.item(SKID);
    public static final Supplier<BlockEntityType<KeelBlockEntity>> KEEL_ENTITY = MachineContent.BLOCK_ENTITIES.register("lift_keel",
            () -> BlockEntityType.Builder.of(LiftContent::keelEntity, KEEL.get()).build(null));
    public static final Supplier<BlockEntityType<SkidBlockEntity>> SKID_ENTITY = MachineContent.BLOCK_ENTITIES.register("hover_skid",
            () -> BlockEntityType.Builder.of(LiftContent::skidEntity, SKID.get()).build(null));

    private LiftContent() {}

    static KeelBlockEntity keelEntity(BlockPos pos, BlockState state) {
        return MachineContent.CREATE ? CreateContent.keelEntity(pos, state) : new KeelBlockEntity(pos, state);
    }

    static SkidBlockEntity skidEntity(BlockPos pos, BlockState state) {
        return MachineContent.CREATE ? CreateContent.skidEntity(pos, state) : new SkidBlockEntity(pos, state);
    }

    /** Call before MachineContent and ModItems register, so that the blocks and items above are in their lists. */
    public static void register(IEventBus modBus) {
        modBus.addListener(LiftContent::setup);
        modBus.addListener(LiftContent::addToCreativeTabs);
    }

    private static void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(VehiclePhysics::register);
    }

    private static void addToCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeModeTabs.FUNCTIONAL_BLOCKS || !VehiclePhysics.SABLE) return;
        event.accept(KEEL_ITEM);
        event.accept(SKID_ITEM);
    }
}
