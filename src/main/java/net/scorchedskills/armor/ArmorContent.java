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
    private static final Holder<ArmorMaterial> DRAGOON = material(ArmorSet.DRAGOON, 3, 8, 6, 3, 2.5f);
    private static final Holder<ArmorMaterial> STORMRIDER = material(ArmorSet.STORMRIDER, 3, 7, 5, 3, 2);
    private static final Holder<ArmorMaterial> FROST_WITCH = material(ArmorSet.FROST_WITCH, 3, 7, 5, 3, 2);
    private static final Holder<ArmorMaterial> PLAGUE_DOCTOR = material(ArmorSet.PLAGUE_DOCTOR, 3, 8, 6, 3, 2.5f);
    private static final Holder<ArmorMaterial> HEXSLINGER = material(ArmorSet.HEXSLINGER, 3, 7, 5, 3, 2);

    public static final DeferredItem<Item> VIGIL_HELM = armor("vigil_helm", ArmorSet.PALADIN, PALADIN, ArmorItem.Type.HELMET);
    public static final DeferredItem<Item> BULWARK_PLATE = armor("bulwark_plate", ArmorSet.PALADIN, PALADIN, ArmorItem.Type.CHESTPLATE);
    public static final DeferredItem<Item> OATH_GREAVES = armor("oath_greaves", ArmorSet.PALADIN, PALADIN, ArmorItem.Type.LEGGINGS);
    public static final DeferredItem<Item> PILGRIM_SABATONS = armor("pilgrim_sabatons", ArmorSet.PALADIN, PALADIN, ArmorItem.Type.BOOTS);
    public static final DeferredItem<Item> OATH_RING = curio("oath_ring", ArmorSet.PALADIN, SetPiece.Part.RING);
    public static final DeferredItem<Item> SWORN_SEAL = curio("sworn_seal", ArmorSet.PALADIN, SetPiece.Part.TRINKET);

    public static final DeferredItem<Item> DRAKE_HELM = armor("drake_helm", ArmorSet.DRAGOON, DRAGOON, ArmorItem.Type.HELMET);
    public static final DeferredItem<Item> FURNACEHEART_CUIRASS = armor("furnaceheart_cuirass", ArmorSet.DRAGOON, DRAGOON, ArmorItem.Type.CHESTPLATE);
    public static final DeferredItem<Item> DRAKESCALE_GREAVES = armor("drakescale_greaves", ArmorSet.DRAGOON, DRAGOON, ArmorItem.Type.LEGGINGS);
    public static final DeferredItem<Item> TALON_BOOTS = armor("talon_boots", ArmorSet.DRAGOON, DRAGOON, ArmorItem.Type.BOOTS);
    public static final DeferredItem<Item> CINDER_RING = curio("cinder_ring", ArmorSet.DRAGOON, SetPiece.Part.RING);
    public static final DeferredItem<Item> PILOT_LIGHT = curio("pilot_light", ArmorSet.DRAGOON, SetPiece.Part.TRINKET);

    public static final DeferredItem<Item> STORM_KABUTO = armor("storm_kabuto", ArmorSet.STORMRIDER, STORMRIDER, ArmorItem.Type.HELMET);
    public static final DeferredItem<Item> DYNAMO_DOMARU = armor("dynamo_domaru", ArmorSet.STORMRIDER, STORMRIDER, ArmorItem.Type.CHESTPLATE);
    public static final DeferredItem<Item> LIVE_WIRE_HAIDATE = armor("live_wire_haidate", ArmorSet.STORMRIDER, STORMRIDER, ArmorItem.Type.LEGGINGS);
    public static final DeferredItem<Item> SPRING_GETA = armor("spring_geta", ArmorSet.STORMRIDER, STORMRIDER, ArmorItem.Type.BOOTS);
    public static final DeferredItem<Item> COPPER_BAND = curio("copper_band", ArmorSet.STORMRIDER, SetPiece.Part.RING);
    public static final DeferredItem<Item> STATIC_CELL = curio("static_cell", ArmorSet.STORMRIDER, SetPiece.Part.TRINKET);

    public static final DeferredItem<Item> RIME_SKULL = armor("rime_skull", ArmorSet.FROST_WITCH, FROST_WITCH, ArmorItem.Type.HELMET);
    public static final DeferredItem<Item> FROSTFUR_ROBE = armor("frostfur_robe", ArmorSet.FROST_WITCH, FROST_WITCH, ArmorItem.Type.CHESTPLATE);
    public static final DeferredItem<Item> FROSTBOUND_WRAPS = armor("frostbound_wraps", ArmorSet.FROST_WITCH, FROST_WITCH, ArmorItem.Type.LEGGINGS);
    public static final DeferredItem<Item> SNOWSTEP_BOOTS = armor("snowstep_boots", ArmorSet.FROST_WITCH, FROST_WITCH, ArmorItem.Type.BOOTS);
    public static final DeferredItem<Item> ANTLER_BAND = curio("antler_band", ArmorSet.FROST_WITCH, SetPiece.Part.RING);
    public static final DeferredItem<Item> BONE_CHARM = curio("bone_charm", ArmorSet.FROST_WITCH, SetPiece.Part.TRINKET);

    public static final DeferredItem<Item> BEAKED_MASK = armor("beaked_mask", ArmorSet.PLAGUE_DOCTOR, PLAGUE_DOCTOR, ArmorItem.Type.HELMET);
    public static final DeferredItem<Item> APOTHECARY_COAT = armor("apothecary_coat", ArmorSet.PLAGUE_DOCTOR, PLAGUE_DOCTOR, ArmorItem.Type.CHESTPLATE);
    public static final DeferredItem<Item> WAXED_BREECHES = armor("waxed_breeches", ArmorSet.PLAGUE_DOCTOR, PLAGUE_DOCTOR, ArmorItem.Type.LEGGINGS);
    public static final DeferredItem<Item> GRAVEDIGGER_BOOTS = armor("gravedigger_boots", ArmorSet.PLAGUE_DOCTOR, PLAGUE_DOCTOR, ArmorItem.Type.BOOTS);
    public static final DeferredItem<Item> VECTOR_RING = curio("vector_ring", ArmorSet.PLAGUE_DOCTOR, SetPiece.Part.RING);
    public static final DeferredItem<Item> LEECH_JAR = curio("leech_jar", ArmorSet.PLAGUE_DOCTOR, SetPiece.Part.TRINKET);

    public static final DeferredItem<Item> SEERS_BRIM = armor("seers_brim", ArmorSet.HEXSLINGER, HEXSLINGER, ArmorItem.Type.HELMET);
    public static final DeferredItem<Item> GUNSLINGERS_MANTLE = armor("gunslingers_mantle", ArmorSet.HEXSLINGER, HEXSLINGER, ArmorItem.Type.CHESTPLATE);
    public static final DeferredItem<Item> WARDED_CHAPS = armor("warded_chaps", ArmorSet.HEXSLINGER, HEXSLINGER, ArmorItem.Type.LEGGINGS);
    public static final DeferredItem<Item> LIGHTFOOT_BOOTS = armor("lightfoot_boots", ArmorSet.HEXSLINGER, HEXSLINGER, ArmorItem.Type.BOOTS);
    public static final DeferredItem<Item> CARTRIDGE_RING = curio("cartridge_ring", ArmorSet.HEXSLINGER, SetPiece.Part.RING);
    public static final DeferredItem<Item> SOUL_VIAL = curio("soul_vial", ArmorSet.HEXSLINGER, SetPiece.Part.TRINKET);

    /** Every piece, in the order of the creative tab: six of each set. */
    public static final List<DeferredItem<Item>> PIECES = List.of(VIGIL_HELM, BULWARK_PLATE, OATH_GREAVES, PILGRIM_SABATONS, OATH_RING, SWORN_SEAL,
            DRAKE_HELM, FURNACEHEART_CUIRASS, DRAKESCALE_GREAVES, TALON_BOOTS, CINDER_RING, PILOT_LIGHT,
            STORM_KABUTO, DYNAMO_DOMARU, LIVE_WIRE_HAIDATE, SPRING_GETA, COPPER_BAND, STATIC_CELL,
            RIME_SKULL, FROSTFUR_ROBE, FROSTBOUND_WRAPS, SNOWSTEP_BOOTS, ANTLER_BAND, BONE_CHARM,
            BEAKED_MASK, APOTHECARY_COAT, WAXED_BREECHES, GRAVEDIGGER_BOOTS, VECTOR_RING, LEECH_JAR,
            SEERS_BRIM, GUNSLINGERS_MANTLE, WARDED_CHAPS, LIGHTFOOT_BOOTS, CARTRIDGE_RING, SOUL_VIAL);

    public static final Supplier<EntityType<Aegis>> AEGIS = ENTITIES.register("aegis", () -> EntityType.Builder.<Aegis>of(Aegis::new, MobCategory.MISC)
            .sized(0.5f, 0.5f).noSave().noSummon().fireImmune().clientTrackingRange(6).updateInterval(1).build("aegis"));
    public static final Supplier<EntityType<Miasma>> MIASMA = ENTITIES.register("miasma", () -> EntityType.Builder.<Miasma>of(Miasma::new, MobCategory.MISC)
            .sized(0.5f, 0.5f).noSave().noSummon().fireImmune().clientTrackingRange(6).updateInterval(20).build("miasma"));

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
