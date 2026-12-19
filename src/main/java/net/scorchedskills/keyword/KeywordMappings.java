package net.scorchedskills.keyword;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.scorchedskills.ScorchedSkills;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Data-driven keyword sources, loaded from data/&lt;namespace&gt;/scorched_skills/keyword_mappings/*.json.
 * Each file may hold "items" (gun or ammo item id to keywords), "weapon_types" and "advantages"
 * (Scorched Guns weaponType / projectile advantage to keywords). Files are merged.
 */
public class KeywordMappings extends SimpleJsonResourceReloadListener {
    private static Map<String, Set<String>> items = Map.of();
    private static Map<String, Set<String>> weaponTypes = Map.of();
    private static Map<String, Set<String>> advantages = Map.of();

    public KeywordMappings() {
        super(new Gson(), "scorched_skills/keyword_mappings");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> map, ResourceManager manager, ProfilerFiller profiler) {
        Map<String, Set<String>> i = new HashMap<>(), w = new HashMap<>(), a = new HashMap<>();
        map.forEach((id, el) -> {
            try {
                JsonObject obj = el.getAsJsonObject();
                merge(obj, "items", i);
                merge(obj, "weapon_types", w);
                merge(obj, "advantages", a);
            } catch (RuntimeException e) {
                ScorchedSkills.LOGGER.error("Skipping keyword mapping {}: {}", id, e.getMessage());
            }
        });
        items = i;
        weaponTypes = w;
        advantages = a;
    }

    private static void merge(JsonObject obj, String key, Map<String, Set<String>> into) {
        if (!obj.has(key)) return;
        for (Map.Entry<String, JsonElement> e : obj.getAsJsonObject(key).entrySet()) {
            Set<String> set = into.computeIfAbsent(e.getKey().toLowerCase(Locale.ROOT), k -> new HashSet<>());
            for (JsonElement k : e.getValue().getAsJsonArray()) set.add(k.getAsString().toLowerCase(Locale.ROOT));
        }
    }

    public static Set<String> forItem(ResourceLocation id) {
        return items.getOrDefault(id.toString(), Set.of());
    }

    public static Set<String> forWeaponType(String type) {
        return weaponTypes.getOrDefault(type, Set.of());
    }

    public static Set<String> forAdvantage(String advantage) {
        return advantages.getOrDefault(advantage, Set.of());
    }
}
