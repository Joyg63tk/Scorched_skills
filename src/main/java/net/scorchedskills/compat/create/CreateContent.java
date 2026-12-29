package net.scorchedskills.compat.create;

import com.simibubi.create.api.boiler.BoilerHeater;
import com.simibubi.create.api.stress.BlockStressValues;
import com.simibubi.create.content.decoration.encasing.EncasingRegistry;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.core.SoulCoreBlockEntity;
import net.scorchedskills.core.SoulCoreContent;
import net.scorchedskills.defense.BarrierBlockEntity;
import net.scorchedskills.defense.InterceptorBlockEntity;
import net.scorchedskills.defense.VeilBlockEntity;
import net.scorchedskills.fuel.RefinerBlock;
import net.scorchedskills.fuel.RefinerBlockEntity;
import net.scorchedskills.fuel.RefineryBlockEntity;
import net.scorchedskills.fuel.RefineryPartBlock;
import net.scorchedskills.lift.KeelBlockEntity;
import net.scorchedskills.lift.SkidBlockEntity;
import net.scorchedskills.machine.ArcanaPipeBlock;
import net.scorchedskills.machine.LeylineCompassBlockEntity;
import net.scorchedskills.machine.MachineContent;
import net.scorchedskills.machine.RigPartBlock;
import net.scorchedskills.machine.SoulCollectorBlockEntity;
import net.scorchedskills.material.MagitekContent;
import net.scorchedskills.weapon.FireControlBlockEntity;
import net.scorchedskills.weapon.LanceBlockEntity;
import net.scorchedskills.weapon.MortarBlockEntity;
import net.scorchedskills.weapon.RepeaterBlockEntity;

import java.util.function.Supplier;

/** What only exists with Create installed. Every reference to Create classes is in this package. */
public final class CreateContent {
    public static final DeferredBlock<ArcanaDynoBlock> ARCANA_DYNO = MachineContent.BLOCKS.register("arcana_dyno",
            () -> new ArcanaDynoBlock(MachineContent.machine().noOcclusion().lightLevel(s -> s.getValue(ArcanaDynoBlock.LIT) ? 9 : 0)));
    public static final DeferredItem<BlockItem> ARCANA_DYNO_ITEM = MachineContent.item(ARCANA_DYNO);
    public static final Supplier<BlockEntityType<ArcanaDynoBlockEntity>> ARCANA_DYNO_ENTITY = MachineContent.BLOCK_ENTITIES.register("arcana_dyno",
            () -> BlockEntityType.Builder.of(ArcanaDynoBlockEntity::new, ARCANA_DYNO.get()).build(null));

    public static final DeferredBlock<ArcanaCombusterBlock> ARCANA_COMBUSTER = MachineContent.BLOCKS.register("arcana_combuster",
            () -> new ArcanaCombusterBlock(MachineContent.machine().noOcclusion().lightLevel(s -> s.getValue(ArcanaCombusterBlock.HEAT) == HeatLevel.NONE ? 0 : 15)));
    public static final DeferredItem<BlockItem> ARCANA_COMBUSTER_ITEM = MachineContent.item(ARCANA_COMBUSTER);
    public static final Supplier<BlockEntityType<ArcanaCombusterBlockEntity>> ARCANA_COMBUSTER_ENTITY = MachineContent.BLOCK_ENTITIES.register("arcana_combuster",
            () -> BlockEntityType.Builder.of(ArcanaCombusterBlockEntity::new, ARCANA_COMBUSTER.get()).build(null));

    /** An Arcana Pipe in a Copper Casing. It has no item: a casing used on a pipe makes it. */
    public static final DeferredBlock<EncasedArcanaPipeBlock> ENCASED_ARCANA_PIPE = MachineContent.BLOCKS.register("encased_arcana_pipe",
            () -> new EncasedArcanaPipeBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.COPPER_BLOCK).mapColor(MapColor.TERRACOTTA_LIGHT_GRAY).noOcclusion(),
                    () -> BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("create", "copper_casing"))));

    /** The same in a Soul Iron Casing. */
    public static final DeferredBlock<EncasedArcanaPipeBlock> SOUL_IRON_ENCASED_ARCANA_PIPE = MachineContent.BLOCKS.register("soul_iron_encased_arcana_pipe",
            () -> new EncasedArcanaPipeBlock(MachineContent.machine().noOcclusion(), MagitekContent.SOUL_IRON_CASING::get));

    private CreateContent() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(CreateContent::setup);
        modBus.addListener(CreateContent::addToCreativeTabs);
    }

    public static ArcanaPipeBlock pipe(BlockBehaviour.Properties properties) {
        return new EncasableArcanaPipeBlock(properties);
    }

    public static Block extractor(BlockBehaviour.Properties properties) {
        return new KineticExtractorBlock(properties);
    }

    public static RigPartBlock rigPart(BlockBehaviour.Properties properties) {
        return new Goggles.RigPart(properties);
    }

    public static BlockEntity extractorEntity(BlockPos pos, BlockState state) {
        return new KineticExtractorBlockEntity(pos, state);
    }

    public static SoulCoreBlockEntity soulCoreEntity(BlockPos pos, BlockState state) {
        return new Goggles.Core(pos, state);
    }

    public static SoulCollectorBlockEntity collectorEntity(BlockPos pos, BlockState state) {
        return new Goggles.Collector(pos, state);
    }

    public static LeylineCompassBlockEntity compassEntity(BlockPos pos, BlockState state) {
        return new Goggles.Compass(pos, state);
    }

    public static RefinerBlock refiner(BlockBehaviour.Properties properties) {
        return new Goggles.TallRefiner(properties);
    }

    public static RefineryPartBlock refineryPart(BlockBehaviour.Properties properties) {
        return new Goggles.RefineryPart(properties);
    }

    public static RefinerBlockEntity refinerEntity(BlockPos pos, BlockState state) {
        return new Goggles.Refiner(pos, state);
    }

    public static RefineryBlockEntity refineryEntity(BlockPos pos, BlockState state) {
        return new Goggles.Refinery(pos, state);
    }

    public static KeelBlockEntity keelEntity(BlockPos pos, BlockState state) {
        return new Goggles.Keel(pos, state);
    }

    public static BarrierBlockEntity barrierEntity(BlockPos pos, BlockState state) {
        return new Goggles.Barrier(pos, state);
    }

    public static InterceptorBlockEntity interceptorEntity(BlockPos pos, BlockState state) {
        return new Goggles.Interceptor(pos, state);
    }

    public static VeilBlockEntity veilEntity(BlockPos pos, BlockState state) {
        return new Goggles.Veil(pos, state);
    }

    public static RepeaterBlockEntity repeaterEntity(BlockPos pos, BlockState state) {
        return new Goggles.Repeater(pos, state);
    }

    public static LanceBlockEntity lanceEntity(BlockPos pos, BlockState state) {
        return new Goggles.Lance(pos, state);
    }

    public static MortarBlockEntity mortarEntity(BlockPos pos, BlockState state) {
        return new Goggles.Mortar(pos, state);
    }

    public static FireControlBlockEntity fireControlEntity(BlockPos pos, BlockState state) {
        return new Goggles.FireControl(pos, state);
    }

    public static SkidBlockEntity skidEntity(BlockPos pos, BlockState state) {
        return new Goggles.Skid(pos, state);
    }

    /** Create counts stress per RPM. It may ask before a world, and with it the config, is loaded. */
    private static void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            EncasableArcanaPipeBlock pipe = (EncasableArcanaPipeBlock) MachineContent.ARCANA_PIPE.get();
            EncasingRegistry.addVariant(pipe, ENCASED_ARCANA_PIPE.get());
            EncasingRegistry.addVariant(pipe, SOUL_IRON_ENCASED_ARCANA_PIPE.get());
            BoilerHeater.REGISTRY.register(ARCANA_COMBUSTER.get(), BoilerHeater.BLAZE_BURNER);
            BlockStressValues.CAPACITIES.register(ARCANA_DYNO.get(), () -> SkillsConfig.SPEC.isLoaded()
                    ? SkillsConfig.DYNO_STRESS.get() / SkillsConfig.DYNO_SPEED.get()
                    : SkillsConfig.DYNO_STRESS.getDefault() / SkillsConfig.DYNO_SPEED.getDefault());
            BlockStressValues.IMPACTS.register(MachineContent.EXTRACTOR.get(), () -> SkillsConfig.SPEC.isLoaded()
                    ? SkillsConfig.EXTRACTOR_STRESS.get() : SkillsConfig.EXTRACTOR_STRESS.getDefault());
        });
    }

    private static void addToCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(ARCANA_DYNO_ITEM);
            event.accept(ARCANA_COMBUSTER_ITEM);
        }
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) event.accept(SoulCoreContent.SUPERHEAT_UPGRADE);
    }
}
