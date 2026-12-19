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

    public static SkillTree parse(ResourceLocation id, JsonObject json) {
        Map<String, SkillNode> nodes = new LinkedHashMap<>();
        for (JsonElement el : GsonHelper.getAsJsonArray(json, "nodes", new JsonArray())) {
            SkillNode node = parseNode(el.getAsJsonObject());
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
                GsonHelper.getAsString(json, "name", id.getPath()),
                GsonHelper.getAsString(json, "description", ""),
                GsonHelper.getAsString(json, "icon", "minecraft:iron_sword"),
                parseColor(GsonHelper.getAsString(json, "color", "#AAAAAA")),
                GsonHelper.getAsInt(json, "order", 100),
                Condition.strings(json.get("class_weapons")),
                effects(GsonHelper.getAsJsonArray(json, "innate", new JsonArray())),
                GsonHelper.getAsString(json, "innate_description", ""),
                nodes
        );
    }

    private static SkillNode parseNode(JsonObject obj) {
        String id = GsonHelper.getAsString(obj, "id");
        try {
            return new SkillNode(
                    id,
                    GsonHelper.getAsString(obj, "name", id),
                    GsonHelper.getAsString(obj, "description", ""),
                    GsonHelper.getAsString(obj, "icon", "minecraft:paper"),
                    GsonHelper.getAsInt(obj, "x", 0),
                    GsonHelper.getAsInt(obj, "y", 0),
                    Math.max(1, GsonHelper.getAsInt(obj, "max_rank", 1)),
                    Math.max(0, GsonHelper.getAsInt(obj, "cost", 1)),
                    Math.max(0, GsonHelper.getAsInt(obj, "tree_points", 0)),
                    Condition.strings(obj.get("requires")),
                    effects(GsonHelper.getAsJsonArray(obj, "effects", new JsonArray()))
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
