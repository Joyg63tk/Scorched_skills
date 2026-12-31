package net.scorchedskills.client;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.scorchedskills.arcana.ActiveSkills;
import net.scorchedskills.arcana.Mana;
import net.scorchedskills.armor.ArmorSet;
import net.scorchedskills.armor.ArmorSets;
import net.scorchedskills.armor.SetCharges;
import net.scorchedskills.armor.Stoker;
import net.scorchedskills.armor.Stormrider;
import net.scorchedskills.skill.SkillNode;
import net.scorchedskills.skill.SkillTrees;

import java.util.ArrayList;
import java.util.List;

/**
 * The skill slots on the left edge, with the power of a set chestplate below them, and the player's mana as a number,
 * since Ars Nouveau's bar shows none. They sit above the chat, clear of the hotbar and both ammo counters, and hide while
 * there is nothing to use. Screens too short for all of them above the chat get two columns instead.
 */
public final class ArcanaHud {
    private static final int SLOT = 20, X = 4;
    /** Unfocused chat reaches this far up from the bottom of the screen. */
    private static final int CHAT_TOP = 135;
    private static final int COLOR = 0xFF9B6BFF, COLOR_LIGHT = 0xFFC7A8FF;

    /** What can be used: a talent, or the power of the chestplate. Times are in ticks. */
    private record Usable(ItemStack icon, int cost, int cooldown, int left, KeyMapping key, int color) {}

    private ArcanaHud() {}

    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.options.hideGui || player.isSpectator()) return;
        List<Usable> slots = usable(player);
        if (slots.isEmpty()) {
            renderCharges(g, mc.font, Math.min(g.guiHeight() / 2, g.guiHeight() - CHAT_TOP - 20));
            return;
        }
        float mana = Mana.amount(player);

        boolean compact = g.guiHeight() < 14 + SLOT * slots.size() - 2 + CHAT_TOP;
        int columns = compact ? 2 : 1, height = SLOT * Mth.positiveCeilDiv(slots.size(), columns) - 2;
        int y = Math.max(compact ? 2 : 14, Math.min((g.guiHeight() - height) / 2, g.guiHeight() - CHAT_TOP - height));
        g.drawString(mc.font, Integer.toString((int) mana), compact ? X + 2 * SLOT : X, compact ? y : y - 11, COLOR_LIGHT);
        for (int i = 0; i < slots.size(); i++) {
            if (slots.get(i) != null) renderSlot(g, mc.font, slots.get(i), X + i % columns * SLOT, y + i / columns * SLOT, mana, compact);
        }
        renderCharges(g, mc.font, y + height + 4);
    }

    /** What set bonuses have stored up, below the slots. Nothing while there is none. */
    private static void renderCharges(GuiGraphics g, Font font, int y) {
        int pressure = SetCharges.clientPressure(), thunder = SetCharges.clientThunder();
        if (pressure > 0) {
            g.drawString(font, Component.translatable("hud.scorched_skills.pressure", pressure, Stoker.MAX_PRESSURE), X, y, 0xFF000000 | ArmorSet.STOKER.color());
            y += 10;
        }
        if (thunder > 0) g.drawString(font, Component.translatable("hud.scorched_skills.thunder", thunder, Stormrider.MAX_CHARGES), X, y, 0xFF000000 | ArmorSet.STORMRIDER.color());
    }

    /** From top to bottom, with null for an empty skill slot. */
    private static List<Usable> usable(LocalPlayer player) {
        long now = player.level().getGameTime();
        List<Usable> out = new ArrayList<>();
        List<String> skills = ClientSkillSlots.slots();
        if (!skills.stream().allMatch(String::isEmpty)) {
            for (int i = 0; i < skills.size(); i++) {
                String key = skills.get(i);
                SkillNode node = key.isEmpty() ? null : ActiveSkills.node(SkillTrees.CLIENT, key);
                out.add(node == null ? null : new Usable(SkillIcons.get(node.icon()), node.active().mana(), node.active().cooldown(),
                        ClientSkillSlots.cooldownLeft(key, now), ClientSetup.USE_SKILL[i], COLOR));
            }
        }
        ArmorSet set = ArmorSets.power(player);
        if (set != null) out.add(new Usable(player.getItemBySlot(EquipmentSlot.CHEST), ArmorSets.powerMana(player, set), set.powerCooldown(),
                ClientSkillSlots.cooldownLeft(set.powerKey(), now), ClientSetup.USE_ARMOR_POWER, 0xFF000000 | set.color()));
        return out;
    }

    private static void renderSlot(GuiGraphics g, Font font, Usable usable, int x, int y, float mana, boolean compact) {
        int cooldown = usable.left();
        boolean affordable = mana >= usable.cost();
        int size = SLOT - 2;
        g.fill(x, y, x + size, y + size, 0x90000000);
        g.renderOutline(x, y, size, size, cooldown > 0 || !affordable ? 0xFF555555 : usable.color());
        g.renderItem(usable.icon(), x + 1, y + 1);
        g.pose().pushPose();
        g.pose().translate(0, 0, 200); // in front of the item
        if (cooldown > 0) {
            int covered = Math.min(size - 2, (int) Math.ceil((size - 2) * cooldown / (double) Math.max(1, usable.cooldown())));
            g.fill(x + 1, y + size - 1 - covered, x + size - 1, y + size - 1, 0xB0000000);
            g.drawCenteredString(font, Integer.toString((cooldown + 19) / 20), x + size / 2, y + 5, 0xFFFFFFFF);
        } else if (!affordable) {
            g.fill(x + 1, y + 1, x + size - 1, y + size - 1, 0x90000000);
        }
        g.pose().popPose();
        Component key = usable.key().getTranslatedKeyMessage();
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
