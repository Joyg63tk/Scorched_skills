package net.scorchedskills.skill;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.resources.ResourceLocation;
import net.scorchedskills.ScorchedSkills;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The loaded skill trees. One instance holds the server's copy (from datapacks) and one the
 * client's copy (synced from the server), so singleplayer never mixes the two.
 */
public final class SkillTrees {
    public static final SkillTrees SERVER = new SkillTrees();
    public static final SkillTrees CLIENT = new SkillTrees();
    private static final Gson GSON = new Gson();

    private Map<ResourceLocation, SkillTree> trees = Map.of();
    private Map<String, String> rawJson = Map.of();

    public static SkillTrees get(boolean clientSide) {
        return clientSide ? CLIENT : SERVER;
    }

    /** Replaces all trees with these JSON documents; bad files are logged and skipped. */
    public void load(Map<ResourceLocation, JsonObject> json) {
        Map<ResourceLocation, SkillTree> parsed = new LinkedHashMap<>();
        Map<String, String> raw = new LinkedHashMap<>();
        for (Map.Entry<ResourceLocation, JsonObject> e : json.entrySet()) {
            try {
                parsed.put(e.getKey(), SkillTreeParser.parse(e.getKey(), e.getValue()));
                raw.put(e.getKey().toString(), GSON.toJson(e.getValue()));
            } catch (RuntimeException ex) {
                ScorchedSkills.LOGGER.error("Skipping skill tree {}: {}", e.getKey(), ex.getMessage());
            }
        }
        List<SkillTree> sorted = new ArrayList<>(parsed.values());
        sorted.sort(Comparator.comparingInt(SkillTree::order).thenComparing(t -> t.id().toString()));
        Map<ResourceLocation, SkillTree> ordered = new LinkedHashMap<>();
        for (SkillTree t : sorted) ordered.put(t.id(), t);
        this.trees = ordered;
        this.rawJson = raw;
    }

    public void loadRaw(Map<String, String> raw) {
        Map<ResourceLocation, JsonObject> json = new LinkedHashMap<>();
        raw.forEach((k, v) -> json.put(ResourceLocation.parse(k), JsonParser.parseString(v).getAsJsonObject()));
        load(json);
    }

    public Map<String, String> rawJson() {
        return rawJson;
    }

    public Collection<SkillTree> all() {
        return trees.values();
    }

    public SkillTree get(ResourceLocation id) {
        return id == null ? null : trees.get(id);
    }
}
