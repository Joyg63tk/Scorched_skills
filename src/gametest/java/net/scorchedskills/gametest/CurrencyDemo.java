package net.scorchedskills.gametest;

import dev.shadowsoffire.apotheosis.affix.AffixHelper;
import dev.shadowsoffire.apotheosis.affix.augmenting.AugmentingMenu;
import dev.shadowsoffire.apotheosis.affix.reforging.ReforgingMenu;
import dev.shadowsoffire.apotheosis.loot.LootController;
import dev.shadowsoffire.apotheosis.loot.RarityRegistry;
import dev.shadowsoffire.apotheosis.socket.gem.Purity;
import dev.shadowsoffire.apotheosis.tiers.GenContext;
import dev.shadowsoffire.apotheosis.tiers.WorldTier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.scorchedskills.compat.apotheosis.crafting.Card;
import net.scorchedskills.compat.apotheosis.crafting.CraftingContent;
import net.scorchedskills.compat.apotheosis.crafting.GearCrafting;
import net.scorchedskills.compat.apotheosis.crafting.Mark;
import net.scorchedskills.compat.apotheosis.crafting.Stamps;
import net.scorchedskills.gem.GemEffect;

import static net.scorchedskills.gametest.ArcanaDemo.expect;
import static net.scorchedskills.gametest.ArcanaDemo.picture;
import static net.scorchedskills.gametest.ArcanaDemo.server;
import static net.scorchedskills.gametest.ArcanaDemo.then;

/** Stamps and reforges a gun through the real screens. Only runs under: gradlew runCurrencyDemo */
final class CurrencyDemo {
    private CurrencyDemo() {}

    private static ItemStack item(String id, int count) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)), count);
    }

    private static AbstractContainerScreen<?> screen() {
        return (AbstractContainerScreen<?>) Minecraft.getInstance().screen;
    }

    /** Clicks a slot as a shift click does. */
    private static void move(int slot) {
        Minecraft mc = Minecraft.getInstance();
        mc.gameMode.handleInventoryMouseClick(screen().getMenu().containerId, slot, 0, ClickType.QUICK_MOVE, mc.player);
    }

    private static int inventory(int hotbar) {
        return screen().getMenu().slots.stream().filter(s -> s.container == Minecraft.getInstance().player.getInventory() && s.getContainerSlot() == hotbar).findFirst().orElseThrow().index;
    }

    /** Puts the mouse at a place of the screen, so that tooltips show. The cursor of a virtual display does not always follow. */
    private static void point(double x, double y) {
        Minecraft mc = Minecraft.getInstance();
        double scale = mc.getWindow().getGuiScale();
        try {
            for (String axis : new String[]{"xpos", "ypos"}) {
                var field = net.minecraft.client.MouseHandler.class.getDeclaredField(axis);
                field.setAccessible(true);
                field.setDouble(mc.mouseHandler, (axis.equals("xpos") ? x : y) * scale);
            }
        } catch (ReflectiveOperationException e) {
            expect("move the mouse: " + e, false);
        }
    }

    private static void pointAtSlot(int index) {
        var slot = screen().getMenu().getSlot(index);
        point(screen().getGuiLeft() + slot.x + 8, screen().getGuiTop() + slot.y + 8);
    }

    private static Button stampButton() {
        return screen().children().stream().filter(Button.class::isInstance).map(Button.class::cast)
                .filter(b -> b.getMessage().equals(Component.translatable("button.scorched_skills.stamp"))).findFirst().orElseThrow();
    }

    private static void open(String table) {
        then(5, () -> Minecraft.getInstance().getToasts().clear());
        then(5, () -> server(p -> {
            p.closeContainer();
            BlockPos at = p.blockPosition().offset(2, 0, 0);
            p.level().setBlockAndUpdate(at, Block.byItem(item(table, 1).getItem()).defaultBlockState());
        }));
        // The client has to know the table before it opens.
        then(10, () -> server(p -> {
            BlockPos at = p.blockPosition().offset(2, 0, 0);
            p.gameMode.useItemOn(p, p.level(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), net.minecraft.core.Direction.UP, at, false));
        }));
    }

    /** The unique gems: their icons and tooltips, and a gun with two of them. */
    private static void gems() {
        Minecraft mc = Minecraft.getInstance();
        then(30, () -> server(p -> {
            p.getInventory().clearContent();
            int slot = 0;
            for (GemEffect effect : GemEffect.values()) p.getInventory().setItem(slot++, UniqueGemChecks.gem(effect, Purity.PERFECT));
            ItemStack gun = UniqueGemChecks.with(item("scguns:m3_carabine", 1), GemEffect.BLOOD_PRICE, Purity.PERFECT);
            p.getInventory().setItem(slot, UniqueGemChecks.with(gun, GemEffect.GLASS_CHAMBER, Purity.PERFECT));
        }));
        then(20, () -> mc.setScreen(new InventoryScreen(mc.player)));
        for (int i = 0; i <= GemEffect.values().length; i++) {
            int slot = i;
            then(10, () -> pointAtSlot(inventory(slot)));
            then(10, () -> {
                mc.getToasts().clear();
                picture("gem_" + slot);
            });
        }
    }

    static void plan() {
        if (ArcanaDemo.ONLY.contains("gems")) {
            gems();
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        int[] levels = {0};
        then(30, () -> server(p -> {
            WorldTier.setTier(p, WorldTier.PINNACLE);
            p.setExperienceLevels(60);
            ItemStack gun = item("scguns:m3_carabine", 1);
            LootController.createLootItem(gun, RarityRegistry.INSTANCE.getValue(ResourceLocation.parse("apotheosis:mythic")), GenContext.forPlayer(p));
            p.getInventory().setItem(0, gun);
            p.getInventory().setItem(1, new ItemStack(CraftingContent.MARKS.get(Mark.BLOOD).get(), 3));
            p.getInventory().setItem(2, item("apotheosis:godforged_pearl", 64));
            p.getInventory().setItem(3, item("apotheosis:sigil_of_rebirth", 64));
            p.getInventory().setItem(4, new ItemStack(CraftingContent.CARDS.get(Card.WILD).get(), 2));
            p.getInventory().setItem(5, new ItemStack(CraftingContent.CARDS.get(Card.RAISE).get(), 2));
            p.getInventory().setItem(6, new ItemStack(CraftingContent.MARKS.get(Mark.PROOF).get(), 2));
            p.getInventory().setItem(7, new ItemStack(CraftingContent.MARKS.get(Mark.ARMORER).get(), 2));
            p.getInventory().setItem(8, new ItemStack(CraftingContent.CARDS.get(Card.ACE).get(), 2));
        }));
        open("apotheosis:augmenting_table");
        then(20, () -> {
            expect("the Augmenting Table is open", mc.screen != null && screen().getMenu() instanceof AugmentingMenu);
            move(inventory(0));
            move(inventory(1));
        });
        then(10, () -> {
            expect("the stamp button is there", stampButton().visible);
            // Opens the list and picks the first affix.
            double x = screen().getGuiLeft() + 90, y = screen().getGuiTop() + 24;
            screen().mouseClicked(x, y, 0);
            screen().mouseReleased(x, y, 0);
        });
        then(5, () -> {
            double x = screen().getGuiLeft() + 90, y = screen().getGuiTop() + 38;
            screen().mouseClicked(x, y, 0);
            screen().mouseReleased(x, y, 0);
        });
        then(5, () -> {
            expect("an affix can be stamped", stampButton().visible && stampButton().active);
            point(stampButton().getX() + 20, stampButton().getY() + 8);
        });
        then(15, () -> {
            mc.getToasts().clear();
            picture("currency_stamp");
            screen().mouseClicked(stampButton().getX() + 20, stampButton().getY() + 8, 0);
        });
        then(10, () -> {
            expect("the gun is stamped", Stamps.of(screen().getMenu().getSlot(0).getItem()).marks().size() == 1);
            expect("one mark is used", screen().getMenu().getSlot(1).getItem().getCount() == 2);
            expect("it can't be stamped again", !stampButton().active);
            picture("currency_stamped");
            pointAtSlot(0);
        });
        then(15, () -> {
            mc.getToasts().clear();
            picture("currency_stamped_gun");
            move(1);
            move(0);
        });
        then(10, () -> {
            expect("the sigil buttons are back", !stampButton().visible);
            mc.player.closeContainer();
        });
        open("apotheosis:reforging_table");
        then(20, () -> {
            expect("the Reforging Table is open", mc.screen != null && screen().getMenu() instanceof ReforgingMenu);
            for (int i = 2; i < 4; i++) move(inventory(i));
            move(screen().getMenu().slots.stream().filter(s -> s.index >= 6 && AffixHelper.hasAffixes(s.getItem())).findFirst().orElseThrow().index);
        });
        then(30, () -> {
            expect("there are results", Stamps.of(screen().getMenu().getSlot(3).getItem()).locked().size() == 1);
            pointAtSlot(3);
        });
        then(15, () -> {
            mc.getToasts().clear();
            picture("currency_reforge");
            move(3);
        });
        then(15, () -> {
            expect("the table is empty", screen().getMenu().getSlot(0).getItem().isEmpty());
            move(1);
            move(inventory(4));
            move(screen().getMenu().slots.stream().filter(s -> s.index >= 6 && AffixHelper.hasAffixes(s.getItem())).findFirst().orElseThrow().index);
        });
        then(30, () -> {
            expect("a card gives results", screen().getMenu().getSlot(3).hasItem());
            pointAtSlot(3);
        });
        then(15, () -> {
            mc.getToasts().clear();
            picture("currency_card");
            levels[0] = mc.player.experienceLevel;
            move(3);
        });
        then(15, () -> {
            expect("a card costs no levels", mc.player.experienceLevel == levels[0]);
            expect("one card is used", screen().getMenu().getSlot(1).getItem().getCount() == 1);
            expect("the gun is back", mc.player.getInventory().items.stream().anyMatch(s -> Stamps.of(s).locked().size() == 1 && GearCrafting.rarity(s) != null));
            move(1);
            move(inventory(5));
            move(screen().getMenu().slots.stream().filter(s -> s.index >= 6 && AffixHelper.hasAffixes(s.getItem())).findFirst().orElseThrow().index);
            point(5, 5);
        });
        then(20, () -> {
            expect("a mythic gun can't be raised", !screen().getMenu().getSlot(3).hasItem());
            picture("currency_no_raise");
        });
    }
}
