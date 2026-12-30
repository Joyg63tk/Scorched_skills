package net.scorchedskills.machine;

import com.hollingsworth.arsnouveau.setup.registry.CapabilityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.compat.create.CreateContent;
import net.scorchedskills.item.ModItems;

import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;

/** Arcana Pipes, the Soul Collector, leylines, their compass and the Arcana Extractor. The Arcana Dyno and Combuster are in CreateContent. */
public final class MachineContent {
    /** Whether Create is installed. Classes in compat.create may only be touched if it is. */
    public static final boolean CREATE = ModList.get().isLoaded("create");

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ScorchedSkills.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ScorchedSkills.MODID);
    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, ScorchedSkills.MODID);
    private static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, ScorchedSkills.MODID);

    public static final DeferredBlock<ArcanaPipeBlock> ARCANA_PIPE = BLOCKS.register("arcana_pipe",
            () -> pipe(machine().strength(1.5f, 6f).noOcclusion().lightLevel(litLevel(7))));
    public static final DeferredBlock<SoulCollectorBlock> SOUL_COLLECTOR = BLOCKS.register("soul_collector",
            () -> new SoulCollectorBlock(machine().noOcclusion().lightLevel(s -> 6)));
    /** A pylon of a Soul Collector. It has no item: Soul Iron blocks around a Collector turn into it. */
    public static final DeferredBlock<PylonBlock> PYLON = BLOCKS.register("soul_pylon",
            () -> new PylonBlock(machine().noOcclusion().lightLevel(s -> s.getValue(PylonBlock.HALF) == DoubleBlockHalf.UPPER ? 15 : 0)));
    /** This strength is for one that has run dry. */
    public static final DeferredBlock<LeylineBlock> LEYLINE = BLOCKS.register("arcane_leyline",
            () -> new LeylineBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(3f, 6f).sound(SoundType.AMETHYST)
                    .noLootTable().lightLevel(s -> s.getValue(LeylineBlock.CHARGED) ? 11 : 0)));
    /** What the geodes around leylines are made of. */
    public static final DeferredBlock<Block> CRYSTALLIZED_ARCANA = BLOCKS.registerSimpleBlock("crystallized_arcana", BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_PURPLE).strength(1.5f).requiresCorrectToolForDrops().sound(SoundType.AMETHYST).lightLevel(s -> 5));
    public static final DeferredBlock<Block> EXTRACTOR = BLOCKS.register("arcana_extractor",
            () -> extractor(machine().noOcclusion().lightLevel(litLevel(7))));
    /** The frame of an Extractor rig. It has no item: Soul Iron blocks around an Extractor turn into it. */
    public static final DeferredBlock<RigPartBlock> RIG_PART = BLOCKS.register("extractor_rig_frame",
            () -> rigPart(machine().noOcclusion().lightLevel(litLevel(7)).isValidSpawn((s, l, p, e) -> false).isRedstoneConductor((s, l, p) -> false)
                    .isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false)));
    public static final DeferredBlock<LeylineCompassBlock> LEYLINE_COMPASS = BLOCKS.register("leyline_compass",
            () -> new LeylineCompassBlock(machine().noOcclusion().lightLevel(s -> 6)));

    public static final DeferredItem<BlockItem> ARCANA_PIPE_ITEM = item(ARCANA_PIPE);
    public static final DeferredItem<BlockItem> SOUL_COLLECTOR_ITEM = item(SOUL_COLLECTOR);
    public static final DeferredItem<BlockItem> LEYLINE_ITEM = item(LEYLINE);
    public static final DeferredItem<BlockItem> CRYSTALLIZED_ARCANA_ITEM = item(CRYSTALLIZED_ARCANA);
    public static final DeferredItem<BlockItem> EXTRACTOR_ITEM = item(EXTRACTOR);
    public static final DeferredItem<BlockItem> LEYLINE_COMPASS_ITEM = item(LEYLINE_COMPASS);

    public static final Supplier<BlockEntityType<LeylineCompassBlockEntity>> LEYLINE_COMPASS_ENTITY = BLOCK_ENTITIES.register("leyline_compass",
            () -> BlockEntityType.Builder.of(MachineContent::compassEntity, LEYLINE_COMPASS.get()).build(null));
    public static final Supplier<BlockEntityType<SoulCollectorBlockEntity>> SOUL_COLLECTOR_ENTITY = BLOCK_ENTITIES.register("soul_collector",
            () -> BlockEntityType.Builder.of(MachineContent::collectorEntity, SOUL_COLLECTOR.get()).build(null));
    public static final Supplier<BlockEntityType<LeylineBlockEntity>> LEYLINE_ENTITY = BLOCK_ENTITIES.register("arcane_leyline",
            () -> BlockEntityType.Builder.of(LeylineBlockEntity::new, LEYLINE.get()).build(null));
    /** An ExtractorBlockEntity, or with Create a KineticExtractorBlockEntity. */
    public static final Supplier<BlockEntityType<BlockEntity>> EXTRACTOR_ENTITY = BLOCK_ENTITIES.register("arcana_extractor",
            () -> BlockEntityType.Builder.<BlockEntity>of(MachineContent::extractorEntity, EXTRACTOR.get()).build(null));

    public static final Holder<MobEffect> FRENZY = EFFECTS.register("frenzy", FrenzyEffect::new);

    public static final Supplier<Feature<NoneFeatureConfiguration>> LEYLINE_FEATURE = FEATURES.register("arcane_leyline",
            () -> new LeylineFeature(NoneFeatureConfiguration.CODEC));
    public static final Supplier<Feature<NoneFeatureConfiguration>> BURIED_LEYLINE_FEATURE = FEATURES.register("buried_leyline",
            () -> new BuriedLeylineFeature(NoneFeatureConfiguration.CODEC));

    private MachineContent() {}

    /** With Create, casings go on it. */
    private static ArcanaPipeBlock pipe(BlockBehaviour.Properties properties) {
        return CREATE ? CreateContent.pipe(properties) : new ArcanaPipeBlock(properties);
    }

    private static Block extractor(BlockBehaviour.Properties properties) {
        return CREATE ? CreateContent.extractor(properties) : new ExtractorBlock(properties);
    }

    /** With Create, goggles read the Extractor off it. */
    private static RigPartBlock rigPart(BlockBehaviour.Properties properties) {
        return CREATE ? CreateContent.rigPart(properties) : new RigPartBlock(properties);
    }

    /** This much light while the block is LIT. */
    public static ToIntFunction<BlockState> litLevel(int light) {
        return state -> state.getValue(BlockStateProperties.LIT) ? light : 0;
    }

    private static BlockEntity extractorEntity(BlockPos pos, BlockState state) {
        return CREATE ? CreateContent.extractorEntity(pos, state) : new ExtractorBlockEntity(pos, state);
    }

    static SoulCollectorBlockEntity collectorEntity(BlockPos pos, BlockState state) {
        return CREATE ? CreateContent.collectorEntity(pos, state) : new SoulCollectorBlockEntity(pos, state);
    }

    static LeylineCompassBlockEntity compassEntity(BlockPos pos, BlockState state) {
        return CREATE ? CreateContent.compassEntity(pos, state) : new LeylineCompassBlockEntity(pos, state);
    }

    /**
     * Whether using a machine should show what it is doing. With Create its goggles do that. Without it, only empty
     * hands ask, so that items keep their own use, such as placing a block against the machine.
     */
    public static boolean readsByHand(Player player) {
        return !CREATE && player.getMainHandItem().isEmpty() && player.getOffhandItem().isEmpty();
    }

    public static BlockBehaviour.Properties machine() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(3f, 8f).requiresCorrectToolForDrops().sound(SoundType.NETHERITE_BLOCK);
    }

    public static DeferredItem<BlockItem> item(DeferredBlock<? extends Block> block) {
        return ModItems.ITEMS.register(block.getId().getPath(), () -> new DescribedBlockItem(block.get(), new Item.Properties()));
    }

    /** Call before ModItems registers, so that the items above are in its list. */
    public static void register(IEventBus modBus) {
        if (CREATE) CreateContent.register(modBus);
        BLOCKS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        EFFECTS.register(modBus);
        FEATURES.register(modBus);
        modBus.addListener(MachineContent::addCapabilities);
        modBus.addListener(MachineContent::addToCreativeTabs);
        NeoForge.EVENT_BUS.addListener(Turnable::onUse);
    }

    private static void addCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, SOUL_COLLECTOR_ENTITY.get(), (entity, side) -> entity.output());
        event.registerBlockEntity(CapabilityRegistry.SOURCE_CAPABILITY, SOUL_COLLECTOR_ENTITY.get(), (entity, side) -> new SourceTank(entity.output()));
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, EXTRACTOR_ENTITY.get(),
                (entity, side) -> entity instanceof Extractor.Holder h ? h.extractor().output() : null);
        event.registerBlockEntity(CapabilityRegistry.SOURCE_CAPABILITY, EXTRACTOR_ENTITY.get(),
                (entity, side) -> entity instanceof Extractor.Holder h ? new SourceTank(h.extractor().output()) : null);
        event.registerBlock(Capabilities.FluidHandler.BLOCK, (level, pos, state, entity, side) -> {
            Extractor extractor = Extractor.at(level, pos);
            return extractor == null ? null : extractor.output();
        }, RIG_PART.get());
        event.registerBlock(CapabilityRegistry.SOURCE_CAPABILITY, (level, pos, state, entity, side) -> {
            Extractor extractor = Extractor.at(level, pos);
            return extractor == null ? null : new SourceTank(extractor.output());
        }, RIG_PART.get());
    }

    private static void addToCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(ARCANA_PIPE_ITEM);
            event.accept(SOUL_COLLECTOR_ITEM);
            event.accept(EXTRACTOR_ITEM);
            event.accept(LEYLINE_COMPASS_ITEM);
        }
        if (event.getTabKey() == CreativeModeTabs.NATURAL_BLOCKS) {
            event.accept(LEYLINE_ITEM);
            event.accept(CRYSTALLIZED_ARCANA_ITEM);
        }
    }
}
