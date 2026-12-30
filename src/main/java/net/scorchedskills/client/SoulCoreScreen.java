package net.scorchedskills.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.scorchedskills.core.SoulCoreBlockEntity;
import net.scorchedskills.core.SoulCoreMenu;

/** The Soul Core's slots, tank and health. */
public class SoulCoreScreen extends AbstractContainerScreen<SoulCoreMenu> {
    private static final int BORDER = 0xFF8A5CD6, PANEL = 0xF0181222, SLOT = 0xFF2B2338, SLOT_EDGE = 0xFF4A3D61, TEXT = 0xFFE6DDF5, DIM = 0xFFA79BBD;
    private static final int HEALTH = 0xFFC23B4A, DEAD = 0xFF5A5560, LIQUID = 0xFFB05CFF, GOOD = 0xFF7BE0A5, BAD = 0xFFFF7A7A, WAIT = 0xFFFFC66B;
    private static final int BAR_X = 8, BAR_Y = 18, BAR_W = 160, BAR_H = 10;
    private static final int TANK_X = 8, TANK_Y = 44, TANK_W = 14, TANK_H = 56;

    public SoulCoreScreen(SoulCoreMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = SoulCoreMenu.WIDTH;
        imageHeight = SoulCoreMenu.HEIGHT;
        inventoryLabelY = SoulCoreMenu.INVENTORY_Y - 11;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
        if (isHovering(TANK_X, TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            g.renderTooltip(font, Component.translatable("gui.scorched_skills.core.tank", menu.data(2), menu.data(3)), mouseX, mouseY);
        } else if (hoveredSlot != null && !hoveredSlot.hasItem() && hoveredSlot.index < SoulCoreBlockEntity.SLOTS && menu.getCarried().isEmpty()) {
            g.renderTooltip(font, Component.translatable(slotName(hoveredSlot.index)), mouseX, mouseY);
        }
    }

    private static String slotName(int slot) {
        return "gui.scorched_skills.core." + (SoulCoreBlockEntity.isFuel(slot) ? "fuel" : slot == SoulCoreBlockEntity.EFFICIENCY ? "efficiency" : "upgrade");
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, PANEL);
        g.renderOutline(x, y, imageWidth, imageHeight, BORDER);
        for (Slot slot : menu.slots) {
            if (!slot.isActive()) continue;
            int edge = slot.index < SoulCoreBlockEntity.SLOTS && SoulCoreBlockEntity.isFuel(slot.index) ? LIQUID : slot.index == SoulCoreBlockEntity.EFFICIENCY ? WAIT : SLOT_EDGE;
            g.fill(x + slot.x - 1, y + slot.y - 1, x + slot.x + 17, y + slot.y + 17, edge);
            g.fill(x + slot.x, y + slot.y, x + slot.x + 16, y + slot.y + 16, SLOT);
        }
        int health = menu.data(0), max = Math.max(1, menu.data(1));
        g.fill(x + BAR_X, y + BAR_Y, x + BAR_X + BAR_W, y + BAR_Y + BAR_H, SLOT);
        g.fill(x + BAR_X, y + BAR_Y, x + BAR_X + BAR_W * Math.min(health, max) / max, y + BAR_Y + BAR_H,
                menu.status() == SoulCoreBlockEntity.Status.DISABLED ? DEAD : HEALTH);
        g.renderOutline(x + BAR_X, y + BAR_Y, BAR_W, BAR_H, SLOT_EDGE);

        int fill = (TANK_H - 2) * Math.min(menu.data(2), menu.data(3)) / Math.max(1, menu.data(3));
        g.fill(x + TANK_X, y + TANK_Y, x + TANK_X + TANK_W, y + TANK_Y + TANK_H, SLOT);
        g.fill(x + TANK_X + 1, y + TANK_Y + TANK_H - 1 - fill, x + TANK_X + TANK_W - 1, y + TANK_Y + TANK_H - 1, LIQUID);
        g.renderOutline(x + TANK_X, y + TANK_Y, TANK_W, TANK_H, SLOT_EDGE);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, 8, 6, TEXT, false);
        g.drawString(font, playerInventoryTitle, 8, inventoryLabelY, DIM, false);
        Component health = Component.translatable("gui.scorched_skills.core.health", menu.data(0), menu.data(1));
        g.drawString(font, health, BAR_X + (BAR_W - font.width(health)) / 2, BAR_Y + 1, TEXT, true);
        var status = menu.status();
        g.drawString(font, Component.translatable("gui.scorched_skills.core.status." + status.name().toLowerCase(java.util.Locale.ROOT)), 8, 32,
                switch (status) {
                    case WORKING -> GOOD;
                    case DISABLED -> BAD;
                    case NO_FUEL -> WAIT;
                }, false);
        g.drawString(font, SoulCoreBlockEntity.outputText(menu.data(7), menu.data(8)), 34, 45,
                menu.data(8) > 0 && menu.data(7) >= menu.data(8) ? WAIT : DIM, false);
        var link = menu.linkStatus();
        if (link != SoulCoreBlockEntity.LinkStatus.NO_UPGRADE) {
            g.drawString(font, Component.translatable("gui.scorched_skills.core.link." + link.name().toLowerCase(java.util.Locale.ROOT)), 34, 104,
                    link == SoulCoreBlockEntity.LinkStatus.LINKED ? GOOD : DIM, false);
        }
    }
}
