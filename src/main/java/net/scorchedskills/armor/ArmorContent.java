package net.scorchedskills.armor;

import com.hollingsworth.arsnouveau.api.perk.PerkSlot;
import com.hollingsworth.arsnouveau.api.registry.PerkRegistry;
import com.hollingsworth.arsnouveau.common.items.data.ArmorPerkHolder;
import com.hollingsworth.arsnouveau.setup.registry.DataComponentRegistry;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.item.ModItems;
import net.scorchedskills.material.MagitekContent;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** The elemental armor sets, made from ExoSuit pieces. */
public final class ArmorContent {
    private static final DeferredRegister<ArmorMaterial> MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, ScorchedSkills.MODID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ScorchedSkills.MODID);
    /** As durable as netherite. */
    private static final int DURABILITY = 37;

    private static final Holder<ArmorMaterial> PALADIN = material(ArmorSet.PALADIN, 4, 9, 7, 4, 3);
    private static final Holder<ArmorMaterial> STOKER = material(ArmorSet.STOKER, 3, 8, 6, 3, 2.5f);
    private static final Holder<ArmorMaterial> STORMRIDER = material(ArmorSet.STORMRIDER, 3, 7, 5, 3, 2);

    public static final DeferredItem<Item> VIGIL_HELM = armor("vigil_helm", ArmorSet.PALADIN, PALADIN, ArmorItem.Type.HELMET);
    public static final DeferredItem<Item> BULWARK_PLATE = armor("bulwark_plate", ArmorSet.PALADIN, PALADIN, ArmorItem.Type.CHESTPLATE);
    public static final DeferredItem<Item> OATH_GREAVES = armor("oath_greaves", ArmorSet.PALADIN, PALADIN, ArmorItem.Type.LEGGINGS);
    public static final DeferredItem<Item> PILGRIM_SABATONS = armor("pilgrim_sabatons", ArmorSet.PALADIN, PALADIN, ArmorItem.Type.BOOTS);
    public static final DeferredItem<Item> OATH_RING = curio("oath_ring", ArmorSet.PALADIN, SetPiece.Part.RING);
    public static final DeferredItem<Item> SWORN_SEAL = curio("sworn_seal", ArmorSet.PALADIN, SetPiece.Part.TRINKET);

    public static final DeferredItem<Item> FURNACE_MASK = armor("furnace_mask", ArmorSet.STOKER, STOKER, ArmorItem.Type.HELMET);
    public static final DeferredItem<Item> BOILER_CUIRASS = armor("boiler_cuirass", ArmorSet.STOKER, STOKER, ArmorItem.Type.CHESTPLATE);
    public static final DeferredItem<Item> ASBESTOS_CHAPS = armor("asbestos_chaps", ArmorSet.STOKER, STOKER, ArmorItem.Type.LEGGINGS);
    public static final DeferredItem<Item> HOT_SOLES = armor("hot_soles", ArmorSet.STOKER, STOKER, ArmorItem.Type.BOOTS);
    public static final DeferredItem<Item> CINDER_RING = curio("cinder_ring", ArmorSet.STOKER, SetPiece.Part.RING);
    public static final DeferredItem<Item> PILOT_LIGHT = curio("pilot_light", ArmorSet.STOKER, SetPiece.Part.TRINKET);

    public static final DeferredItem<Item> WEATHERVANE_GOGGLES = armor("weathervane_goggles", ArmorSet.STORMRIDER, STORMRIDER, ArmorItem.Type.HELMET);
    public static final DeferredItem<Item> DYNAMO_VEST = armor("dynamo_vest", ArmorSet.STORMRIDER, STORMRIDER, ArmorItem.Type.CHESTPLATE);
    public static final DeferredItem<Item> LIVE_WIRE_CHAPS = armor("live_wire_chaps", ArmorSet.STORMRIDER, STORMRIDER, ArmorItem.Type.LEGGINGS);
    public static final DeferredItem<Item> SPRING_HEELS = armor("spring_heels", ArmorSet.STORMRIDER, STORMRIDER, ArmorItem.Type.BOOTS);
    public static final DeferredItem<Item> COPPER_BAND = curio("copper_band", ArmorSet.STORMRIDER, SetPiece.Part.RING);
    public static final DeferredItem<Item> STATIC_CELL = curio("static_cell", ArmorSet.STORMRIDER, SetPiece.Part.TRINKET);

    /** Every piece, in the order of the creative tab: six of each set. */
    public static final List<DeferredItem<Item>> PIECES = List.of(VIGIL_HELM, BULWARK_PLATE, OATH_GREAVES, PILGRIM_SABATONS, OATH_RING, SWORN_SEAL,
            FURNACE_MASK, BOILER_CUIRASS, ASBESTOS_CHAPS, HOT_SOLES, CINDER_RING, PILOT_LIGHT,
            WEATHERVANE_GOGGLES, DYNAMO_VEST, LIVE_WIRE_CHAPS, SPRING_HEELS, COPPER_BAND, STATIC_CELL);

    public static final Supplier<EntityType<Aegis>> AEGIS = ENTITIES.register("aegis", () -> EntityType.Builder.<Aegis>of(Aegis::new, MobCategory.MISC)
            .sized(0.5f, 0.5f).noSave().noSummon().fireImmune().clientTrackingRange(6).updateInterval(1).build("aegis"));

    private ArmorContent() {}

    private static Holder<ArmorMaterial> material(ArmorSet set, int helmet, int chestplate, int leggings, int boots, float toughness) {
        return MATERIALS.register(set.id(), () -> new ArmorMaterial(
                Map.of(ArmorItem.Type.HELMET, helmet, ArmorItem.Type.CHESTPLATE, chestplate, ArmorItem.Type.LEGGINGS, leggings,
                        ArmorItem.Type.BOOTS, boots, ArmorItem.Type.BODY, chestplate),
                15, SoundEvents.ARMOR_EQUIP_NETHERITE, () -> Ingredient.of(MagitekContent.SOUL_IRON_INGOT.get()),
                List.of(new ArmorMaterial.Layer(ScorchedSkills.id(set.id()))), toughness, 0));
    }

    private static DeferredItem<Item> armor(String name, ArmorSet set, Holder<ArmorMaterial> material, ArmorItem.Type type) {
        return ModItems.ITEMS.register(name, () -> new SetArmorItem(set, material, type, new Item.Properties()
                .durability(type.getDurability(DURABILITY)).rarity(Rarity.EPIC).component(DataComponentRegistry.ARMOR_PERKS, new ArmorPerkHolder().setTier(2))));
    }

    private static DeferredItem<Item> curio(String name, ArmorSet set, SetPiece.Part part) {
        return ModItems.ITEMS.register(name, () -> new SetCurioItem(set, part, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
    }

    public static void register(IEventBus modBus) {
        MATERIALS.register(modBus);
        ENTITIES.register(modBus);
        modBus.addListener(ArmorContent::addToCreativeTabs);
        modBus.addListener(ArmorContent::giveThreadSlots);
    }

    /** One thread slot per armor piece, of level 3 on the chestplate and level 2 on the others. */
    private static void giveThreadSlots(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> PIECES.forEach(piece -> {
            if (!(piece.get() instanceof SetArmorItem armor)) return;
            List<PerkSlot> slots = List.of(armor.part() == SetPiece.Part.CHESTPLATE ? PerkSlot.THREE : PerkSlot.TWO);
            // Ars Nouveau looks them up by tier. The pieces start at the highest, so that its upgrades are not wasted on them.
            PerkRegistry.registerPerkProvider(armor, List.of(slots, slots, slots));
        }));
    }

    private static void addToCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) PIECES.forEach(event::accept);
    }
}
