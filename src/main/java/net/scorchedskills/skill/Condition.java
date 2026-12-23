package net.scorchedskills.skill;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * A keyword test. "when" keywords must all be present, at least one keyword of each "when_any" group
 * must be present, and no "unless" keyword may be present. "when_any" is one list (one group) or a
 * list of lists (several groups, all of which must match).
 */
public record Condition(List<String> all, List<List<String>> anyGroups, List<String> none) {
    public static final Condition ALWAYS = new Condition(List.of(), List.of(), List.of());

    public boolean test(Set<String> keywords) {
        for (String k : all) if (!keywords.contains(k)) return false;
        for (List<String> group : anyGroups) {
            boolean found = false;
            for (String k : group) if (keywords.contains(k)) { found = true; break; }
            if (!found) return false;
        }
        for (String k : none) if (keywords.contains(k)) return false;
        return true;
    }

    public boolean isAlways() {
        return all.isEmpty() && anyGroups.isEmpty() && none.isEmpty();
    }

    /** Every keyword in "when_any", across all groups. */
    public List<String> any() {
        List<String> out = new ArrayList<>();
        anyGroups.forEach(out::addAll);
        return out;
    }

    public static Condition parse(JsonObject obj) {
        List<List<String>> groups = new ArrayList<>();
        JsonElement any = obj.get("when_any");
        if (any != null && any.isJsonArray() && !any.getAsJsonArray().isEmpty() && any.getAsJsonArray().get(0).isJsonArray()) {
            for (JsonElement g : any.getAsJsonArray()) groups.add(strings(g));
        } else if (any != null) {
            List<String> g = strings(any);
            if (!g.isEmpty()) groups.add(g);
        }
        return new Condition(strings(obj.get("when")), List.copyOf(groups), strings(obj.get("unless")));
    }

    static List<String> strings(JsonElement el) {
        List<String> out = new ArrayList<>();
        if (el == null || el.isJsonNull()) return out;
        if (el.isJsonArray()) {
            JsonArray arr = el.getAsJsonArray();
            for (JsonElement e : arr) out.add(e.getAsString().toLowerCase(Locale.ROOT));
        } else {
            out.add(el.getAsString().toLowerCase(Locale.ROOT));
        }
        return List.copyOf(out);
    }
}
