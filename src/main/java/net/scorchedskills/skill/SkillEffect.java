package net.scorchedskills.skill;

import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

import java.util.List;
import java.util.Locale;

/**
 * One effect of a skill node. Parsed from JSON, evaluated on the server.
 *
 * @param trigger when an action effect happens; null for passive effects
 * @param self    whether apply_effect and ignite hit the player instead of the target
 * @param mode    the fire mode a fire_mode effect gives
 */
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
        List<String> grant,
        Trigger trigger,
        boolean self,
        String mode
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

        Trigger trigger = switch (type) {
            case APPLY_EFFECT, IGNITE -> Trigger.ON_HIT;
            case LOAD_AMMO -> Trigger.ON_KILL;
            default -> null;
        };
        if (obj.has("trigger")) {
            if (trigger == null) throw new IllegalArgumentException(type + " is passive and takes no \"trigger\"");
            trigger = Trigger.parse(GsonHelper.getAsString(obj, "trigger"));
        }
        // Nothing is left to hit after a kill or a reload, so those default to the player.
        String target = GsonHelper.getAsString(obj, "target", trigger == Trigger.ON_HIT ? "target" : "self").toLowerCase(Locale.ROOT);
        if (!target.equals("self") && !target.equals("target")) throw new IllegalArgumentException("\"target\" must be self or target");
        if (target.equals("target") && trigger == Trigger.ON_RELOAD) throw new IllegalArgumentException("on_reload has no target; use \"target\": \"self\"");

        double value = switch (type) {
            case ENCHANTMENT -> GsonHelper.getAsInt(obj, "level", 1);
            case LOAD_AMMO -> GsonHelper.getAsInt(obj, "value", 1);
            default -> GsonHelper.getAsDouble(obj, "value", 0.0);
        };
        String mode = GsonHelper.getAsString(obj, "mode", "automatic").toLowerCase(Locale.ROOT);

        SkillEffect effect = new SkillEffect(
                type,
                Condition.parse(obj),
                value,
                GsonHelper.getAsDouble(obj, "chance", 1.0),
                GsonHelper.getAsDouble(obj, "multiplier", 1.5),
                GsonHelper.getAsDouble(obj, "seconds", 3.0),
                GsonHelper.getAsInt(obj, "duration", 60),
                GsonHelper.getAsInt(obj, "amplifier", 0),
                id,
                op,
                Condition.strings(obj.get("grant")),
                trigger,
                target.equals("self"),
                mode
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
        if (type == EffectType.LOAD_AMMO && value < 1) {
            throw new IllegalArgumentException("load_ammo needs \"value\" of at least 1 round");
        }
        if (type == EffectType.FIRE_MODE && !mode.equals("automatic")) {
            throw new IllegalArgumentException("fire_mode only supports \"mode\": \"automatic\"");
        }
        return effect;
    }
}
