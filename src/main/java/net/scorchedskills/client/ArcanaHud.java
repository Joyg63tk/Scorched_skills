package net.scorchedskills.client;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.scorchedskills.arcana.ActiveSkills;
import net.scorchedskills.arcana.PlayerArcana;
import net.scorchedskills.skill.SkillNode;
import net.scorchedskills.skill.SkillTrees;

import java.util.List;

/**
 * An upright Arcana bar on the left edge with the skill slots beside it. It sits above the chat, clear of
 * the hotbar and both ammo counters, and hides while Arcana is full and no active talent is in a slot.
 * Screens too short for four slots above the chat get two rows of two instead.
 */
public final class ArcanaHud {
    private static final int SLOT = 20, BAR = 5, X = 4;
    private static final int HEIGHT = SLOT * PlayerArcana.SLOTS - 2;
    /** Unfocused chat reaches this far up from the bottom of the screen. */
    private static final int CHAT_TOP = 135;
    private static final int COLOR = 0xFF9B6BFF, COLOR_LIGHT = 0xFFC7A8FF;

    private ArcanaHud() {}

    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.options.hideGui || player.isSpectator()) return;
        List<String> slots = ClientArcana.slots();
        float max = PlayerArcana.max(player), amount = Math.min(ClientArcana.amount(), max);
        if (max <= 0 || (amount >= max && slots.stream().allMatch(String::isEmpty))) return;

        boolean compact = g.guiHeight() < 14 + HEIGHT + CHAT_TOP;
        int columns = compact ? 2 : 1, height = compact ? SLOT * PlayerArcana.SLOTS / 2 - 2 : HEIGHT;
        int y = Math.max(compact ? 2 : 14, Math.min((g.guiHeight() - height) / 2, g.guiHeight() - CHAT_TOP - height));
        g.drawString(mc.font, Integer.toString((int) amount), compact ? X + BAR + 4 + 2 * SLOT : X, compact ? y : y - 11, COLOR_LIGHT);
        g.fill(X - 1, y - 1, X + BAR + 1, y + height + 1, 0xC0000000);
        int filled = Math.round(height * amount / max);
        g.fillGradient(X, y + height - filled, X + BAR, y + height, COLOR_LIGHT, COLOR);

        long now = player.level().getGameTime();
        for (int i = 0; i < slots.size(); i++) {
            SkillNode node = slots.get(i).isEmpty() ? null : ActiveSkills.node(SkillTrees.CLIENT, slots.get(i));
            if (node != null) renderSlot(g, mc.font, node, i, X + BAR + 4 + i % columns * SLOT, y + i / columns * SLOT, amount,
                    ClientArcana.cooldownLeft(slots.get(i), now), compact);
        }
    }

    private static void renderSlot(GuiGraphics g, Font font, SkillNode node, int slot, int x, int y, float amount, int cooldown, boolean compact) {
        boolean affordable = amount >= node.active().arcana();
        int size = SLOT - 2;
        g.fill(x, y, x + size, y + size, 0x90000000);
        g.renderOutline(x, y, size, size, cooldown > 0 || !affordable ? 0xFF555555 : COLOR);
        g.renderItem(SkillIcons.get(node.icon()), x + 1, y + 1);
        g.pose().pushPose();
        g.pose().translate(0, 0, 200); // in front of the item
        if (cooldown > 0) {
            int covered = Math.min(size - 2, (int) Math.ceil((size - 2) * cooldown / (double) Math.max(1, node.active().cooldown())));
            g.fill(x + 1, y + size - 1 - covered, x + size - 1, y + size - 1, 0xB0000000);
            g.drawCenteredString(font, Integer.toString((cooldown + 19) / 20), x + size / 2, y + 5, 0xFFFFFFFF);
        } else if (!affordable) {
            g.fill(x + 1, y + 1, x + size - 1, y + size - 1, 0x90000000);
        }
        g.pose().popPose();
        Component key = ClientSetup.USE_SKILL[slot].getTranslatedKeyMessage();
        // Half size text needs at least two screen pixels per GUI pixel to be readable.
        float scale = Minecraft.getInstance().getWindow().getGuiScale() < 2 ? 1 : 0.5f;
        g.pose().pushPose();
        if (compact) {
            // No room beside the slots: along the bottom of the slot, in front of the item.
            scale = Math.min(scale, (size - 1f) / Math.max(1, font.width(key)));
            g.pose().translate(x + (size - font.width(key) * scale) / 2, y + size - 8 * scale - 0.5f, 250);
        } else {
            g.pose().translate(x + size + 3, y + size / 2f - 4 * scale, 0);
        }
        g.pose().scale(scale, scale, 1);
        g.drawString(font, key, 0, 0, 0xFFDDDDDD);
        g.pose().popPose();
    }
}
