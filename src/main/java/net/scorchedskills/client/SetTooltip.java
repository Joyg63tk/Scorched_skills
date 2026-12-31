package net.scorchedskills.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.scorchedskills.armor.ArmorSet;
import net.scorchedskills.armor.ArmorSets;
import net.scorchedskills.armor.SetPiece;

import java.util.ArrayList;
import java.util.List;

/** What a set piece does and, with Shift, the bonuses of its set. The ones the player has are lit. */
final class SetTooltip {
    private static final int WIDTH = 230;

    private SetTooltip() {}

    static void add(ItemStack stack, List<Component> tooltip) {
        if (!(stack.getItem() instanceof SetPiece piece)) return;
        ArmorSet set = piece.set();
        List<Component> lines = new ArrayList<>();
        wrap(lines, Component.translatable(stack.getDescriptionId() + ".desc"), Style.EMPTY.withColor(ChatFormatting.GRAY));
        if (piece.part() == SetPiece.Part.CHESTPLATE) {
            wrap(lines, Component.translatable("tooltip.scorched_skills.armor_power", set.powerMana(), set.powerCooldown() / 20,
                    ClientSetup.USE_ARMOR_POWER.getTranslatedKeyMessage()), Style.EMPTY.withColor(ChatFormatting.AQUA));
        }
        Player player = Minecraft.getInstance().player;
        int worn = player == null ? 0 : ArmorSets.parts(player, set).size();
        Style color = Style.EMPTY.withColor(TextColor.fromRgb(set.color()));
        lines.add(Component.translatable("tooltip.scorched_skills.armor_set", Component.translatable(set.nameKey()), worn, SetPiece.Part.values().length).withStyle(color));
        if (!Screen.hasShiftDown()) lines.add(Component.translatable("tooltip.scorched_skills.armor_set_shift").withStyle(ChatFormatting.DARK_GRAY));
        else for (int pieces : ArmorSet.BONUSES) {
            wrap(lines, Component.translatable("tooltip.scorched_skills.armor_set_bonus", pieces, Component.translatable(set.bonusKey(pieces))),
                    worn >= pieces ? color : Style.EMPTY.withColor(ChatFormatting.DARK_GRAY));
        }
        tooltip.addAll(1, lines);
    }

    private static void wrap(List<Component> lines, Component text, Style style) {
        // Lines wider than the space beside the mouse would be broken a second time.
        int width = Math.min(WIDTH, Minecraft.getInstance().getWindow().getGuiScaledWidth() / 2 - 24);
        for (FormattedText line : Minecraft.getInstance().font.getSplitter().splitLines(text, width, Style.EMPTY)) {
            lines.add(Component.literal(line.getString()).withStyle(style));
        }
    }
}
