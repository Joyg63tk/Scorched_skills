package net.scorchedskills.material;

import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.WaterloggedTransparentBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.scorchedskills.item.ModItems;
import net.scorchedskills.machine.DescribedBlockItem;
import net.scorchedskills.machine.MachineContent;

import java.util.ArrayList;
import java.util.List;

/** What magitek machines and hulls are built from: Soul Iron, the parts made of it, and hull and decoration blocks. */
public final class MagitekContent {
    private static final List<DeferredItem<?>> MATERIALS = new ArrayList<>();
    private static final List<DeferredItem<?>> BUILDING = new ArrayList<>();

    public static final DeferredItem<Item> SOUL_IRON_INGOT = material("soul_iron_ingot", Rarity.COMMON);
    public static final DeferredItem<Item> FOCUS_LENS = material("focus_lens", Rarity.COMMON);
    public static final DeferredItem<Item> ARCANA_COIL = material("arcana_coil", Rarity.COMMON);
    public static final DeferredItem<Item> REGULATOR = material("regulator", Rarity.UNCOMMON);
    /** Only comes out of a working Arcana Extractor. */
    public static final DeferredItem<Item> LEYLINE_SHARD = material("leyline_shard", Rarity.RARE);

    public static final DeferredBlock<Block> SOUL_IRON_CASING = MachineContent.BLOCKS.registerSimpleBlock("soul_iron_casing", MachineContent.machine());
    /** Its hardness as a hull is in the hull_hardness data map. */
    public static final DeferredBlock<Block> WARPLATE = MachineContent.BLOCKS.registerSimpleBlock("warplate", MachineContent.machine().strength(6f, 1200f));
    public static final DeferredBlock<StairBlock> WARPLATE_STAIRS = MachineContent.BLOCKS.register("warplate_stairs",
            () -> new StairBlock(WARPLATE.get().defaultBlockState(), MachineContent.machine().strength(6f, 1200f)));
    public static final DeferredBlock<SlabBlock> WARPLATE_SLAB = MachineContent.BLOCKS.register("warplate_slab",
            () -> new SlabBlock(MachineContent.machine().strength(6f, 1200f)));
    public static final DeferredBlock<ConduitPlateBlock> CONDUIT_PLATE = MachineContent.BLOCKS.register("conduit_plate",
            () -> new ConduitPlateBlock(MachineContent.machine().lightLevel(s -> s.getValue(ConduitPlateBlock.LIT) ? 7 : 0)));
    public static final DeferredBlock<TransparentBlock> ARCANA_GLASS = MachineContent.BLOCKS.register("arcana_glass",
            () -> new TransparentBlock(MachineContent.machine().strength(2f, 12f).sound(SoundType.GLASS).noOcclusion()
                    .isValidSpawn((s, l, p, e) -> false).isRedstoneConductor((s, l, p) -> false)
                    .isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false)));

    public static final DeferredBlock<Block> SOUL_IRON_PANEL = MachineContent.BLOCKS.registerSimpleBlock("soul_iron_panel", MachineContent.machine());
    public static final DeferredBlock<StairBlock> SOUL_IRON_STAIRS = MachineContent.BLOCKS.register("soul_iron_stairs",
            () -> new StairBlock(SOUL_IRON_PANEL.get().defaultBlockState(), MachineContent.machine()));
    public static final DeferredBlock<SlabBlock> SOUL_IRON_SLAB = MachineContent.BLOCKS.register("soul_iron_slab", () -> new SlabBlock(MachineContent.machine()));
    public static final DeferredBlock<WaterloggedTransparentBlock> SOUL_IRON_GRATE = MachineContent.BLOCKS.register("soul_iron_grate",
            () -> new WaterloggedTransparentBlock(grate()));
    public static final DeferredBlock<Block> SOUL_IRON_LAMP = MachineContent.BLOCKS.registerSimpleBlock("soul_iron_lamp", MachineContent.machine().lightLevel(s -> 15));

    static {
        for (DeferredBlock<?> block : List.of(SOUL_IRON_CASING, WARPLATE, WARPLATE_STAIRS, WARPLATE_SLAB, CONDUIT_PLATE, ARCANA_GLASS, SOUL_IRON_PANEL,
                SOUL_IRON_STAIRS, SOUL_IRON_SLAB, SOUL_IRON_GRATE, SOUL_IRON_LAMP)) {
            BUILDING.add(MachineContent.item(block));
        }
    }

    private MagitekContent() {}

    private static DeferredItem<Item> material(String name, Rarity rarity) {
        DeferredItem<Item> item = ModItems.ITEMS.register(name, () -> new DescribedItem(new Item.Properties().rarity(rarity)));
        MATERIALS.add(item);
        return item;
    }

    private static BlockBehaviour.Properties grate() {
        return MachineContent.machine().noOcclusion().isValidSpawn((s, l, p, e) -> false).isRedstoneConductor((s, l, p) -> false)
                .isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false);
    }

    /** Call before MachineContent and ModItems register, so that everything above is in their lists. */
    public static void register(IEventBus modBus) {
        modBus.addListener(MagitekContent::addToCreativeTabs);
    }

    private static void addToCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) MATERIALS.forEach(event::accept);
        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) BUILDING.forEach(event::accept);
    }
}
