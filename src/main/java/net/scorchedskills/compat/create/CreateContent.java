package net.scorchedskills.compat.create;

import com.simibubi.create.api.stress.BlockStressValues;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.machine.MachineContent;

import java.util.function.Supplier;

/** What only exists with Create installed. Every reference to Create classes is in this package. */
public final class CreateContent {
    public static final DeferredBlock<ArcanaDynoBlock> ARCANA_DYNO = MachineContent.BLOCKS.register("arcana_dyno",
            () -> new ArcanaDynoBlock(MachineContent.machine().noOcclusion().lightLevel(s -> s.getValue(ArcanaDynoBlock.LIT) ? 9 : 0)));
    public static final DeferredItem<BlockItem> ARCANA_DYNO_ITEM = MachineContent.item(ARCANA_DYNO);
    public static final Supplier<BlockEntityType<ArcanaDynoBlockEntity>> ARCANA_DYNO_ENTITY = MachineContent.BLOCK_ENTITIES.register("arcana_dyno",
            () -> BlockEntityType.Builder.of(ArcanaDynoBlockEntity::new, ARCANA_DYNO.get()).build(null));

    private CreateContent() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(CreateContent::setup);
        modBus.addListener(CreateContent::addToCreativeTabs);
    }

    public static Block extractor(BlockBehaviour.Properties properties) {
        return new KineticExtractorBlock(properties);
    }

    public static BlockEntity extractorEntity(BlockPos pos, BlockState state) {
        return new KineticExtractorBlockEntity(pos, state);
    }

    /** Create counts stress per RPM. It may ask before a world, and with it the config, is loaded. */
    private static void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            BlockStressValues.CAPACITIES.register(ARCANA_DYNO.get(), () -> SkillsConfig.SPEC.isLoaded()
                    ? SkillsConfig.DYNO_STRESS.get() / SkillsConfig.DYNO_SPEED.get()
                    : SkillsConfig.DYNO_STRESS.getDefault() / SkillsConfig.DYNO_SPEED.getDefault());
            BlockStressValues.IMPACTS.register(MachineContent.EXTRACTOR.get(), () -> SkillsConfig.SPEC.isLoaded()
                    ? SkillsConfig.EXTRACTOR_STRESS.get() : SkillsConfig.EXTRACTOR_STRESS.getDefault());
        });
    }

    private static void addToCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(ARCANA_DYNO_ITEM);
    }
}
