package net.scorchedskills.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.keyword.KeywordText;
import net.scorchedskills.skill.SkillEffect;
import net.scorchedskills.skill.SkillNode;
import net.scorchedskills.skill.SkillTree;
import net.scorchedskills.skill.SkillTrees;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;

/** Checks that nothing players read is missing from the language files. */
@GameTestHolder(ScorchedSkills.MODID)
@PrefixGameTestTemplate(false)
public final class LangGameTests {
    private static final String TEMPLATE = "igloo/top";
    private static final String NS = "minecraft";

    private static JsonObject lang(String code) {
        String path = "/assets/scorched_skills/lang/" + code + ".json";
        try (Reader r = new InputStreamReader(ScorchedSkills.class.getResourceAsStream(path), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(r).getAsJsonObject();
        } catch (Exception e) {
            throw new IllegalStateException("cannot read " + path, e);
        }
    }

    private static Set<String> keywords(String text) {
        Set<String> out = new TreeSet<>();
        Matcher m = KeywordText.MARKUP.matcher(text);
        while (m.find()) out.add(m.group(1));
        return out;
    }

    private static void none(GameTestHelper t, List<String> problems) {
        t.assertTrue(problems.isEmpty(), String.join("; ", problems));
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void spanishMatchesEnglish(GameTestHelper t) {
        JsonObject en = lang("en_us");
        List<String> problems = new ArrayList<>();
        for (String code : List.of("es_es", "es_mx", "es_ar", "es_cl", "es_ec", "es_uy", "es_ve")) {
            JsonObject es = lang(code);
            Set<String> all = new TreeSet<>(en.keySet());
            all.addAll(es.keySet());
            for (String key : all) {
                if (!en.has(key) || !es.has(key)) {
                    problems.add(key + " is missing from " + (en.has(key) ? code : "en_us"));
                    continue;
                }
                String a = en.get(key).getAsString(), b = es.get(key).getAsString();
                if (a.split("%s", -1).length != b.split("%s", -1).length) problems.add(code + " " + key + " has a different number of %s");
                if (!keywords(a).equals(keywords(b))) problems.add(code + " " + key + " marks different keywords");
            }
        }
        none(t, problems);
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void treesAndKeywordsAreTranslated(GameTestHelper t) {
        JsonObject en = lang("en_us");
        List<String> problems = new ArrayList<>();
        Set<String> unused = new TreeSet<>(en.keySet());
        unused.removeIf(k -> !k.startsWith("skill."));
        Set<String> used = new TreeSet<>(List.of("pistol", "magnum", "smg", "rifle", "lmg", "shotgun", "sniper", "heavy",
                "flamethrower", "shock", "plasma", "laser", "special", "gun", "bullet", "projectile", "explosive", "fire",
                "melee", "energy", "sculk", "toxic", "shell", "black_powder", "any", "fall", "aiming", "hip_fire",
                "close_range", "long_range", "target_burning", "target_undead", "low_health"));
        for (SkillTree tree : SkillTrees.SERVER.all()) {
            List<String> keys = new ArrayList<>(List.of(tree.name(), tree.description(), tree.lore()));
            List<SkillEffect> effects = new ArrayList<>();
            for (SkillNode node : tree.nodes().values()) {
                keys.add(node.name());
                keys.add(node.description());
                keys.add(node.lore());
                effects.addAll(node.effects());
            }
            for (String key : keys) {
                unused.remove(key);
                if (en.has(key)) used.addAll(keywords(en.get(key).getAsString()));
                else problems.add("no text for " + key);
            }
            for (SkillEffect e : effects) {
                used.addAll(e.condition().all());
                used.addAll(e.condition().any());
                used.addAll(e.condition().none());
                used.addAll(e.grant());
            }
        }
        for (String key : unused) problems.add(key + " belongs to no tree or skill");
        for (String k : used) {
            if (k.contains(":")) continue; // named by the item or enchantment itself
            for (String part : List.of("name", "desc")) {
                String key = "keyword.scorched_skills." + k + "." + part;
                if (!en.has(key)) problems.add("no text for " + key);
            }
        }
        none(t, problems);
    }
}
