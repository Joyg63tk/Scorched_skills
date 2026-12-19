package net.scorchedskills.skill;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * A keyword test. "when" keywords must all be present, at least one "when_any" keyword must be
 * present (if any are given), and no "unless" keyword may be present.
 */
public record Condition(List<String> all, List<String> any, List<String> none) {
    public static final Condition ALWAYS = new Condition(List.of(), List.of(), List.of());

    public boolean test(Set<String> keywords) {
        for (String k : all) if (!keywords.contains(k)) return false;
        if (!any.isEmpty()) {
            boolean found = false;
            for (String k : any) if (keywords.contains(k)) { found = true; break; }
            if (!found) return false;
        }
        for (String k : none) if (keywords.contains(k)) return false;
        return true;
    }

    public boolean isAlways() {
        return all.isEmpty() && any.isEmpty() && none.isEmpty();
    }

    public static Condition parse(JsonObject obj) {
        return new Condition(strings(obj.get("when")), strings(obj.get("when_any")), strings(obj.get("unless")));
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
