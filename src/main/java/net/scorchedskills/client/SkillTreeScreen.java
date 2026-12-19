package net.scorchedskills.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.keyword.KeywordText;
import net.scorchedskills.network.ModNetwork;
import net.scorchedskills.player.PlayerSkills;
import net.scorchedskills.skill.SkillNode;
import net.scorchedskills.skill.SkillTree;
import net.scorchedskills.skill.SkillTrees;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** One tab per class tree; click a node to spend a point, drag or scroll to pan the tree. */
public class SkillTreeScreen extends Screen {
    private static final int PANEL_W = 430;
    private static final int PANEL_H = 250;
    private static final int AREA_W = 240;
    private static final int CELL = 38;
    private static final int NODE = 24;
    private static ResourceLocation lastTab;

    private final Map<String, ItemStack> icons = new HashMap<>();
    private SkillTree selected;
    private int left, top;
    private double panX, panY;
    private int seenRevision = -1;

    /** Node whose tooltip is held in place, and where the mouse was when that started. */
    private String pinnedNode;
    private int pinX, pinY;
    /** Keyword clicked in the held tooltip; its definition stays open until the key is released. */
    private String pinnedKeyword;
    private KeywordTooltip heldTooltip, definitionTooltip;
    /** Keyword under the mouse in the side panel. */
    private String panelKeyword;

    public SkillTreeScreen() {
        super(Component.translatable("gui.scorched_skills.title"));
    }

    @Override
    protected void init() {
        left = (width - PANEL_W) / 2;
        top = (height - PANEL_H) / 2 + 10;
        seenRevision = ClientSkillData.revision();
        PlayerSkills skills = ClientSkillData.skills();

        List<SkillTree> trees = new ArrayList<>(SkillTrees.CLIENT.all());
        if (selected == null || SkillTrees.CLIENT.get(selected.id()) == null) {
            SkillTree pick = SkillTrees.CLIENT.get(lastTab);
            if (pick == null) pick = SkillTrees.CLIENT.get(skills.playerClass());
            if (pick == null && !trees.isEmpty()) pick = trees.get(0);
            selected = pick;
        } else {
            selected = SkillTrees.CLIENT.get(selected.id());
        }

        int tabW = trees.isEmpty() ? 0 : Math.min(72, PANEL_W / trees.size());
        for (int i = 0; i < trees.size(); i++) {
            SkillTree tree = trees.get(i);
            Button tab = Button.builder(Component.literal(KeywordText.text(tree.name())), b -> select(tree))
                    .bounds(left + i * tabW, top - 22, tabW - 2, 20).build();
            tab.active = tree != selected;
            addRenderableWidget(tab);
        }

        if (selected != null) {
            int colX = left + AREA_W + 10;
            int colW = PANEL_W - AREA_W - 18;
            if (skills.playerClass() == null) {
                addRenderableWidget(Button.builder(Component.translatable("gui.scorched_skills.choose_class", KeywordText.text(selected.name())),
                                b -> ModNetwork.sendChooseClass(selected))
                        .bounds(colX, top + PANEL_H - 80, colW, 20).build());
            }
            int cost = SkillsConfig.RESPEC_COST_LEVELS.get();
            Button reset = Button.builder(cost > 0
                            ? Component.translatable("gui.scorched_skills.reset_cost", cost)
                            : Component.translatable("gui.scorched_skills.reset"),
                    b -> ModNetwork.sendReset()).bounds(colX, top + PANEL_H - 26, colW, 20).build();
            reset.active = skills.spentPoints() > 0 || skills.playerClass() != null;
            addRenderableWidget(reset);
        }
    }

    private void select(SkillTree tree) {
        selected = tree;
        lastTab = tree.id();
        panX = panY = 0;
        pinnedNode = pinnedKeyword = null;
        rebuildWidgets();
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
        int color = selected == null ? 0xFF888888 : 0xFF000000 | selected.color();
        g.fill(left, top, left + PANEL_W, top + PANEL_H, 0xE0101014);
        g.renderOutline(left, top, PANEL_W, PANEL_H, color);
        g.fill(left + AREA_W, top + 4, left + AREA_W + 1, top + PANEL_H - 4, 0xFF333333);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        if (selected == null) {
            g.drawCenteredString(font, Component.translatable("gui.scorched_skills.no_trees"), width / 2, top + PANEL_H / 2, 0xFFFFFFFF);
            return;
        }
        PlayerSkills skills = ClientSkillData.skills();
        renderInfo(g, skills, mouseX, mouseY);

        SkillNode hovered = null;
        g.enableScissor(left + 1, top + 1, left + AREA_W, top + PANEL_H - 1);
        renderLinks(g, skills);
        for (SkillNode node : selected.nodes().values()) {
            int x = nodeX(node), y = nodeY(node);
            boolean over = inArea(mouseX, mouseY) && mouseX >= x && mouseX < x + NODE && mouseY >= y && mouseY < y + NODE;
            if (over) hovered = node;
            renderNode(g, skills, node, x, y, over);
        }
        g.disableScissor();

        renderTooltips(g, skills, hovered, mouseX, mouseY);
    }

    protected boolean isPinHeld() {
        return ClientSetup.isPinHeld();
    }

    private void renderTooltips(GuiGraphics g, PlayerSkills skills, SkillNode hovered, int mouseX, int mouseY) {
        heldTooltip = definitionTooltip = null;
        if (!isPinHeld()) {
            pinnedNode = pinnedKeyword = null;
        } else if (pinnedNode == null && hovered != null) {
            pinnedNode = hovered.id();
            pinX = mouseX;
            pinY = mouseY;
        }
        SkillNode pinned = pinnedNode == null ? null : selected.node(pinnedNode);
        SkillNode node = pinned != null ? pinned : hovered;
        if (node == null) {
            if (panelKeyword != null) {
                definitionTooltip = KeywordTooltip.atMouse(font, definitionLines(panelKeyword), mouseX, mouseY, width, height);
                definitionTooltip.render(g, 400);
            }
            return;
        }
        KeywordTooltip tip = KeywordTooltip.atMouse(font, nodeLines(skills, node),
                pinned != null ? pinX : mouseX, pinned != null ? pinY : mouseY, width, height);
        tip.render(g, 400);
        if (pinned == null) return;

        heldTooltip = tip;
        String keyword = tip.keywordAt(mouseX, mouseY);
        if (keyword == null) keyword = pinnedKeyword;
        if (keyword != null) {
            definitionTooltip = KeywordTooltip.beside(font, definitionLines(keyword), tip, mouseY, width, height);
            definitionTooltip.render(g, 450);
        }
    }

    private List<FormattedCharSequence> definitionLines(String keyword) {
        List<FormattedCharSequence> lines = new ArrayList<>();
        lines.add(KeywordText.name(keyword).copy().withStyle(s -> s.withColor(0x7FD4FF).withBold(true)).getVisualOrderText());
        Component definition = KeywordText.definition(keyword);
        if (!definition.getString().isEmpty()) lines.addAll(font.split(definition, 150));
        return lines;
    }

    /** Draws wrapped text with keywords in the side panel and returns the y below it. */
    private int panelText(GuiGraphics g, String text, int x, int y, int w, int color, int mouseX, int mouseY) {
        for (FormattedCharSequence line : font.split(KeywordText.parse(text), w)) {
            g.drawString(font, line, x, y, color);
            String keyword = KeywordTooltip.keywordAt(font, line, x, y, mouseX, mouseY);
            if (keyword != null) panelKeyword = keyword;
            y += 10;
        }
        return y;
    }

    private void renderInfo(GuiGraphics g, PlayerSkills skills, int mouseX, int mouseY) {
        panelKeyword = null;
        int x = left + AREA_W + 10;
        int w = PANEL_W - AREA_W - 18;
        int y = top + 8;
        g.renderItem(icon(selected.icon()), x, y - 2);
        g.drawString(font, Component.literal(KeywordText.text(selected.name())).withStyle(ChatFormatting.BOLD), x + 20, y + 2, 0xFF000000 | selected.color());
        y += 20;
        y = panelText(g, KeywordText.description(selected.description()), x, y, w, 0xFFBBBBBB, mouseX, mouseY);
        String innate = KeywordText.description(selected.innateDescription());
        if (!innate.isEmpty()) {
            y += 4;
            boolean mine = selected.id().equals(skills.playerClass());
            g.drawString(font, Component.translatable(mine ? "gui.scorched_skills.innate_active" : "gui.scorched_skills.innate"),
                    x, y, mine ? 0xFF55FF55 : 0xFF888888);
            y += 10;
            panelText(g, innate, x, y, w, mine ? 0xFFDDDDDD : 0xFF888888, mouseX, mouseY);
        }

        int fy = top + PANEL_H - 46;
        SkillTree cls = SkillTrees.CLIENT.get(skills.playerClass());
        if (cls != null) {
            g.drawString(font, Component.translatable("gui.scorched_skills.class", KeywordText.text(cls.name())), x, top + PANEL_H - 70, 0xFF000000 | cls.color());
        }
        g.drawString(font, Component.translatable("gui.scorched_skills.level", skills.level()), x, fy - 12, 0xFFFFFFFF);
        Component pts = Component.translatable("gui.scorched_skills.points", skills.unspentPoints());
        g.drawString(font, pts, x + w - font.width(pts), fy - 12, skills.unspentPoints() > 0 ? 0xFFFFDD55 : 0xFFAAAAAA);
        int need = PlayerSkills.xpToNext(skills.level());
        int filled = need <= 0 ? 0 : (int) (w * Math.min(1.0, skills.xp() / (double) need));
        g.fill(x, fy, x + w, fy + 5, 0xFF303030);
        g.fill(x, fy, x + filled, fy + 5, 0xFF000000 | selected.color());
        g.drawString(font, Component.translatable("gui.scorched_skills.xp", skills.xp(), need), x, fy + 8, 0xFF888888);
    }

    private void renderLinks(GuiGraphics g, PlayerSkills skills) {
        for (SkillNode node : selected.nodes().values()) {
            for (String req : node.requires()) {
                SkillNode parent = selected.node(req);
                if (parent == null) continue;
                boolean lit = skills.rank(selected.id(), parent.id()) > 0;
                int color = lit ? 0xFF000000 | selected.color() : 0xFF444444;
                int px = nodeX(parent) + NODE / 2, py = nodeY(parent) + NODE / 2;
                int cx = nodeX(node) + NODE / 2, cy = nodeY(node) + NODE / 2;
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

    private void renderNode(GuiGraphics g, PlayerSkills skills, SkillNode node, int x, int y, boolean over) {
        int rank = skills.rank(selected.id(), node.id());
        PlayerSkills.AllocateResult can = skills.canAllocate(selected, node);
        int border;
        if (rank >= node.maxRank()) border = 0xFF000000 | selected.color();
        else if (can == PlayerSkills.AllocateResult.OK) border = 0xFFFFDD55;
        else if (rank > 0) border = 0xFF000000 | darker(selected.color());
        else border = 0xFF555555;
        int bg = rank > 0 ? 0xFF2A2A30 : 0xFF18181B;
        g.fill(x - 1, y - 1, x + NODE + 1, y + NODE + 1, border);
        g.fill(x + 1, y + 1, x + NODE - 1, y + NODE - 1, over ? 0xFF3A3A44 : bg);
        g.renderItem(icon(node.icon()), x + 4, y + 4);
        if (rank == 0 && can != PlayerSkills.AllocateResult.OK) {
            g.fill(x + 1, y + 1, x + NODE - 1, y + NODE - 1, 0x99000000);
        }
        String label = rank + "/" + node.maxRank();
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        g.drawString(font, label, x + NODE - font.width(label), y + NODE - 6, rank > 0 ? 0xFFFFFFFF : 0xFF999999);
        g.pose().popPose();
    }

    private List<FormattedCharSequence> nodeLines(PlayerSkills skills, SkillNode node) {
        List<FormattedCharSequence> lines = new ArrayList<>();
        int rank = skills.rank(selected.id(), node.id());
        lines.add(Component.literal(KeywordText.text(node.name())).withStyle(s -> s.withColor(selected.color()).withBold(true)).getVisualOrderText());
        lines.add(Component.translatable("gui.scorched_skills.rank", rank, node.maxRank()).withStyle(ChatFormatting.GRAY).getVisualOrderText());
        String description = KeywordText.description(node.description());
        if (!description.isEmpty()) lines.addAll(font.split(KeywordText.parse(description), 200));
        int cost = skills.costOf(selected, node);
        lines.add(Component.translatable("gui.scorched_skills.cost", cost).withStyle(ChatFormatting.DARK_AQUA).getVisualOrderText());
        for (String req : node.requires()) {
            SkillNode parent = selected.node(req);
            if (parent != null && skills.rank(selected.id(), req) <= 0) {
                lines.add(Component.translatable("gui.scorched_skills.requires", KeywordText.text(parent.name())).withStyle(ChatFormatting.RED).getVisualOrderText());
            }
        }
        if (node.treePoints() > 0) {
            int spent = skills.pointsInTree(selected);
            lines.add(Component.translatable("gui.scorched_skills.tree_points", node.treePoints(), spent)
                    .withStyle(spent >= node.treePoints() ? ChatFormatting.DARK_GREEN : ChatFormatting.RED).getVisualOrderText());
        }
        if (KeywordText.hasKeywords(description)) {
            lines.add(Component.translatable("gui.scorched_skills.pin_hint", ClientSetup.PIN_TOOLTIP.getTranslatedKeyMessage())
                    .withStyle(ChatFormatting.DARK_GRAY).getVisualOrderText());
        }
        return lines;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (heldTooltip != null && heldTooltip.contains(mouseX, mouseY)) {
            String keyword = heldTooltip.keywordAt(mouseX, mouseY);
            if (keyword != null) pinnedKeyword = keyword.equals(pinnedKeyword) ? null : keyword;
            return true;
        }
        if (heldTooltip != null && definitionTooltip != null && definitionTooltip.contains(mouseX, mouseY)) return true;
        if (button == 0 && selected != null && inArea(mouseX, mouseY)) {
            PlayerSkills skills = ClientSkillData.skills();
            for (SkillNode node : selected.nodes().values()) {
                int x = nodeX(node), y = nodeY(node);
                if (mouseX >= x && mouseX < x + NODE && mouseY >= y && mouseY < y + NODE) {
                    if (skills.canAllocate(selected, node) == PlayerSkills.AllocateResult.OK) {
                        ModNetwork.sendAllocate(selected, node);
                        if (minecraft != null) {
                            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                        }
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (button == 0 && inArea(mouseX, mouseY)) {
            panX += dragX;
            panY += dragY;
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (inArea(mouseX, mouseY)) {
            panY += scrollY * 16;
            panX += scrollX * 16;
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private boolean inArea(double x, double y) {
        return x >= left && x < left + AREA_W && y >= top && y < top + PANEL_H;
    }

    private int nodeX(SkillNode node) {
        return left + 12 + node.x() * CELL + (int) panX;
    }

    private int nodeY(SkillNode node) {
        return top + 10 + node.y() * CELL + (int) panY;
    }

    private ItemStack icon(String id) {
        return icons.computeIfAbsent(id, k -> {
            ResourceLocation rl = ResourceLocation.tryParse(k);
            var item = rl == null ? Items.PAPER : BuiltInRegistries.ITEM.get(rl);
            return new ItemStack(item == Items.AIR ? Items.PAPER : item);
        });
    }

    private static int darker(int rgb) {
        int r = (rgb >> 16 & 0xFF) / 2, gr = (rgb >> 8 & 0xFF) / 2, b = (rgb & 0xFF) / 2;
        return r << 16 | gr << 8 | b;
    }
}
