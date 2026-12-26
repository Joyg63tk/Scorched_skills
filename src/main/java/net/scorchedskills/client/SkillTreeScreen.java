package net.scorchedskills.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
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
import net.scorchedskills.arcana.PlayerArcana;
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
 * dragged or scrolled.
 */
public class SkillTreeScreen extends Screen {
    private static final int MARGIN = 6;
    private static final int HEADER = 22;
    private static final int FOOTER = 28;
    private static final int PAD = 4;
    private static final int MIN_GRID_W = 4, MIN_GRID_H = 5;
    private static final int MIN_CELL = 15, MAX_CELL = 44;
    private static final int MIN_ROW = 27;
    private static final int ACTIVE = 0xC7A8FF, SLOTTED = 0x5B2FBF, LORE = 0xB8A07A;

    private List<SkillTree> trees = List.of();
    private int left, top, panelW, panelH;
    private int colW, cellX, cellY, nodeSize, contentW, contentH;
    private double panX, panY;
    private int seenRevision = -1;
    private double mouseAtX, mouseAtY;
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
        int availW = width - 2 * MARGIN, availH = height - 2 * MARGIN - HEADER - FOOTER;
        cellX = Mth.clamp((availW / columns - 2 * PAD) / gridW, MIN_CELL, MAX_CELL);
        cellY = Mth.clamp((availH - 2 * PAD) / gridH, MIN_ROW, MAX_CELL);
        nodeSize = cellX >= 27 && cellY >= 30 ? 24 : cellX >= 22 ? 20 : 13;
        colW = gridW * cellX + 2 * PAD;
        contentW = columns * colW;
        contentH = gridH * cellY + 2 * PAD;
        panelW = Math.min(availW, contentW);
        panelH = HEADER + FOOTER + Math.min(availH, contentH);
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

        Target hovered = targetAt(mouseX, mouseY);
        g.enableScissor(left, top, left + panelW, top + panelH - FOOTER);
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
        g.renderOutline(left, top, panelW, panelH, 0xFF444444);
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
        if (lines == null) return;
        KeywordTooltip tip = KeywordTooltip.atMouse(font, lines, held ? pinX : mouseX, held ? pinY : mouseY, width, height);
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
        if (!description.isEmpty()) lines.addAll(font.split(KeywordText.parse(description), 200));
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
        if (!description.isEmpty()) lines.addAll(font.split(KeywordText.parse(description), 200));
        addLore(lines, node.lore());
        lines.add(Component.translatable("gui.scorched_skills.cost", node.cost()).withStyle(ChatFormatting.DARK_AQUA).getVisualOrderText());
        if (node.active() != null) {
            lines.add(Component.translatable("gui.scorched_skills.active", node.active().arcana(), node.active().cooldown() / 20)
                    .withStyle(s -> s.withColor(ACTIVE)).getVisualOrderText());
            if (rank > 0) {
                int slot = ClientArcana.slots().indexOf(PlayerSkills.key(tree.id(), node.id()));
                lines.add((slot < 0 ? Component.translatable("gui.scorched_skills.slot_none")
                        : Component.translatable("gui.scorched_skills.slot", slot + 1, ClientSetup.USE_SKILL[slot].getTranslatedKeyMessage()))
                        .withStyle(ChatFormatting.GRAY).getVisualOrderText());
                lines.addAll(font.split(Component.translatable("gui.scorched_skills.slot_hint", PlayerArcana.SLOTS).withStyle(ChatFormatting.DARK_GRAY), 200));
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
        if (!lore.isEmpty()) lines.addAll(font.split(Component.literal(lore).withStyle(s -> s.withColor(LORE).withItalic(true)), 200));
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
                int midY = (py + cy) / 2;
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

    private void renderNode(GuiGraphics g, PlayerSkills skills, SkillTree tree, SkillNode node, int x, int y, boolean over) {
        int rank = skills.rank(tree.id(), node.id());
        PlayerSkills.AllocateResult can = skills.canAllocate(tree, node);
        int border;
        if (rank >= node.maxRank()) border = 0xFF000000 | tree.color();
        else if (can == PlayerSkills.AllocateResult.OK) border = 0xFFFFDD55;
        else if (rank > 0) border = 0xFF000000 | darker(tree.color());
        else border = 0xFF555555;
        int bg = rank > 0 ? 0xFF2A2A30 : 0xFF18181B;
        int size = nodeSize, inset = (size - 16) / 2;
        g.fill(x - 1, y - 1, x + size + 1, y + size + 1, border);
        g.fill(x + 1, y + 1, x + size - 1, y + size - 1, over ? 0xFF3A3A44 : bg);
        if (size >= 16) {
            g.renderItem(icon(node.icon()), x + inset, y + inset);
        } else {
            // Small windows: shrink the icon to fit the node.
            g.pose().pushPose();
            g.pose().translate(x + 0.5f, y + 0.5f, 0);
            g.pose().scale((size - 1) / 16f, (size - 1) / 16f, 1);
            g.renderItem(icon(node.icon()), 0, 0);
            g.pose().popPose();
        }
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        // Above the item, which is drawn in front of plain fills.
        if (rank == 0 && can != PlayerSkills.AllocateResult.OK) g.fill(x + 1, y + 1, x + size - 1, y + size - 1, 0x99000000);
        if (node.active() != null) {
            // A marked corner says "active"; once it is in a skill slot, the corner shows which.
            int slot = ClientArcana.slots().indexOf(PlayerSkills.key(tree.id(), node.id()));
            if (slot < 0) {
                g.fill(x + 1, y + 1, x + 5, y + 5, 0xFF000000 | ACTIVE);
            } else {
                float scale = size >= 16 ? 1 : 0.5f;
                g.pose().pushPose();
                g.pose().translate(x + 1, y + 1, 0);
                g.pose().scale(scale, scale, 1);
                g.fill(0, 0, 8, 10, 0xFF000000 | SLOTTED);
                g.drawString(font, Integer.toString(slot + 1), 1, 1, 0xFFFFFFFF, false);
                g.pose().popPose();
            }
        }
        String label = rank + "/" + node.maxRank();
        if (size >= 16) {
            g.drawString(font, label, x + size - font.width(label), y + size - 6, rank > 0 ? 0xFFFFFFFF : 0xFF999999);
        } else {
            g.pose().pushPose();
            g.pose().translate(x + size + 1, y + size - 3, 0);
            g.pose().scale(0.5f, 0.5f, 1);
            g.drawString(font, label, -font.width(label), 0, rank > 0 ? 0xFFFFFFFF : 0xFF999999);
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
        Target target = button == 0 ? targetAt(mouseX, mouseY) : null;
        if (target != null && target.node() != null) {
            SkillTree tree = SkillTrees.CLIENT.get(target.tree());
            SkillNode node = tree == null ? null : tree.node(target.node());
            if (ClientSkillData.skills().canAllocate(tree, node) == PlayerSkills.AllocateResult.OK) {
                ModNetwork.sendAllocate(tree, node);
                if (minecraft != null) {
                    minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                }
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    /** 1 to 4 over a learned active talent puts it in that skill slot, or takes it out if it is already there. */
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        int slot = keyCode - GLFW.GLFW_KEY_1;
        Target target = pinned != null ? pinned : targetAt(mouseAtX, mouseAtY);
        if (slot >= 0 && slot < PlayerArcana.SLOTS && target != null && target.node() != null) {
            String key = PlayerSkills.key(target.tree(), target.node());
            if (ActiveSkills.node(SkillTrees.CLIENT, key) != null && ClientSkillData.skills().rank(target.tree(), target.node()) > 0) {
                ModNetwork.sendAssignSkill(slot, key.equals(ClientArcana.slots().get(slot)) ? "" : key);
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (button == 0 && inView(mouseX, mouseY)) {
            pan(dragX, dragY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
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
        return top + panelH - FOOTER;
    }

    private boolean inView(double x, double y) {
        return x >= left && x < left + panelW && y >= viewTop() && y < viewBottom();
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
