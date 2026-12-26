package net.scorchedskills.skill;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Turns a tree JSON file into a {@link SkillTree}. Used by the server loader and the client sync. */
public final class SkillTreeParser {
    private SkillTreeParser() {}

    /**
     * Names, descriptions and lore are translation keys or plain text. Left out of the file, they default to
     * skill.(namespace).(tree).name / .desc / .lore, and the same with (tree).(node). Lore may have no text.
     */
    public static SkillTree parse(ResourceLocation id, JsonObject json) {
        String lang = id.toLanguageKey("skill");
        Map<String, SkillNode> nodes = new LinkedHashMap<>();
        for (JsonElement el : GsonHelper.getAsJsonArray(json, "nodes", new JsonArray())) {
            SkillNode node = parseNode(lang, el.getAsJsonObject());
            if (nodes.put(node.id(), node) != null) {
                throw new IllegalArgumentException("Duplicate node id " + node.id());
            }
        }
        for (SkillNode node : nodes.values()) {
            for (String req : node.requires()) {
                if (!nodes.containsKey(req)) {
                    throw new IllegalArgumentException("Node " + node.id() + " requires unknown node " + req);
                }
            }
        }
        return new SkillTree(
                id,
                GsonHelper.getAsString(json, "name", lang + ".name"),
                GsonHelper.getAsString(json, "description", lang + ".desc"),
                GsonHelper.getAsString(json, "lore", lang + ".lore"),
                GsonHelper.getAsString(json, "icon", "minecraft:iron_sword"),
                parseColor(GsonHelper.getAsString(json, "color", "#AAAAAA")),
                GsonHelper.getAsInt(json, "order", 100),
                nodes
        );
    }

    /** Points needed in the tree, for a talent with no arrows into it: 5 per row unless "tree_points" says otherwise. */
    private static int treePoints(JsonObject obj) {
        if (obj.has("requires") && !Condition.strings(obj.get("requires")).isEmpty()) return 0;
        return Math.max(0, GsonHelper.getAsInt(obj, "tree_points", SkillNode.POINTS_PER_ROW * GsonHelper.getAsInt(obj, "y", 0)));
    }

    private static SkillNode parseNode(String treeLang, JsonObject obj) {
        String id = GsonHelper.getAsString(obj, "id");
        String lang = treeLang + "." + id;
        try {
            List<SkillEffect> effects = effects(GsonHelper.getAsJsonArray(obj, "effects", new JsonArray()));
            ActiveSkill active = obj.has("active") ? ActiveSkill.parse(GsonHelper.getAsJsonObject(obj, "active")) : null;
            if ((active != null) != effects.stream().anyMatch(e -> e.trigger() == Trigger.ON_USE)) {
                throw new IllegalArgumentException("a talent needs both \"active\" and an on_use effect, or neither");
            }
            return new SkillNode(
                    id,
                    GsonHelper.getAsString(obj, "name", lang + ".name"),
                    GsonHelper.getAsString(obj, "description", lang + ".desc"),
                    GsonHelper.getAsString(obj, "lore", lang + ".lore"),
                    GsonHelper.getAsString(obj, "icon", "minecraft:paper"),
                    GsonHelper.getAsInt(obj, "x", 0),
                    GsonHelper.getAsInt(obj, "y", 0),
                    Math.max(1, GsonHelper.getAsInt(obj, "max_rank", 1)),
                    Math.max(0, GsonHelper.getAsInt(obj, "cost", 1)),
                    treePoints(obj),
                    Condition.strings(obj.get("requires")),
                    effects,
                    active
            );
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Node " + id + ": " + e.getMessage(), e);
        }
    }

    private static List<SkillEffect> effects(JsonArray arr) {
        List<SkillEffect> out = new ArrayList<>();
        for (JsonElement el : arr) out.add(SkillEffect.parse(el.getAsJsonObject()));
        return List.copyOf(out);
    }

    private static int parseColor(String s) {
        String hex = s.startsWith("#") ? s.substring(1) : s;
        return Integer.parseInt(hex, 16) & 0xFFFFFF;
    }
}
