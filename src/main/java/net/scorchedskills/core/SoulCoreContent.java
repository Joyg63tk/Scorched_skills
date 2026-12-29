package net.scorchedskills.core;

import com.mojang.serialization.Codec;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SoundType;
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
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.compat.create.CreateContent;
import net.scorchedskills.item.ModItems;
import net.scorchedskills.machine.MachineContent;

import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Supplier;

/** Everything the Soul Core adds to the game: the block, its upgrades, the Soul Link and liquid Arcana. */
public final class SoulCoreContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ScorchedSkills.MODID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ScorchedSkills.MODID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ScorchedSkills.MODID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, ScorchedSkills.MODID);
    private static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, ScorchedSkills.MODID);
    private static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, ScorchedSkills.MODID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPES = DeferredRegister.create(Registries.RECIPE_SERIALIZER, ScorchedSkills.MODID);
    private static final DeferredRegister<FluidType> FLUID_TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, ScorchedSkills.MODID);

    /** Hardness of a block as a hull, for blocks whose own hardness does not fit how tough they should be. */
    public static final DataMapType<Block, Float> HULL_HARDNESS =
            DataMapType.builder(ScorchedSkills.id("hull_hardness"), Registries.BLOCK, Codec.floatRange(0f, HullDamage.MAX_HARDNESS)).build();

    public static final Supplier<DataComponentType<CoreState>> CORE_STATE = COMPONENTS.registerComponentType("core_state",
            b -> b.persistent(CoreState.CODEC).networkSynchronized(CoreState.STREAM_CODEC));
    /** The core a Soul Link is bound to. */
    public static final Supplier<DataComponentType<UUID>> BOUND_CORE = COMPONENTS.registerComponentType("bound_core",
            b -> b.persistent(UUIDUtil.CODEC).networkSynchronized(UUIDUtil.STREAM_CODEC));

    public static final DeferredBlock<SoulCoreBlock> SOUL_CORE = BLOCKS.register("soul_core",
            () -> new SoulCoreBlock(CoreTier.MARK_1, core()));
    public static final DeferredBlock<SoulCoreBlock> SOUL_CORE_MARK_2 = BLOCKS.register("soul_core_mark_2",
            () -> new SoulCoreBlock(CoreTier.MARK_2, core()));
    public static final DeferredBlock<SoulCoreBlock> SOUL_CORE_MARK_3 = BLOCKS.register("soul_core_mark_3",
            () -> new SoulCoreBlock(CoreTier.MARK_3, core()));
    public static final DeferredItem<BlockItem> SOUL_CORE_ITEM = coreItem(SOUL_CORE, Rarity.RARE);
    public static final DeferredItem<BlockItem> SOUL_CORE_MARK_2_ITEM = coreItem(SOUL_CORE_MARK_2, Rarity.RARE);
    public static final DeferredItem<BlockItem> SOUL_CORE_MARK_3_ITEM = coreItem(SOUL_CORE_MARK_3, Rarity.EPIC);
    public static final Supplier<BlockEntityType<SoulCoreBlockEntity>> SOUL_CORE_ENTITY = BLOCK_ENTITIES.register("soul_core",
            () -> BlockEntityType.Builder.of(SoulCoreContent::soulCoreEntity, SOUL_CORE.get(), SOUL_CORE_MARK_2.get(), SOUL_CORE_MARK_3.get()).build(null));
    public static final Supplier<MenuType<SoulCoreMenu>> SOUL_CORE_MENU = MENUS.register("soul_core",
            () -> new MenuType<>(SoulCoreMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final Supplier<EntityType<AttackTarget>> ATTACK_TARGET = ENTITIES.register("attack_target",
            () -> EntityType.Builder.<AttackTarget>of(AttackTarget::new, MobCategory.MISC).sized(1f, 1f).eyeHeight(0.5f)
                    .noSave().noSummon().fireImmune().clientTrackingRange(4).build("attack_target"));

    public static final Supplier<RecipeSerializer<CoreTierRecipe>> CORE_TIER_RECIPE = RECIPES.register("soul_core_tier", CoreTierRecipe.Serializer::new);

    public static final DeferredItem<SoulLinkItem> SOUL_LINK = ModItems.ITEMS.register("soul_link",
            () -> new SoulLinkItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final DeferredItem<CoreUpgradeItem> EFFICIENCY_UPGRADE = upgrade(CoreUpgrade.EFFICIENCY);
    /** Only craftable and in the creative menu with Create, which it is for. */
    public static final DeferredItem<CoreUpgradeItem> SUPERHEAT_UPGRADE = upgrade(CoreUpgrade.SUPERHEAT);
    public static final DeferredItem<CoreUpgradeItem> LINK_UPGRADE = upgrade(CoreUpgrade.LINK);
    public static final DeferredItem<CoreUpgradeItem> CAPACITY_UPGRADE = upgrade(CoreUpgrade.CAPACITY);
    public static final DeferredItem<CoreUpgradeItem> REPAIR_UPGRADE = upgrade(CoreUpgrade.REPAIR);
    public static final DeferredItem<CoreUpgradeItem> ARMOR_UPGRADE = upgrade(CoreUpgrade.ARMOR);

    public static final Supplier<FluidType> LIQUID_ARCANA_TYPE = FLUID_TYPES.register("liquid_arcana",
            () -> new FluidType(FluidType.Properties.create().lightLevel(10).viscosity(1500).rarity(Rarity.UNCOMMON)));
    public static final Supplier<FlowingFluid> LIQUID_ARCANA = FLUIDS.register("liquid_arcana", () -> new BaseFlowingFluid.Source(fluid()));
    public static final Supplier<FlowingFluid> FLOWING_LIQUID_ARCANA = FLUIDS.register("flowing_liquid_arcana", () -> new BaseFlowingFluid.Flowing(fluid()));
    public static final DeferredBlock<LiquidBlock> LIQUID_ARCANA_BLOCK = BLOCKS.register("liquid_arcana",
            () -> new LiquidBlock(LIQUID_ARCANA.get(), BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).mapColor(MapColor.COLOR_PURPLE).lightLevel(s -> 10)));
    public static final DeferredItem<BucketItem> LIQUID_ARCANA_BUCKET = ModItems.ITEMS.register("liquid_arcana_bucket",
            () -> new BucketItem(LIQUID_ARCANA.get(), new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));

    private SoulCoreContent() {}

    private static BlockBehaviour.Properties core() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(5f, 1200f)
                .requiresCorrectToolForDrops().sound(SoundType.NETHERITE_BLOCK).lightLevel(s -> s.getValue(SoulCoreBlock.LIT) ? 12 : 0).noOcclusion();
    }

    private static DeferredItem<BlockItem> coreItem(DeferredBlock<SoulCoreBlock> block, Rarity rarity) {
        return ModItems.ITEMS.register(block.getId().getPath(), () -> new BlockItem(block.get(), new Item.Properties().stacksTo(1).rarity(rarity)) {
            @Override
            public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
                super.appendHoverText(stack, context, lines, flag);
                CoreTier tier = block.get().tier();
                if (!SkillsConfig.SPEC.isLoaded()) return;
                if (tier.output() > 0) lines.add(Component.translatable("gui.scorched_skills.core.tier_output", number(tier.output())).withStyle(ChatFormatting.GRAY));
                lines.add(Component.translatable("gui.scorched_skills.core.tier_health", number(tier.health())).withStyle(ChatFormatting.GRAY));
            }
        });
    }

    /** Without the ".0" of whole numbers. */
    static String number(float value) {
        return value == Math.round(value) ? Integer.toString(Math.round(value)) : String.format(Locale.ROOT, "%.1f", value);
    }

    static SoulCoreBlockEntity soulCoreEntity(BlockPos pos, BlockState state) {
        return MachineContent.CREATE ? CreateContent.soulCoreEntity(pos, state) : new SoulCoreBlockEntity(pos, state);
    }

    private static DeferredItem<CoreUpgradeItem> upgrade(CoreUpgrade type) {
        return ModItems.ITEMS.register(type.getSerializedName() + "_upgrade",
                () -> new CoreUpgradeItem(type, new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));
    }

    private static BaseFlowingFluid.Properties fluid() {
        return new BaseFlowingFluid.Properties(LIQUID_ARCANA_TYPE, LIQUID_ARCANA, FLOWING_LIQUID_ARCANA)
                .block(LIQUID_ARCANA_BLOCK).bucket(LIQUID_ARCANA_BUCKET);
    }

    /** Call before ModItems registers, so that the items above are in its list. */
    public static void register(IEventBus modBus) {
        for (DeferredRegister<?> r : List.of(COMPONENTS, FLUID_TYPES, FLUIDS, BLOCKS, BLOCK_ENTITIES, ENTITIES, MENUS, RECIPES)) r.register(modBus);
        modBus.addListener(SoulCoreContent::addAttributes);
        modBus.addListener(SoulCoreContent::addCapabilities);
        modBus.addListener(SoulCoreContent::addDataMaps);
        modBus.addListener(SoulCoreContent::addToCreativeTabs);
    }

    private static void addAttributes(EntityAttributeCreationEvent event) {
        event.put(ATTACK_TARGET.get(), LivingEntity.createLivingAttributes().build());
    }

    private static void addCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, SOUL_CORE_ENTITY.get(), (core, side) -> core.fuelInput());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, SOUL_CORE_ENTITY.get(), (core, side) -> core.liquidInput());
    }

    private static void addDataMaps(RegisterDataMapTypesEvent event) {
        event.register(HULL_HARDNESS);
    }

    private static void addToCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(SOUL_CORE_ITEM);
            event.accept(SOUL_CORE_MARK_2_ITEM);
            event.accept(SOUL_CORE_MARK_3_ITEM);
        }
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(SOUL_LINK);
            event.accept(LIQUID_ARCANA_BUCKET);
        }
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            for (DeferredItem<?> item : List.of(EFFICIENCY_UPGRADE, LINK_UPGRADE, CAPACITY_UPGRADE, REPAIR_UPGRADE, ARMOR_UPGRADE)) event.accept(item);
        }
    }
}
