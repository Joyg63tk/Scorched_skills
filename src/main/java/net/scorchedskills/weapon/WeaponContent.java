package net.scorchedskills.weapon;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.compat.create.CreateContent;
import net.scorchedskills.machine.MachineContent;

import java.util.function.Supplier;

/** Weapons mounted on vehicles and bases, and the seat they are controlled from. */
public final class WeaponContent {
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ScorchedSkills.MODID);

    public static final DeferredBlock<RepeaterBlock> REPEATER = MachineContent.BLOCKS.register("soul_repeater",
            () -> new RepeaterBlock(MachineContent.machine().noOcclusion().lightLevel(MachineContent.litLevel(7))));
    public static final DeferredBlock<LanceBlock> LANCE = MachineContent.BLOCKS.register("arcana_lance",
            () -> new LanceBlock(MachineContent.machine().noOcclusion().lightLevel(MachineContent.litLevel(7))));
    public static final DeferredBlock<MortarBlock> MORTAR = MachineContent.BLOCKS.register("gravity_mortar",
            () -> new MortarBlock(MachineContent.machine().noOcclusion().lightLevel(MachineContent.litLevel(7))));
    public static final DeferredBlock<FireControlBlock> FIRE_CONTROL = MachineContent.BLOCKS.register("fire_control",
            () -> new FireControlBlock(MachineContent.machine().noOcclusion().lightLevel(MachineContent.litLevel(5))));
    public static final DeferredItem<BlockItem> REPEATER_ITEM = MachineContent.item(REPEATER);
    public static final DeferredItem<BlockItem> LANCE_ITEM = MachineContent.item(LANCE);
    public static final DeferredItem<BlockItem> MORTAR_ITEM = MachineContent.item(MORTAR);
    public static final DeferredItem<BlockItem> FIRE_CONTROL_ITEM = MachineContent.item(FIRE_CONTROL);
    public static final Supplier<BlockEntityType<RepeaterBlockEntity>> REPEATER_ENTITY = MachineContent.BLOCK_ENTITIES.register("soul_repeater",
            () -> BlockEntityType.Builder.of(WeaponContent::repeaterEntity, REPEATER.get()).build(null));
    public static final Supplier<BlockEntityType<LanceBlockEntity>> LANCE_ENTITY = MachineContent.BLOCK_ENTITIES.register("arcana_lance",
            () -> BlockEntityType.Builder.of(WeaponContent::lanceEntity, LANCE.get()).build(null));
    public static final Supplier<BlockEntityType<MortarBlockEntity>> MORTAR_ENTITY = MachineContent.BLOCK_ENTITIES.register("gravity_mortar",
            () -> BlockEntityType.Builder.of(WeaponContent::mortarEntity, MORTAR.get()).build(null));
    public static final Supplier<BlockEntityType<FireControlBlockEntity>> FIRE_CONTROL_ENTITY = MachineContent.BLOCK_ENTITIES.register("fire_control",
            () -> BlockEntityType.Builder.of(WeaponContent::fireControlEntity, FIRE_CONTROL.get()).build(null));

    public static final Supplier<EntityType<GunnerSeat>> GUNNER_SEAT = ENTITIES.register("gunner_seat", () -> EntityType.Builder.<GunnerSeat>of(GunnerSeat::new, MobCategory.MISC)
            .sized(0.25f, 0.35f).noSave().noSummon().fireImmune().clientTrackingRange(8).updateInterval(20).build("gunner_seat"));
    public static final Supplier<EntityType<MortarShell>> MORTAR_SHELL = ENTITIES.register("mortar_shell", () -> EntityType.Builder.<MortarShell>of(MortarShell::new, MobCategory.MISC)
            .sized(0.6f, 0.6f).noSave().noSummon().fireImmune().clientTrackingRange(8).updateInterval(2).build("mortar_shell"));

    private WeaponContent() {}

    static RepeaterBlockEntity repeaterEntity(BlockPos pos, BlockState state) {
        return MachineContent.CREATE ? CreateContent.repeaterEntity(pos, state) : new RepeaterBlockEntity(pos, state);
    }

    static LanceBlockEntity lanceEntity(BlockPos pos, BlockState state) {
        return MachineContent.CREATE ? CreateContent.lanceEntity(pos, state) : new LanceBlockEntity(pos, state);
    }

    static MortarBlockEntity mortarEntity(BlockPos pos, BlockState state) {
        return MachineContent.CREATE ? CreateContent.mortarEntity(pos, state) : new MortarBlockEntity(pos, state);
    }

    static FireControlBlockEntity fireControlEntity(BlockPos pos, BlockState state) {
        return MachineContent.CREATE ? CreateContent.fireControlEntity(pos, state) : new FireControlBlockEntity(pos, state);
    }

    /** Call before MachineContent and ModItems register, so that the blocks and items above are in their lists. */
    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        modBus.addListener(WeaponContent::addToCreativeTabs);
    }

    private static void addToCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeModeTabs.FUNCTIONAL_BLOCKS) return;
        event.accept(FIRE_CONTROL_ITEM);
        event.accept(REPEATER_ITEM);
        event.accept(LANCE_ITEM);
        event.accept(MORTAR_ITEM);
    }
}
