package net.scorchedskills.defense;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.scorchedskills.compat.create.CreateContent;
import net.scorchedskills.machine.MachineContent;

import java.util.function.Supplier;

/** The Barrier Projector and the Interceptor, for bases and vehicles, and the Veil Projector, which needs a vehicle and so Sable. */
public final class DefenseContent {
    public static final DeferredBlock<BarrierBlock> BARRIER = MachineContent.BLOCKS.register("barrier_projector",
            () -> new BarrierBlock(MachineContent.machine().noOcclusion().lightLevel(MachineContent.litLevel(8))));
    public static final DeferredBlock<InterceptorBlock> INTERCEPTOR = MachineContent.BLOCKS.register("interceptor",
            () -> new InterceptorBlock(MachineContent.machine().noOcclusion().lightLevel(MachineContent.litLevel(7))));
    public static final DeferredBlock<VeilBlock> VEIL = MachineContent.BLOCKS.register("veil_projector",
            () -> new VeilBlock(MachineContent.machine().noOcclusion().lightLevel(MachineContent.litLevel(8))));
    public static final DeferredItem<BlockItem> BARRIER_ITEM = MachineContent.item(BARRIER);
    public static final DeferredItem<BlockItem> INTERCEPTOR_ITEM = MachineContent.item(INTERCEPTOR);
    public static final DeferredItem<BlockItem> VEIL_ITEM = MachineContent.item(VEIL);
    public static final Supplier<BlockEntityType<BarrierBlockEntity>> BARRIER_ENTITY = MachineContent.BLOCK_ENTITIES.register("barrier_projector",
            () -> BlockEntityType.Builder.of(DefenseContent::barrierEntity, BARRIER.get()).build(null));
    public static final Supplier<BlockEntityType<InterceptorBlockEntity>> INTERCEPTOR_ENTITY = MachineContent.BLOCK_ENTITIES.register("interceptor",
            () -> BlockEntityType.Builder.of(DefenseContent::interceptorEntity, INTERCEPTOR.get()).build(null));
    public static final Supplier<BlockEntityType<VeilBlockEntity>> VEIL_ENTITY = MachineContent.BLOCK_ENTITIES.register("veil_projector",
            () -> BlockEntityType.Builder.of(DefenseContent::veilEntity, VEIL.get()).build(null));

    private DefenseContent() {}

    static BarrierBlockEntity barrierEntity(BlockPos pos, BlockState state) {
        return MachineContent.CREATE ? CreateContent.barrierEntity(pos, state) : new BarrierBlockEntity(pos, state);
    }

    static InterceptorBlockEntity interceptorEntity(BlockPos pos, BlockState state) {
        return MachineContent.CREATE ? CreateContent.interceptorEntity(pos, state) : new InterceptorBlockEntity(pos, state);
    }

    static VeilBlockEntity veilEntity(BlockPos pos, BlockState state) {
        return MachineContent.CREATE ? CreateContent.veilEntity(pos, state) : new VeilBlockEntity(pos, state);
    }

    /** Call before MachineContent and ModItems register, so that the blocks and items above are in their lists. */
    public static void register(IEventBus modBus) {
        modBus.addListener(DefenseContent::addToCreativeTabs);
    }

    private static void addToCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeModeTabs.FUNCTIONAL_BLOCKS) return;
        event.accept(BARRIER_ITEM);
        event.accept(INTERCEPTOR_ITEM);
        if (ModList.get().isLoaded("sable")) event.accept(VEIL_ITEM);
    }
}
