package net.scorchedskills.scope;

import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.scorchedskills.item.ModItems;
import top.ribs.scguns.common.Attachments;

/** Each scope zooms and handles like the Scorched Guns scope it is made from. */
public final class ScopeContent {
    public static final DeferredItem<VisionScopeItem> SEEKER_SCOPE = ModItems.ITEMS.register("seeker_scope",
            () -> new VisionScopeItem(Vision.HIGHLIGHT, Attachments.LONG_SCOPE, new Item.Properties().durability(1600).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<VisionScopeItem> NIGHTWATCH_SCOPE = ModItems.ITEMS.register("nightwatch_scope",
            () -> new VisionScopeItem(Vision.NIGHT, Attachments.MEDIUM_SCOPE, new Item.Properties().durability(1400).rarity(Rarity.UNCOMMON)));

    private ScopeContent() {}

    /** Call before ModItems registers. */
    public static void register(IEventBus modBus) {
        modBus.addListener(ScopeContent::addToCreativeTabs);
    }

    private static void addToCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeModeTabs.COMBAT) return;
        event.accept(SEEKER_SCOPE);
        event.accept(NIGHTWATCH_SCOPE);
    }
}
