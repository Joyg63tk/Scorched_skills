package net.scorchedskills.skill;

import java.util.Locale;

/** What a skill effect does. Numeric values scale linearly with the node's rank. */
public enum EffectType {
    /** Adds "value" (0.05 = +5%) to the damage multiplier of matching hits. */
    DAMAGE_PERCENT,
    /** Adds "value" flat damage to matching hits. */
    DAMAGE_FLAT,
    /** Adds the "grant" keywords to any hit or weapon whose keywords match. This is how trees cross over. */
    GRANT_KEYWORDS,
    /** "chance" per rank to multiply a matching hit by "multiplier". */
    CRIT,
    /** "chance" per rank to set the target on fire for "seconds". */
    IGNITE,
    /** "chance" per rank to give the target the mob effect "effect" for "duration" ticks at "amplifier". */
    APPLY_EFFECT,
    /** Knocks the target back with "value" strength per rank. */
    KNOCKBACK,
    /** Heals the shooter for "value" (fraction) of the damage dealt. */
    LIFESTEAL,
    /** Reduces incoming damage whose keywords match by "value" (fraction). */
    DAMAGE_REDUCTION,
    /** Adds an attribute modifier while the held item's keywords match (or always, with no condition). */
    ATTRIBUTE,
    /** Adds "level" levels of "enchantment" per rank to the held gun while its keywords match, without changing the item. */
    ENCHANTMENT,
    /** On its trigger (default on_kill), "chance" per rank to load "value" rounds (default 1) into the held gun, up to its capacity. */
    LOAD_AMMO,
    /** The held gun fires "value" (0.05 = 5%) faster per rank while its keywords match. */
    FIRE_RATE,
    /** The held gun fires in "mode" (only "automatic" for now) while its keywords match, if it is semi-automatic. */
    FIRE_MODE,
    /** Lets the player fire a gun in each hand, one per mouse button, while the keywords of both guns match. */
    DUAL_WIELD;

    public static EffectType parse(String s) {
        return EffectType.valueOf(s.trim().toUpperCase(Locale.ROOT));
    }
}
