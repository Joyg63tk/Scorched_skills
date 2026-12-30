package net.scorchedskills.skill;

import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * One effect of a skill node. Parsed from JSON, evaluated on the server.
 *
 * @param trigger   when an action effect happens; null for passive effects
 * @param target    who an action effect lands on: "target", "self", "nearby" (enemies within radius of
 *                  the player) or "hotbar" (load_ammo: another gun in the hotbar)
 * @param mode      the fire mode a fire_mode effect gives, or the way a launch goes: "look" or "move"
 * @param status    the status a grant_status effect gives, an extend_status effect extends or an arcana_shield effect needs
 * @param until     when that status ends early: "" (only its duration), "reload" or "shot"
 * @param maxStacks how many times that status can stack
 * @param radius    reach of nearby, explode, ricochet, fragment, blast, charge, strike, satchel, salvo, tether, decoy, cast_spell and arcana_drain
 * @param count     how many enemies fragment can hit, or how many rockets a salvo has
 * @param perStack  numeric effects are multiplied by the stacks of this status (empty: not)
 * @param effects   mob effects a vulnerability effect counts, or an extend_status effect extends
 * @param lift      upward speed of a launch
 * @param arcana    what a marked enemy's death pays
 * @param range     how far from the player an on_use effect, or cast_spell after a reload or a swap, reaches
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
        String target,
        String mode,
        String status,
        String until,
        int maxStacks,
        double radius,
        int count,
        String perStack,
        List<String> effects,
        double lift,
        double arcana,
        double range
) {
    private static final Set<EffectType> ONLY_ON_USE = EnumSet.of(EffectType.MARK, EffectType.LAUNCH, EffectType.CHARGE,
            EffectType.BLINK, EffectType.FAN, EffectType.STRIKE, EffectType.SENTRY, EffectType.WALL, EffectType.SATCHEL,
            EffectType.SALVO, EffectType.TETHER, EffectType.CORE_SURGE, EffectType.DECOY);
    private static final List<String> TARGETS = List.of("target", "self", "nearby", "hotbar");

    /** Whether apply_effect and ignite land on the player. */
    public boolean self() {
        return target.equals("self");
    }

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
            case APPLY_EFFECT, IGNITE, GRANT_STATUS, EXPLODE, RICOCHET, FRAGMENT -> Trigger.ON_HIT;
            case LOAD_AMMO, EXTEND_STATUS, CAST_SPELL -> Trigger.ON_KILL;
            case BLAST, MARK, LAUNCH, CHARGE, BLINK, FAN, STRIKE, SENTRY, WALL, SATCHEL, SALVO, TETHER, CORE_SURGE, DECOY -> Trigger.ON_USE;
            default -> null;
        };
        if (obj.has("trigger")) {
            if (trigger == null) throw new IllegalArgumentException(type + " is passive and takes no \"trigger\"");
            trigger = Trigger.parse(GsonHelper.getAsString(obj, "trigger"));
        }
        if ((type == EffectType.EXPLODE || type == EffectType.RICOCHET || type == EffectType.FRAGMENT) && trigger != Trigger.ON_HIT) {
            throw new IllegalArgumentException(type + " only works on_hit");
        }
        if (ONLY_ON_USE.contains(type) && trigger != Trigger.ON_USE) {
            throw new IllegalArgumentException(type + " only works on_use");
        }
        if (type == EffectType.CAST_SPELL && (trigger == Trigger.ON_HIT || trigger == Trigger.ON_USE)) {
            throw new IllegalArgumentException("cast_spell only works on_kill, on_reload or on_swap");
        }
        // Nothing is left to hit after a kill, a reload or a swap, so those default to the player.
        String target = GsonHelper.getAsString(obj, "target", trigger == Trigger.ON_HIT ? "target" : "self").toLowerCase(Locale.ROOT);
        if (!TARGETS.contains(target)) throw new IllegalArgumentException("\"target\" must be one of " + TARGETS);
        if (target.equals("target") && (trigger == Trigger.ON_RELOAD || trigger == Trigger.ON_SWAP || trigger == Trigger.ON_USE)) {
            throw new IllegalArgumentException(trigger.id() + " has no target; use \"target\": \"self\" or \"nearby\"");
        }
        if (target.equals("hotbar") && type != EffectType.LOAD_AMMO) throw new IllegalArgumentException("only load_ammo can target the hotbar");

        double value = switch (type) {
            case ENCHANTMENT -> GsonHelper.getAsInt(obj, "level", 1);
            case LOAD_AMMO, EXTRA_RELOAD_ROUNDS -> GsonHelper.getAsInt(obj, "value", 1);
            case EXPLODE, RICOCHET -> GsonHelper.getAsDouble(obj, "value", 1.0);
            case FRAGMENT -> GsonHelper.getAsDouble(obj, "value", 0.25);
            default -> GsonHelper.getAsDouble(obj, "value", 0.0);
        };
        double defaultRadius = switch (type) {
            case RICOCHET -> 16.0;
            case FRAGMENT, BLAST -> 6.0;
            case ARCANA_DRAIN -> 12.0;
            case CHARGE, SALVO -> 2.0;
            case STRIKE, DECOY -> 4.0;
            case SATCHEL -> 5.0;
            case TETHER -> 6.0;
            case CAST_SPELL -> 8.0;
            default -> 3.0;
        };
        double defaultRange = switch (type) {
            case MARK -> 64.0;
            case STRIKE -> 40.0;
            case SALVO -> 32.0;
            case TETHER -> 24.0;
            case FAN, SATCHEL -> 20.0;
            case SENTRY, DECOY, CAST_SPELL -> 16.0;
            case CHARGE -> 8.0;
            default -> 10.0;
        };
        String mode = GsonHelper.getAsString(obj, "mode", type == EffectType.LAUNCH ? "look" : "automatic").toLowerCase(Locale.ROOT);
        String until = GsonHelper.getAsString(obj, "until", "").toLowerCase(Locale.ROOT);
        if (!List.of("", "reload", "shot").contains(until)) throw new IllegalArgumentException("\"until\" must be reload or shot");
        List<String> effects = Condition.strings(obj.get("effects"));
        if (effects.isEmpty() && type != EffectType.EXTEND_STATUS) effects = List.of("minecraft:blindness", "minecraft:slowness", "minecraft:glowing");

        SkillEffect effect = new SkillEffect(
                type,
                Condition.parse(obj),
                value,
                GsonHelper.getAsDouble(obj, "chance", 1.0),
                GsonHelper.getAsDouble(obj, "multiplier", 1.5),
                GsonHelper.getAsDouble(obj, "seconds", 3.0),
                GsonHelper.getAsInt(obj, "duration", type == EffectType.GRANT_STATUS ? 200 : 60),
                GsonHelper.getAsInt(obj, "amplifier", 0),
                id,
                op,
                Condition.strings(obj.get("grant")),
                trigger,
                target,
                mode,
                GsonHelper.getAsString(obj, "status", "").toLowerCase(Locale.ROOT),
                until,
                Math.max(1, GsonHelper.getAsInt(obj, "max_stacks", 1)),
                GsonHelper.getAsDouble(obj, "radius", defaultRadius),
                Math.max(1, GsonHelper.getAsInt(obj, "count", 4)),
                GsonHelper.getAsString(obj, "per_stack", "").toLowerCase(Locale.ROOT),
                effects,
                GsonHelper.getAsDouble(obj, "lift", 0.0),
                GsonHelper.getAsDouble(obj, "arcana", 0.0),
                GsonHelper.getAsDouble(obj, "range", defaultRange)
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
        if ((type == EffectType.LOAD_AMMO || type == EffectType.EXTRA_RELOAD_ROUNDS) && value < 1) {
            throw new IllegalArgumentException(type + " needs \"value\" of at least 1 round");
        }
        if (type == EffectType.FIRE_MODE && !mode.equals("automatic")) {
            throw new IllegalArgumentException("fire_mode only supports \"mode\": \"automatic\"");
        }
        if (type == EffectType.LAUNCH && !mode.equals("look") && !mode.equals("move")) {
            throw new IllegalArgumentException("launch supports \"mode\": \"look\" or \"move\"");
        }
        if ((type == EffectType.GRANT_STATUS || type == EffectType.EXTEND_STATUS || type == EffectType.ARCANA_SHIELD) && effect.status.isEmpty()) {
            throw new IllegalArgumentException(type + " needs a \"status\"");
        }
        return effect;
    }
}
