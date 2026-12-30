package net.scorchedskills.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.arcana.ActiveSkills;
import net.scorchedskills.arcana.SkillSlots;
import net.scorchedskills.keyword.KeywordText;
import net.scorchedskills.network.ModNetwork;
import net.scorchedskills.player.PlayerSkills;
import net.scorchedskills.skill.SkillNode;
import net.scorchedskills.skill.SkillTree;
import net.scorchedskills.skill.SkillTrees;

import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * Every specialization side by side, one column each, so the whole build is visible at once. Click a
 * node to spend a point. The grid shrinks to fit small windows; what still does not fit can be
 * dragged or scrolled. Below the trees is a row with the skill slots; each opens a menu of the learned
 * active talents.
 */
public class SkillTreeScreen extends Screen {
    private static final int MARGIN = 6;
    private static final int HEADER = 22;
    private static final int FOOTER = 28;
    private static final int PAD = 4;
    /** Height of the row of skill slots, and of one line in a slot's menu. */
    private static final int SLOT_ROW = 24, OPTION = 18;
    private static final int MIN_MENU_W = 140;
    /** Tooltip text wraps at this width. */
    private static final int TOOLTIP_W = 200;
    private static final int MIN_GRID_W = 4, MIN_GRID_H = 7;
    private static final int MIN_CELL = 15, MAX_CELL = 44;
    private static final int MIN_ROW = 20;
    private static final int ACTIVE = 0xC7A8FF, ACTIVE_LOCKED = 0x8A5CE6, SLOTTED = 0x5B2FBF, LORE = 0xB8A07A;

    private List<SkillTree> trees = List.of();
    private int left, top, panelW, panelH;
    private int colW, cellX, cellY, nodeSize, contentW, contentH;
    private double panX, panY;
    private int seenRevision = -1;
    private double mouseAtX, mouseAtY;
    /** Skill slot whose menu is open, or -1, and the first line the menu shows. */
    private int openSlot = -1, menuScroll;
    private Button reset;

    /** What a tooltip describes: a node, or the whole tree when node is null. */
    private record Target(ResourceLocation tree, String node) {}

    /** Tooltip held in place, and where the mouse was when that started. */
    private Target pinned;
    private int pinX, pinY;
    /** Keyword clicked in the held tooltip; its definition stays open until the key is released. */
    private String pinnedKeyword;
    private KeywordTooltip heldTooltip, definitionTooltip;

    public SkillTreeScreen() {
        super(Component.translatable("gui.scorched_skills.title"));
    }

    @Override
    protected void init() {
        seenRevision = ClientSkillData.revision();
        trees = new ArrayList<>(SkillTrees.CLIENT.all());

        int gridW = MIN_GRID_W, gridH = MIN_GRID_H;
        for (SkillTree tree : trees) {
            for (SkillNode node : tree.nodes().values()) {
                gridW = Math.max(gridW, node.x() + 1);
                gridH = Math.max(gridH, node.y() + 1);
            }
        }
        int columns = Math.max(1, trees.size());
        int availW = width - 2 * MARGIN, availH = height - 2 * MARGIN - HEADER - SLOT_ROW - FOOTER;
        cellX = Mth.clamp((availW / columns - 2 * PAD) / gridW, MIN_CELL, MAX_CELL);
        cellY = Mth.clamp((availH - 2 * PAD) / gridH, MIN_ROW, MAX_CELL);
        nodeSize = cellX >= 27 && cellY >= 32 ? 20 : cellX >= 22 && cellY >= 29 ? 17 : 11;
        colW = gridW * cellX + 2 * PAD;
        contentW = columns * colW;
        contentH = gridH * cellY + 2 * PAD;
        panelW = Math.min(availW, contentW);
        panelH = HEADER + SLOT_ROW + FOOTER + Math.min(availH, contentH);
        left = (width - panelW) / 2;
        top = (height - panelH) / 2;
        clampPan();

        int cost = SkillsConfig.RESPEC_COST_LEVELS.get();
        Component label = cost > 0
                ? Component.translatable("gui.scorched_skills.reset_cost", cost)
                : Component.translatable("gui.scorched_skills.reset");
        int buttonW = Math.min(font.width(label) + 12, panelW / 2);
        reset = Button.builder(label, b -> ModNetwork.sendReset())
                .bounds(left + panelW - buttonW - PAD, top + panelH - FOOTER + 4, buttonW, 20).build();
        reset.active = ClientSkillData.skills().spentPoints() > 0;
        addRenderableWidget(reset);
    }

    @Override
    public void tick() {
        if (ClientSkillData.revision() != seenRevision) rebuildWidgets();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        g.fill(left, top, left + panelW, top + panelH, 0xE8101014);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        mouseAtX = mouseX;
        mouseAtY = mouseY;
        PlayerSkills skills = ClientSkillData.skills();
        if (trees.isEmpty()) {
            g.drawCenteredString(font, Component.translatable("gui.scorched_skills.no_trees"), width / 2, top + panelH / 2, 0xFFFFFFFF);
        }

        Target hovered = hoverAt(mouseX, mouseY);
        g.enableScissor(left, top, left + panelW, viewBottom());
        for (int i = 0; i < trees.size(); i++) renderHeader(g, skills, i);
        g.disableScissor();
        g.enableScissor(left, viewTop(), left + panelW, viewBottom());
        for (int i = 0; i < trees.size(); i++) {
            SkillTree tree = trees.get(i);
            renderLinks(g, skills, tree, i);
            for (SkillNode node : tree.nodes().values()) {
                boolean over = hovered != null && tree.id().equals(hovered.tree()) && node.id().equals(hovered.node());
                renderNode(g, skills, tree, node, nodeX(i, node), nodeY(node), over);
            }
        }
        g.disableScissor();
        renderFooter(g, skills);
        for (int slot = 0; slot < SkillSlots.SLOTS; slot++) renderSlot(g, slot, mouseX, mouseY);
        g.renderOutline(left, top, panelW, panelH, 0xFF444444);
        if (openSlot >= 0) renderMenu(g, mouseX, mouseY);
        renderTooltips(g, skills, hovered, mouseX, mouseY);
    }

    /** The coloured title of a specialization, and the frame around its column. */
    private void renderHeader(GuiGraphics g, PlayerSkills skills, int column) {
        SkillTree tree = trees.get(column);
        int x = columnX(column), color = 0xFF000000 | tree.color();
        g.fill(x, top, x + colW, top + HEADER, 0x38000000 | tree.color());
        g.fill(x, top + HEADER - 1, x + colW, top + HEADER, color);
        g.fill(x, top + HEADER, x + colW, viewBottom(), 0x0C000000 | tree.color());
        if (column > 0) g.fill(x, top, x + 1, viewBottom(), 0xFF444444);
        g.renderItem(icon(tree.icon()), x + 3, top + 2);

        int spent = skills.pointsInTree(tree);
        String points = Integer.toString(spent);
        int pointsX = x + colW - font.width(points) - 4;
        if (spent > 0) g.drawString(font, points, pointsX, top + 7, 0xFFFFDD55);
        int room = (spent > 0 ? pointsX : x + colW) - 3 - (x + 21);
        MutableComponent name = Component.literal(KeywordText.text(tree.name()));
        MutableComponent bold = name.copy().withStyle(ChatFormatting.BOLD);
        FormattedCharSequence line = font.width(bold) <= room ? bold.getVisualOrderText() : font.split(name, Math.max(10, room)).get(0);
        g.drawString(font, line, x + 21, top + 7, color);
    }

    private void renderFooter(GuiGraphics g, PlayerSkills skills) {
        int x = left + PAD + 2, y = top + panelH - FOOTER;
        int w = reset.getX() - 8 - x;
        g.fill(left, y, left + panelW, y + 1, 0xFF444444);
        g.drawString(font, Component.translatable("gui.scorched_skills.level", skills.level()), x, y + 6, 0xFFFFFFFF);
        Component points = Component.translatable("gui.scorched_skills.points", skills.unspentPoints());
        g.drawString(font, points, x + w - font.width(points), y + 6, skills.unspentPoints() > 0 ? 0xFFFFDD55 : 0xFFAAAAAA);
        int need = PlayerSkills.xpToNext(skills.level());
        g.drawCenteredString(font, Component.translatable("gui.scorched_skills.xp", skills.xp(), need), x + w / 2, y + 6, 0xFF888888);
        int filled = need <= 0 ? 0 : (int) (w * Math.min(1.0, skills.xp() / (double) need));
        g.fill(x, y + 18, x + w, y + 22, 0xFF303030);
        g.fill(x, y + 18, x + filled, y + 22, 0xFF7FD4FF);
    }

    /** Where a skill slot is drawn. */
    public ScreenRectangle slotArea(int slot) {
        int room = panelW - 2 * PAD, x = left + PAD + room * slot / SkillSlots.SLOTS;
        return new ScreenRectangle(x + 1, viewBottom() + 2, room / SkillSlots.SLOTS - 2, SLOT_ROW - 4);
    }

    /** Where the open slot's menu is drawn. It opens upwards, over the trees. */
    private ScreenRectangle menuArea() {
        ScreenRectangle slot = slotArea(openSlot);
        int w = Math.max(slot.width(), MIN_MENU_W), h = visibleOptions() * OPTION + 2;
        int x = Mth.clamp(slot.left(), 2, Math.max(2, width - w - 2));
        return new ScreenRectangle(x, slot.top() - h, w, h);
    }

    /** What an open menu offers: "" to empty the slot, then every learned active talent, in tree order. */
    public List<String> menuOptions() {
        List<String> options = new ArrayList<>();
        options.add("");
        for (SkillTree tree : trees) {
            for (SkillNode node : tree.nodes().values()) {
                if (node.active() != null && ClientSkillData.skills().rank(tree.id(), node.id()) > 0) {
                    options.add(PlayerSkills.key(tree.id(), node.id()));
                }
            }
        }
        return options;
    }

    private int visibleOptions() {
        int fit = Math.max(1, (slotArea(openSlot).top() - 4) / OPTION);
        return Math.min(menuOptions().size(), fit);
    }

    /** The line of the open menu at a point, counted from the first option, or -1. */
    private int optionAt(double mouseX, double mouseY) {
        if (openSlot < 0 || !contains(menuArea(), mouseX, mouseY)) return -1;
        int line = (int) (mouseY - menuArea().top() - 1) / OPTION;
        return line < visibleOptions() ? menuScroll + line : -1;
    }

    private int slotAt(double mouseX, double mouseY) {
        for (int slot = 0; slot < SkillSlots.SLOTS; slot++) if (contains(slotArea(slot), mouseX, mouseY)) return slot;
        return -1;
    }

    private static boolean contains(ScreenRectangle area, double x, double y) {
        return x >= area.left() && x < area.right() && y >= area.top() && y < area.bottom();
    }

    private void openMenu(int slot) {
        openSlot = slot;
        menuScroll = 0;
        if (slot < 0) return;
        int current = menuOptions().indexOf(ClientSkillSlots.slots().get(slot));
        scrollMenu(Math.max(0, current - visibleOptions() + 1));
    }

    private void scrollMenu(int lines) {
        menuScroll = Mth.clamp(menuScroll + lines, 0, menuOptions().size() - visibleOptions());
    }

    /** Where one of the open menu's options is drawn, counted from the first one shown. */
    public ScreenRectangle optionArea(int line) {
        ScreenRectangle a = menuArea();
        return new ScreenRectangle(a.left() + 1, a.top() + 1 + line * OPTION, a.width() - 2, OPTION);
    }

    private void renderSlot(GuiGraphics g, int slot, int mouseX, int mouseY) {
        ScreenRectangle a = slotArea(slot);
        boolean lit = openSlot == slot || contains(a, mouseX, mouseY) && optionAt(mouseX, mouseY) < 0;
        SkillNode node = ActiveSkills.node(SkillTrees.CLIENT, ClientSkillSlots.slots().get(slot));
        g.fill(a.left(), a.top(), a.right(), a.bottom(), lit ? 0xFF3A3A44 : 0xFF18181B);
        g.renderOutline(a.left(), a.top(), a.width(), a.height(), node != null || lit ? 0xFF000000 | ACTIVE : 0xFF555555);
        if (node != null) g.renderItem(icon(node.icon()), a.left() + 2, a.top() + 2);
        else g.drawCenteredString(font, Integer.toString(slot + 1), a.left() + 10, a.top() + 6, 0xFF666666);
        int x = a.left() + 21, room = a.right() - 10 - x;
        Component name = node != null ? Component.literal(KeywordText.text(node.name())) : Component.translatable("gui.scorched_skills.slot_empty");
        g.drawString(font, fitted(name, room), x, a.top() + 2, node != null ? 0xFFFFFFFF : 0xFF888888);
        g.drawString(font, fitted(ClientSetup.USE_SKILL[slot].getTranslatedKeyMessage(), room), x, a.top() + 11, 0xFF000000 | ACTIVE);
        // A small arrow that points the way the menu opens.
        for (int i = 0; i < 3; i++) g.fill(a.right() - 6 - i, a.top() + 9 + i, a.right() - 5 + i, a.top() + 10 + i, 0xFFAAAAAA);
    }

    private void renderMenu(GuiGraphics g, int mouseX, int mouseY) {
        scrollMenu(0); // a reset can shorten the list while it is open
        List<String> options = menuOptions();
        List<String> slots = ClientSkillSlots.slots();
        ScreenRectangle a = menuArea();
        int shown = visibleOptions(), over = optionAt(mouseX, mouseY);
        g.pose().pushPose();
        g.pose().translate(0, 0, 210); // in front of the trees and behind tooltips
        g.fill(a.left(), a.top(), a.right(), a.bottom(), 0xFF18181B);
        for (int i = menuScroll; i < menuScroll + shown; i++) {
            String key = options.get(i);
            int y = a.top() + 1 + (i - menuScroll) * OPTION, right = a.right() - (options.size() > shown ? 6 : 3);
            if (key.equals(slots.get(openSlot))) g.fill(a.left() + 1, y, a.right() - 1, y + OPTION, 0xFF2D2145);
            if (i == over) g.fill(a.left() + 1, y, a.right() - 1, y + OPTION, 0xFF3A3A44);
            SkillNode node = ActiveSkills.node(SkillTrees.CLIENT, key);
            if (node == null) {
                boolean none = options.size() == 1;
                Component text = Component.translatable(none ? "gui.scorched_skills.no_active" : "gui.scorched_skills.slot_empty");
                g.drawString(font, fitted(text, right - a.left() - 4), a.left() + 4, y + 5, 0xFF888888);
                continue;
            }
            g.renderItem(icon(node.icon()), a.left() + 2, y + 1);
            int used = slots.indexOf(key);
            if (used >= 0) {
                g.fill(right - 9, y + 4, right, y + 14, 0xFF000000 | SLOTTED);
                g.drawString(font, Integer.toString(used + 1), right - 7, y + 5, 0xFFFFFFFF, false);
                right -= 12;
            }
            SkillTree tree = SkillTrees.CLIENT.get(ResourceLocation.parse(key.substring(0, key.indexOf('#'))));
            g.drawString(font, fitted(Component.literal(KeywordText.text(node.name())), right - a.left() - 21), a.left() + 21, y + 5, 0xFF000000 | tree.color());
        }
        if (options.size() > shown) {
            int track = a.height() - 2, bar = Math.max(8, track * shown / options.size());
            int y = a.top() + 1 + (track - bar) * menuScroll / (options.size() - shown);
            g.fill(a.right() - 4, y, a.right() - 2, y + bar, 0xFF888888);
        }
        g.renderOutline(a.left(), a.top(), a.width(), a.height(), 0xFF000000 | ACTIVE);
        g.pose().popPose();
    }

    /** Text cut to a width, ending in "..." if it was too long. */
    private FormattedCharSequence fitted(Component text, int room) {
        if (font.width(text) <= room) return text.getVisualOrderText();
        String cut = font.plainSubstrByWidth(text.getString(), Math.max(0, room - font.width("...")));
        return Component.literal(cut.stripTrailing() + "...").getVisualOrderText();
    }

    protected boolean isPinHeld() {
        return ClientSetup.isPinHeld();
    }

    private void renderTooltips(GuiGraphics g, PlayerSkills skills, Target hovered, int mouseX, int mouseY) {
        heldTooltip = definitionTooltip = null;
        if (!isPinHeld()) {
            pinned = null;
            pinnedKeyword = null;
        } else if (pinned == null && hovered != null) {
            pinned = hovered;
            pinX = mouseX;
            pinY = mouseY;
        }
        List<FormattedCharSequence> lines = pinned == null ? null : linesFor(skills, pinned);
        boolean held = lines != null;
        if (lines == null && hovered != null) lines = linesFor(skills, hovered);
        if (lines == null && slotAt(mouseX, mouseY) >= 0 && openSlot < 0) lines = emptySlotLines(slotAt(mouseX, mouseY));
        if (lines == null) return;
        // Beside an open menu where there is room for one, so it does not cover the other lines.
        boolean besideMenu = openSlot >= 0 && Math.max(menuArea().left(), width - menuArea().right()) >= TOOLTIP_W + 20;
        KeywordTooltip tip = besideMenu
                ? KeywordTooltip.beside(font, lines, menuArea(), held ? pinY : mouseY, width, height)
                : KeywordTooltip.atMouse(font, lines, held ? pinX : mouseX, held ? pinY : mouseY, width, height);
        tip.render(g, 400);
        if (!held) return;

        heldTooltip = tip;
        String keyword = tip.keywordAt(mouseX, mouseY);
        if (keyword == null) keyword = pinnedKeyword;
        if (keyword != null) {
            definitionTooltip = KeywordTooltip.beside(font, definitionLines(keyword), tip, mouseY, width, height);
            definitionTooltip.render(g, 450);
        }
    }

    /** Tooltip text for a target, or null if a reload removed it. */
    private List<FormattedCharSequence> linesFor(PlayerSkills skills, Target target) {
        SkillTree tree = SkillTrees.CLIENT.get(target.tree());
        if (tree == null) return null;
        if (target.node() == null) return treeLines(skills, tree);
        SkillNode node = tree.node(target.node());
        return node == null ? null : nodeLines(skills, tree, node);
    }

    private List<FormattedCharSequence> emptySlotLines(int slot) {
        List<FormattedCharSequence> lines = new ArrayList<>();
        lines.add(Component.translatable("gui.scorched_skills.slot_title", slot + 1)
                .withStyle(s -> s.withColor(ACTIVE).withBold(true)).getVisualOrderText());
        lines.addAll(font.split(Component.translatable("gui.scorched_skills.slot_choose").withStyle(ChatFormatting.GRAY), TOOLTIP_W));
        lines.addAll(font.split(Component.translatable("gui.scorched_skills.slot_key", ClientSetup.USE_SKILL[slot].getTranslatedKeyMessage())
                .withStyle(ChatFormatting.DARK_GRAY), TOOLTIP_W));
        return lines;
    }

    private List<FormattedCharSequence> definitionLines(String keyword) {
        List<FormattedCharSequence> lines = new ArrayList<>();
        lines.add(KeywordText.name(keyword).copy().withStyle(s -> s.withColor(0x7FD4FF).withBold(true)).getVisualOrderText());
        Component definition = KeywordText.definition(keyword);
        if (!definition.getString().isEmpty()) lines.addAll(font.split(definition, 150));
        return lines;
    }

    private List<FormattedCharSequence> treeLines(PlayerSkills skills, SkillTree tree) {
        List<FormattedCharSequence> lines = new ArrayList<>();
        lines.add(title(tree.name(), tree));
        String description = KeywordText.description(tree.description());
        if (!description.isEmpty()) lines.addAll(font.split(KeywordText.parse(description), TOOLTIP_W));
        addLore(lines, tree.lore());
        lines.add(Component.translatable("gui.scorched_skills.points_here", skills.pointsInTree(tree)).withStyle(ChatFormatting.GRAY).getVisualOrderText());
        addPinHint(lines, description);
        return lines;
    }

    private List<FormattedCharSequence> nodeLines(PlayerSkills skills, SkillTree tree, SkillNode node) {
        List<FormattedCharSequence> lines = new ArrayList<>();
        int rank = skills.rank(tree.id(), node.id());
        lines.add(title(node.name(), tree));
        lines.add(Component.translatable("gui.scorched_skills.rank", rank, node.maxRank()).withStyle(ChatFormatting.GRAY).getVisualOrderText());
        String description = KeywordText.description(node.description());
        if (!description.isEmpty()) lines.addAll(font.split(KeywordText.parse(description), TOOLTIP_W));
        addLore(lines, node.lore());
        lines.add(Component.translatable("gui.scorched_skills.cost", node.cost()).withStyle(ChatFormatting.DARK_AQUA).getVisualOrderText());
        if (node.active() != null) {
            lines.add(Component.translatable("gui.scorched_skills.active", node.active().mana(), node.active().cooldown() / 20)
                    .withStyle(s -> s.withColor(ACTIVE)).getVisualOrderText());
            if (rank > 0) {
                int slot = ClientSkillSlots.slots().indexOf(PlayerSkills.key(tree.id(), node.id()));
                lines.add((slot < 0 ? Component.translatable("gui.scorched_skills.slot_none")
                        : Component.translatable("gui.scorched_skills.slot", slot + 1, ClientSetup.USE_SKILL[slot].getTranslatedKeyMessage()))
                        .withStyle(ChatFormatting.GRAY).getVisualOrderText());
                lines.addAll(font.split(Component.translatable("gui.scorched_skills.slot_hint", SkillSlots.SLOTS).withStyle(ChatFormatting.DARK_GRAY), TOOLTIP_W));
            }
        }
        if (!skills.requirementMet(tree, node)) {
            MutableComponent names = Component.empty();
            boolean first = true;
            for (String req : node.requires()) {
                SkillNode parent = tree.node(req);
                if (parent == null) continue;
                if (!first) names.append(Component.translatable("gui.scorched_skills.or"));
                names.append(KeywordText.text(parent.name()));
                first = false;
            }
            lines.add(Component.translatable("gui.scorched_skills.requires", names).withStyle(ChatFormatting.RED).getVisualOrderText());
        }
        if (node.treePoints() > 0) {
            int spent = skills.pointsInTree(tree);
            lines.add(Component.translatable("gui.scorched_skills.tree_points", node.treePoints(), KeywordText.text(tree.name()), spent)
                    .withStyle(spent >= node.treePoints() ? ChatFormatting.DARK_GREEN : ChatFormatting.RED).getVisualOrderText());
        }
        addPinHint(lines, description);
        return lines;
    }

    private static FormattedCharSequence title(String name, SkillTree tree) {
        return Component.literal(KeywordText.text(name)).withStyle(s -> s.withColor(tree.color()).withBold(true)).getVisualOrderText();
    }

    private void addLore(List<FormattedCharSequence> lines, String loreKey) {
        String lore = KeywordText.description(loreKey);
        if (!lore.isEmpty()) lines.addAll(font.split(Component.literal(lore).withStyle(s -> s.withColor(LORE).withItalic(true)), TOOLTIP_W));
    }

    private static void addPinHint(List<FormattedCharSequence> lines, String description) {
        if (!KeywordText.hasKeywords(description)) return;
        lines.add(Component.translatable("gui.scorched_skills.pin_hint", ClientSetup.PIN_TOOLTIP.getTranslatedKeyMessage())
                .withStyle(ChatFormatting.DARK_GRAY).getVisualOrderText());
    }

    private void renderLinks(GuiGraphics g, PlayerSkills skills, SkillTree tree, int column) {
        for (SkillNode node : tree.nodes().values()) {
            for (String req : node.requires()) {
                SkillNode parent = tree.node(req);
                if (parent == null) continue;
                boolean lit = skills.rank(tree.id(), parent.id()) >= parent.maxRank();
                int color = lit ? 0xFF000000 | tree.color() : 0xFF444444;
                int px = nodeX(column, parent) + nodeSize / 2, py = nodeY(parent) + nodeSize / 2;
                int cx = nodeX(column, node) + nodeSize / 2, cy = nodeY(node) + nodeSize / 2;
                // Close above the talent it leads to, clear of the rank numbers of the row before.
                int midY = nodeY(node) - (nodeSize >= 16 ? 5 : 3);
                vLine(g, px, py, midY, color);
                hLine(g, px, cx, midY, color);
                vLine(g, cx, midY, cy, color);
            }
        }
    }

    private static void hLine(GuiGraphics g, int x1, int x2, int y, int color) {
        g.fill(Math.min(x1, x2) - 1, y - 1, Math.max(x1, x2) + 1, y + 1, color);
    }

    private static void vLine(GuiGraphics g, int x, int y1, int y2, int color) {
        g.fill(x - 1, Math.min(y1, y2) - 1, x + 1, Math.max(y1, y2) + 1, color);
    }

    /** Text with a dark edge all around, so it can be read on top of the arrows. */
    private void outlined(GuiGraphics g, String text, int x, int y, int color) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) if (dx != 0 || dy != 0) g.drawString(font, text, x + dx, y + dy, 0xFF000000, false);
        }
        g.drawString(font, text, x, y, color, false);
    }

    /** A filled square with its corners cut off by this many pixels (0 = a plain square). */
    private static void octagon(GuiGraphics g, int x, int y, int size, int cut, int color) {
        for (int i = 0; i < cut; i++) {
            g.fill(x + cut - i, y + i, x + size - cut + i, y + i + 1, color);
            g.fill(x + cut - i, y + size - i - 1, x + size - cut + i, y + size - i, color);
        }
        g.fill(x, y + cut, x + size, y + size - cut, color);
    }

    private void renderNode(GuiGraphics g, PlayerSkills skills, SkillTree tree, SkillNode node, int x, int y, boolean over) {
        int rank = skills.rank(tree.id(), node.id());
        PlayerSkills.AllocateResult can = skills.canAllocate(tree, node);
        int border;
        if (rank >= node.maxRank()) border = 0xFF000000 | tree.color();
        else if (can == PlayerSkills.AllocateResult.OK) border = 0xFFFFDD55;
        else if (rank > 0) border = 0xFF000000 | darker(tree.color());
        else border = 0xFF555555;
        boolean active = node.active() != null, locked = rank == 0 && can != PlayerSkills.AllocateResult.OK;
        int size = nodeSize;
        // Active talents have an eight-sided frame with a violet rim, all others a plain square.
        int cut = !active ? 0 : size >= 16 ? 4 : 3;
        // In small windows the rim takes the place of half the border, so that neighbours do not touch.
        int rim = !active ? 0 : size >= 16 ? 2 : 1;
        if (active) octagon(g, x - rim, y - rim, size + 2 * rim, cut + 1, 0xFF000000 | (locked ? ACTIVE_LOCKED : ACTIVE));
        int edge = rim == 1 ? 0 : 1;
        octagon(g, x - edge, y - edge, size + 2 * edge, cut, border);
        int bg = active ? (rank > 0 ? 0xFF3A2A5C : 0xFF211836) : rank > 0 ? 0xFF2A2A30 : 0xFF18181B;
        octagon(g, x + 1, y + 1, size - 2, Math.max(0, cut - 1), over ? 0xFF3A3A44 : bg);
        float iconSize = size - (size >= 20 ? 6 : size >= 16 ? 4 : 1), inset = (size - iconSize) / 2;
        g.pose().pushPose();
        g.pose().translate(x + inset, y + inset, 0);
        g.pose().scale(iconSize / 16, iconSize / 16, 1);
        g.renderItem(icon(node.icon()), 0, 0);
        g.pose().popPose();
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        // Above the item, which is drawn in front of plain fills.
        if (locked) octagon(g, x + 1, y + 1, size - 2, Math.max(0, cut - 1), 0x99000000);
        if (active) {
            // Once it is in a skill slot, the corner shows which.
            int slot = ClientSkillSlots.slots().indexOf(PlayerSkills.key(tree.id(), node.id()));
            if (slot >= 0) {
                float scale = size >= 16 ? 1 : 0.5f;
                g.pose().pushPose();
                g.pose().translate(x + 1, y + 1, 0);
                g.pose().scale(scale, scale, 1);
                g.fill(0, 0, 8, 10, 0xFF000000 | SLOTTED);
                g.drawString(font, Integer.toString(slot + 1), 1, 1, 0xFFFFFFFF, false);
                g.pose().popPose();
            }
        }
        // Below the frame, so the number hides neither the frame nor the icon.
        String label = rank + "/" + node.maxRank();
        if (size >= 16) {
            outlined(g, label, x + (size - font.width(label) + 1) / 2, y + size + 3, rank > 0 ? 0xFFFFFFFF : 0xFFBBBBBB);
        } else {
            g.pose().pushPose();
            g.pose().translate(x + (size - font.width(label) / 2f) / 2, y + size + 2, 0);
            g.pose().scale(0.5f, 0.5f, 1);
            outlined(g, label, 0, 0, rank > 0 ? 0xFFFFFFFF : 0xFFBBBBBB);
            g.pose().popPose();
        }
        g.pose().popPose();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (heldTooltip != null && heldTooltip.contains(mouseX, mouseY)) {
            String keyword = heldTooltip.keywordAt(mouseX, mouseY);
            if (keyword != null) pinnedKeyword = keyword.equals(pinnedKeyword) ? null : keyword;
            return true;
        }
        if (heldTooltip != null && definitionTooltip != null && definitionTooltip.contains(mouseX, mouseY)) return true;
        int slot = slotAt(mouseX, mouseY), option = optionAt(mouseX, mouseY);
        if (openSlot >= 0 || slot >= 0 && button == 0) {
            if (option >= 0) {
                String key = menuOptions().get(option);
                if (!key.equals(ClientSkillSlots.slots().get(openSlot))) ModNetwork.sendAssignSkill(openSlot, key);
            }
            // A click anywhere else closes the menu; one on another slot opens that slot's menu.
            openMenu(option < 0 && slot != openSlot ? slot : -1);
            click();
            return true;
        }
        Target target = button == 0 ? targetAt(mouseX, mouseY) : null;
        if (target != null && target.node() != null) {
            SkillTree tree = SkillTrees.CLIENT.get(target.tree());
            SkillNode node = tree == null ? null : tree.node(target.node());
            if (ClientSkillData.skills().canAllocate(tree, node) == PlayerSkills.AllocateResult.OK) {
                ModNetwork.sendAllocate(tree, node);
                click();
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void click() {
        if (minecraft != null) minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    /** 1 to 4 over a learned active talent puts it in that skill slot, or takes it out if it is already there. */
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE && openSlot >= 0) {
            openMenu(-1);
            return true;
        }
        int slot = keyCode - GLFW.GLFW_KEY_1;
        Target target = pinned != null ? pinned : hoverAt(mouseAtX, mouseAtY);
        if (slot >= 0 && slot < SkillSlots.SLOTS && target != null && target.node() != null) {
            String key = PlayerSkills.key(target.tree(), target.node());
            if (ActiveSkills.node(SkillTrees.CLIENT, key) != null && ClientSkillData.skills().rank(target.tree(), target.node()) > 0) {
                ModNetwork.sendAssignSkill(slot, key.equals(ClientSkillSlots.slots().get(slot)) ? "" : key);
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (button == 0 && openSlot < 0 && inView(mouseX, mouseY)) {
            pan(dragX, dragY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (openSlot >= 0) {
            scrollMenu(-(int) Math.signum(scrollY));
            return true;
        }
        if (inView(mouseX, mouseY)) {
            // With nothing to scroll vertically, the wheel moves sideways.
            if (contentH <= viewBottom() - viewTop()) pan((scrollX + scrollY) * 16, 0);
            else pan(scrollX * 16, scrollY * 16);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private void pan(double x, double y) {
        panX += x;
        panY += y;
        clampPan();
    }

    /** Keeps the grid from being moved out of view; a grid that fits does not move at all. */
    private void clampPan() {
        panX = Mth.clamp(panX, Math.min(0, panelW - contentW), 0);
        panY = Mth.clamp(panY, Math.min(0, viewBottom() - viewTop() - contentH), 0);
    }

    private int viewTop() {
        return top + HEADER;
    }

    private int viewBottom() {
        return top + panelH - FOOTER - SLOT_ROW;
    }

    private boolean inView(double x, double y) {
        return x >= left && x < left + panelW && y >= viewTop() && y < viewBottom();
    }

    /** What the mouse points at: a line of the open menu, the talent in a skill slot, or something in the trees. */
    private Target hoverAt(double mouseX, double mouseY) {
        boolean inMenu = openSlot >= 0 && contains(menuArea(), mouseX, mouseY);
        int slot = slotAt(mouseX, mouseY), option = optionAt(mouseX, mouseY);
        if (!inMenu && slot < 0) return openSlot >= 0 ? null : targetAt(mouseX, mouseY);
        String key = option >= 0 ? menuOptions().get(option) : inMenu ? "" : ClientSkillSlots.slots().get(slot);
        SkillNode node = ActiveSkills.node(SkillTrees.CLIENT, key);
        return node == null ? null : new Target(ResourceLocation.parse(key.substring(0, key.indexOf('#'))), node.id());
    }

    private Target targetAt(double mouseX, double mouseY) {
        if (mouseX < left || mouseX >= left + panelW || mouseY < top || mouseY >= viewBottom()) return null;
        int column = (int) Math.floor((mouseX - left - (int) panX) / colW);
        if (column < 0 || column >= trees.size()) return null;
        SkillTree tree = trees.get(column);
        if (mouseY < viewTop()) return new Target(tree.id(), null);
        for (SkillNode node : tree.nodes().values()) {
            int x = nodeX(column, node), y = nodeY(node);
            if (mouseX >= x && mouseX < x + nodeSize && mouseY >= y && mouseY < y + nodeSize) return new Target(tree.id(), node.id());
        }
        return null;
    }

    private int columnX(int column) {
        return left + (int) panX + column * colW;
    }

    private int nodeX(int column, SkillNode node) {
        return columnX(column) + PAD + node.x() * cellX + (cellX - nodeSize) / 2;
    }

    private int nodeY(SkillNode node) {
        return viewTop() + PAD + (int) panY + node.y() * cellY + (cellY - nodeSize) / 2;
    }

    private ItemStack icon(String id) {
        return SkillIcons.get(id);
    }

    private static int darker(int rgb) {
        int r = (rgb >> 16 & 0xFF) / 2, gr = (rgb >> 8 & 0xFF) / 2, b = (rgb & 0xFF) / 2;
        return r << 16 | gr << 8 | b;
    }
}
