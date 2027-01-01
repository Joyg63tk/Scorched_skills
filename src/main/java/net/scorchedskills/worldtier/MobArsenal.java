package net.scorchedskills.worldtier;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.scorchedskills.ScorchedSkills;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What mobs carry in each world tier, from data/&lt;namespace&gt;/scorched_skills/mob_arsenal/&lt;tier&gt;.json.
 * Items that do not exist are left out with a warning.
 */
public class MobArsenal extends SimpleJsonResourceReloadListener {
    /** Apotheosis' world tiers in order. Scorched Guns' raid levels 1 to 5 follow the same order. */
    public static final List<String> TIERS = List.of("haven", "frontier", "ascent", "summit", "pinnacle");

    private static Map<String, Arsenal> arsenals = Map.of();

    public record Arsenal(List<Item> guns, List<Item> eliteGuns, Map<EquipmentSlot, Item> eliteArmor, float dropChance, int aiDifficulty) {
        static final Arsenal EMPTY = new Arsenal(List.of(), List.of(), Map.of(), 0, 1);
    }

    public MobArsenal() {
        super(new Gson(), "scorched_skills/mob_arsenal");
    }

    public static Arsenal get(int tier) {
        return tier < 0 || tier >= TIERS.size() ? Arsenal.EMPTY : arsenals.getOrDefault(TIERS.get(tier), Arsenal.EMPTY);
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> map, ResourceManager manager, ProfilerFiller profiler) {
        Map<String, Arsenal> read = new HashMap<>();
        map.forEach((id, el) -> {
            try {
                if (!TIERS.contains(id.getPath())) throw new IllegalArgumentException("there is no such world tier");
                JsonObject obj = el.getAsJsonObject();
                Map<EquipmentSlot, Item> armor = new EnumMap<>(EquipmentSlot.class);
                for (Map.Entry<String, JsonElement> e : GsonHelper.getAsJsonObject(obj, "elite_armor", new JsonObject()).entrySet()) {
                    addItem(id, e.getValue().getAsString(), item -> armor.put(EquipmentSlot.byName(e.getKey()), item));
                }
                read.put(id.getPath(), new Arsenal(items(id, obj, "guns"), items(id, obj, "elite_guns"), armor,
                        GsonHelper.getAsFloat(obj, "drop_chance", 0.08f), GsonHelper.getAsInt(obj, "ai_difficulty", 1)));
            } catch (RuntimeException e) {
                ScorchedSkills.LOGGER.error("Skipping mob arsenal {}: {}", id, e.getMessage());
            }
        });
        arsenals = read;
    }

    private static List<Item> items(ResourceLocation file, JsonObject obj, String key) {
        List<Item> out = new ArrayList<>();
        for (JsonElement el : GsonHelper.getAsJsonArray(obj, key)) addItem(file, el.getAsString(), out::add);
        return List.copyOf(out);
    }

    private static void addItem(ResourceLocation file, String id, java.util.function.Consumer<Item> add) {
        BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(id)).ifPresentOrElse(add,
                () -> ScorchedSkills.LOGGER.warn("Mob arsenal {} names an unknown item: {}", file, id));
    }
}
