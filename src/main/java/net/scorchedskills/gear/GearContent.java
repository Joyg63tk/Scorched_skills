package net.scorchedskills.gear;

import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.element.ElementAttributes;
import net.scorchedskills.item.ModItems;

import java.util.List;

/**
 * Magitek gear that a player carries and that runs on their mana: three guns without ammo (their stats are in
 * data/scorched_skills/guns, their mana per round in the data map mana_guns) and a core for the ExoSuit.
 */
public final class GearContent {
    /** Holy damage of each Covenant hit on top of the bullet, and what it heals allies by. */
    private static final double COVENANT_HOLY = 4;

    /** Heavy revolver whose bolts build up Wither. */
    public static final DeferredItem<Item> VESPER = ModItems.ITEMS.register("vesper",
            () -> ScorchedGunsCompat.newGun(gun(1000), "vesper"));
    /** Lever-action rifle that harms the undead and heals allies. */
    public static final DeferredItem<Item> COVENANT = ModItems.ITEMS.register("covenant",
            () -> ScorchedGunsCompat.newGun(gun(1200).attributes(ItemAttributeModifiers.builder().add(ElementAttributes.HOLY_DAMAGE,
                    new AttributeModifier(ScorchedSkills.id("covenant"), COVENANT_HOLY, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND).build()), "covenant"));
    /** Charge launcher whose bolts melt armor. */
    public static final DeferredItem<Item> RELIQUARY = ModItems.ITEMS.register("reliquary",
            () -> ScorchedGunsCompat.newGun(gun(800), "reliquary"));

    public static final DeferredItem<Item> SOUL_EXO_SUIT_CORE = ModItems.ITEMS.register("soul_exo_suit_core",
            () -> new SoulExoSuitCoreItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    /** What the guns above are loaded with. Players never get it: it only gives their ammo a name and an icon. */
    public static final DeferredItem<Item> MANA_CHARGE = ModItems.ITEMS.registerSimpleItem("mana_charge");

    private GearContent() {}

    private static Item.Properties gun(int durability) {
        return new Item.Properties().stacksTo(1).durability(durability).rarity(Rarity.RARE);
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(GearContent::addToCreativeTabs);
        modBus.addListener(SoulExoSuitCoreItem::registerCapability);
    }

    private static void addToCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) List.of(VESPER, COVENANT, RELIQUARY, SOUL_EXO_SUIT_CORE).forEach(event::accept);
    }
}
