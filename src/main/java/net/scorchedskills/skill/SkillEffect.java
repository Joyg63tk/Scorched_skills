package net.scorchedskills.skill;

import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

import java.util.List;
import java.util.Locale;

/** One effect of a skill node or class innate. Parsed from JSON, evaluated on the server. */
public record SkillEffect(
        EffectType type,
        Condition condition,
        double value,
        double chance,
        double multiplier,
        double seconds,
        int duration,
        int amplifier,
        ResourceLocation id,
        AttributeModifier.Operation operation,
        List<String> grant
) {
    public static SkillEffect parse(JsonObject obj) {
        EffectType type = EffectType.parse(GsonHelper.getAsString(obj, "type"));
        String idStr = obj.has("effect") ? GsonHelper.getAsString(obj, "effect")
                : obj.has("attribute") ? GsonHelper.getAsString(obj, "attribute")
                : obj.has("enchantment") ? GsonHelper.getAsString(obj, "enchantment") : null;
        ResourceLocation id = idStr == null ? null : ResourceLocation.parse(idStr);
        AttributeModifier.Operation op = switch (GsonHelper.getAsString(obj, "operation", "add_multiplied_base").toLowerCase(Locale.ROOT)) {
            case "add_value", "add" -> AttributeModifier.Operation.ADD_VALUE;
            case "add_multiplied_total", "multiply_total" -> AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL;
            default -> AttributeModifier.Operation.ADD_MULTIPLIED_BASE;
        };
        SkillEffect effect = new SkillEffect(
                type,
                Condition.parse(obj),
                type == EffectType.ENCHANTMENT ? GsonHelper.getAsInt(obj, "level", 1) : GsonHelper.getAsDouble(obj, "value", 0.0),
                GsonHelper.getAsDouble(obj, "chance", 1.0),
                GsonHelper.getAsDouble(obj, "multiplier", 1.5),
                GsonHelper.getAsDouble(obj, "seconds", 3.0),
                GsonHelper.getAsInt(obj, "duration", 60),
                GsonHelper.getAsInt(obj, "amplifier", 0),
                id,
                op,
                Condition.strings(obj.get("grant"))
        );
        if ((type == EffectType.APPLY_EFFECT || type == EffectType.ATTRIBUTE) && id == null) {
            throw new IllegalArgumentException(type + " needs an \"" + (type == EffectType.ATTRIBUTE ? "attribute" : "effect") + "\"");
        }
        if (type == EffectType.ENCHANTMENT && id == null) {
            throw new IllegalArgumentException("enchantment needs an \"enchantment\" id");
        }
        if (type == EffectType.GRANT_KEYWORDS && effect.grant.isEmpty()) {
            throw new IllegalArgumentException("grant_keywords needs a \"grant\" list");
        }
        return effect;
    }
}
