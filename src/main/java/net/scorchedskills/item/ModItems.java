package net.scorchedskills.item;

import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.scorchedskills.ScorchedSkills;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ScorchedSkills.MODID);

    public static final DeferredItem<ArcanaGemItem> ARCANA_GEM = ITEMS.register("arcana_gem",
            () -> new ArcanaGemItem(new Item.Properties().rarity(Rarity.UNCOMMON)));

    private ModItems() {}

    public static void addToCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) event.accept(ARCANA_GEM);
    }
}
