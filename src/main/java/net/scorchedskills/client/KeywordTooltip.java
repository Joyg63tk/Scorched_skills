package net.scorchedskills.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.inventory.tooltip.TooltipRenderUtil;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/**
 * A tooltip with a known position, so the mouse can move into it and find keywords. The vanilla one is
 * laid out and drawn in a single call and never says where it ended up.
 */
final class KeywordTooltip {
    private static final int LINE = 10;
    private static final int TITLE_GAP = 2;
    private static final int MARGIN = 4;

    private final Font font;
    private final List<FormattedCharSequence> lines;
    private final int x, y, width, height;

    private KeywordTooltip(Font font, List<FormattedCharSequence> lines, int x, int y, int width, int height) {
        this.font = font;
        this.lines = lines;
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    /** Placed next to the mouse like a vanilla tooltip. */
    static KeywordTooltip atMouse(Font font, List<FormattedCharSequence> lines, int mouseX, int mouseY, int screenW, int screenH) {
        int w = widthOf(font, lines), h = heightOf(lines);
        int x = mouseX + 12;
        if (x + w + MARGIN > screenW) x = mouseX - 16 - w;
        return new KeywordTooltip(font, lines, clamp(x, screenW - w), clamp(mouseY - 12, screenH - h), w, h);
    }

    /** Placed beside another tooltip without covering it: right, then left, then below, then above. */
    static KeywordTooltip beside(Font font, List<FormattedCharSequence> lines, KeywordTooltip other, int mouseY, int screenW, int screenH) {
        return beside(font, lines, new ScreenRectangle(other.x, other.y, other.width, other.height), mouseY, screenW, screenH);
    }

    static KeywordTooltip beside(Font font, List<FormattedCharSequence> lines, ScreenRectangle other, int mouseY, int screenW, int screenH) {
        int w = widthOf(font, lines), h = heightOf(lines);
        int right = other.right() + 10, leftX = other.left() - 10 - w;
        if (right + w + MARGIN <= screenW) return new KeywordTooltip(font, lines, right, clamp(mouseY - 5, screenH - h), w, h);
        if (leftX >= MARGIN) return new KeywordTooltip(font, lines, leftX, clamp(mouseY - 5, screenH - h), w, h);
        int below = other.bottom() + 10;
        int y = below + h + MARGIN <= screenH ? below : other.top() - 10 - h;
        return new KeywordTooltip(font, lines, clamp(other.left(), screenW - w), clamp(y, screenH - h), w, h);
    }

    private static int clamp(int at, int max) {
        return Math.max(MARGIN, Math.min(at, max - MARGIN));
    }

    private static int widthOf(Font font, List<FormattedCharSequence> lines) {
        int w = 0;
        for (FormattedCharSequence line : lines) w = Math.max(w, font.width(line));
        return w;
    }

    private static int heightOf(List<FormattedCharSequence> lines) {
        return lines.size() * LINE - 2 + (lines.size() > 1 ? TITLE_GAP : 0);
    }

    private int lineY(int i) {
        return y + i * LINE + (i > 0 ? TITLE_GAP : 0);
    }

    void render(GuiGraphics g, int z) {
        TooltipRenderUtil.renderTooltipBackground(g, x, y, width, height, z);
        g.pose().pushPose();
        g.pose().translate(0, 0, z);
        for (int i = 0; i < lines.size(); i++) g.drawString(font, lines.get(i), x, lineY(i), 0xFFFFFFFF);
        g.pose().popPose();
    }

    boolean contains(double mouseX, double mouseY) {
        return mouseX >= x - MARGIN && mouseX < x + width + MARGIN && mouseY >= y - MARGIN && mouseY < y + height + MARGIN;
    }

    /** The keyword under the mouse, or null. */
    String keywordAt(double mouseX, double mouseY) {
        for (int i = 0; i < lines.size(); i++) {
            String keyword = keywordAt(font, lines.get(i), x, lineY(i), mouseX, mouseY);
            if (keyword != null) return keyword;
        }
        return null;
    }

    /** The keyword under the mouse in one line of text drawn at x, y, or null. */
    static String keywordAt(Font font, FormattedCharSequence line, int x, int y, double mouseX, double mouseY) {
        if (mouseY < y - 1 || mouseY >= y + LINE - 1 || mouseX < x || mouseX >= x + font.width(line)) return null;
        Style style = font.getSplitter().componentStyleAtWidth(line, (int) (mouseX - x));
        return style == null ? null : style.getInsertion();
    }
}
