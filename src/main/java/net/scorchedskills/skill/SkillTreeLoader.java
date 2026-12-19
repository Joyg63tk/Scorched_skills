package net.scorchedskills.skill;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.scorchedskills.ScorchedSkills;

import java.util.LinkedHashMap;
import java.util.Map;

/** Loads data/&lt;namespace&gt;/scorched_skills/trees/*.json. */
public class SkillTreeLoader extends SimpleJsonResourceReloadListener {
    public SkillTreeLoader() {
        super(new Gson(), "scorched_skills/trees");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> map, ResourceManager manager, ProfilerFiller profiler) {
        Map<ResourceLocation, JsonObject> json = new LinkedHashMap<>();
        map.forEach((id, el) -> {
            if (el.isJsonObject()) json.put(id, el.getAsJsonObject());
        });
        SkillTrees.SERVER.load(json);
        ScorchedSkills.LOGGER.info("Loaded {} skill trees", SkillTrees.SERVER.all().size());
    }
}
