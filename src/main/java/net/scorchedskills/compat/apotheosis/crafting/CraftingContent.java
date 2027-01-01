package net.scorchedskills.compat.apotheosis.crafting;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.material.DescribedItem;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;

/** The crafting currency: Proof Marks and cards. Only in the game with Apotheosis. */
public final class CraftingContent {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ScorchedSkills.MODID);
    private static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, ScorchedSkills.MODID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Stamps>> STAMPS = COMPONENTS.registerComponentType("stamps",
            b -> b.persistent(Stamps.CODEC).networkSynchronized(Stamps.STREAM_CODEC).cacheEncoding());

    public static final Map<Card, DeferredItem<Item>> CARDS = new EnumMap<>(Card.class);
    public static final Map<Mark, DeferredItem<Item>> MARKS = new EnumMap<>(Mark.class);

    /** What the tables know these items by. */
    public static final class CardItem extends DescribedItem {
        private final Card card;

        CardItem(Card card, Properties properties) {
            super(properties);
            this.card = card;
        }
    }

    public static final class MarkItem extends DescribedItem {
        private final Mark mark;

        MarkItem(Mark mark, Properties properties) {
            super(properties);
            this.mark = mark;
        }
    }

    static {
        for (Card card : Card.values()) {
            Rarity rarity = card == Card.ACE || card == Card.REDEAL ? Rarity.RARE : Rarity.UNCOMMON;
            CARDS.put(card, ITEMS.register(card.item(), () -> new CardItem(card, new Item.Properties().rarity(rarity))));
        }
        for (Mark mark : Mark.values()) {
            Rarity rarity = switch (mark) {
                case PROOF, ARMORER -> Rarity.UNCOMMON;
                case GREATER -> Rarity.RARE;
                case PERFECT, BLOOD -> Rarity.EPIC;
            };
            MARKS.put(mark, ITEMS.register(mark.getSerializedName(), () -> new MarkItem(mark, new Item.Properties().rarity(rarity))));
        }
    }

    private CraftingContent() {}

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        COMPONENTS.register(modBus);
        modBus.addListener(CraftingContent::addToCreativeTabs);
    }

    private static void addToCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeModeTabs.INGREDIENTS) return;
        MARKS.values().forEach(event::accept);
        CARDS.values().forEach(event::accept);
    }

    @Nullable
    public static Card card(ItemStack stack) {
        return stack.getItem() instanceof CardItem item ? item.card : null;
    }

    @Nullable
    public static Mark mark(ItemStack stack) {
        return stack.getItem() instanceof MarkItem item ? item.mark : null;
    }
}
