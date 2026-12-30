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
    DUAL_WIELD,
    /** On its trigger, gives the player the status "status" (a keyword) for "duration" ticks, or "until" their next "reload" or "shot". Each trigger adds a stack, up to "max_stacks". */
    GRANT_STATUS,
    /** On hit: damages every enemy within "radius" of the target for "value" times the hit's damage. */
    EXPLODE,
    /** On hit: the nearest other enemy within "radius" of the target takes "value" times the hit's damage. */
    RICOCHET,
    /** On hit: up to "count" enemies in a cone behind the target, within "radius", take "value" times the hit's damage. */
    FRAGMENT,
    /** Enemies take "value" more damage from all sources per rank for each of "effects" (default blindness, slowness, glowing) the player put on them. */
    VULNERABILITY,
    /** While reloading a gun that loads one round at a time, each round loaded brings "value" more from your inventory. */
    EXTRA_RELOAD_ROUNDS,
    /** While aiming, attribute effects that raise spread only when hip firing lower it by the same amount instead. */
    FLIP_HIP_SPREAD,
    /** On its trigger (default on_use), deals "value" damage per rank to every enemy within "radius" of the player and throws them back. */
    BLAST,
    /** Deaths within "radius" of the player give them mana: "value" per rank for each point of the victim's max health. */
    ARCANA_DRAIN,
    /** On its trigger (default on_kill), the status "status" lasts "duration" ticks longer, and so do the mob effects in "effects" on the player. Never longer than a fresh one. */
    EXTEND_STATUS,
    /** On use: the enemy the player looks at, within "range", glows for "duration" ticks, takes "value" more damage from all sources and pays "arcana" when it dies. */
    MARK,
    /**
     * On use: throws the player with speed "value" and up with speed "lift", in blocks per tick. The landing does not hurt.
     * "mode" is "look" (forward) or "move" (the way they are walking, or back if they stand still).
     */
    LAUNCH,
    /** On use: the player charges "range" blocks ahead. Enemies within "radius" of them on the way take "value" damage and are thrown aside. */
    CHARGE,
    /** On use: moves the player up to "range" blocks to where they look, never into or through blocks. */
    BLINK,
    /** While the status "status" lasts, damage costs the player "value" mana per point instead of health, as long as they have any. */
    ARCANA_SHIELD,
    /** Shots use up no round. Tests the gun, its ammo and the player's statuses, not keywords from other talents. */
    FREE_AMMO,
    /** On use: fires every round in the held gun within "duration" ticks, each at an enemy in view within "range". */
    FAN,
    /** On use: after "duration" ticks, an explosion where the player aims, up to "range" blocks away, deals "value" damage to enemies within "radius". Breaks no blocks. */
    STRIKE,
    /** On use: sets down a turret for "duration" ticks that shoots enemies within "range" for "value" damage, twice a second. */
    SENTRY,
    /** On use: drops a wall for "duration" ticks that stops enemy shots. The player's own pass through and deal "value" more damage. */
    WALL,
    /** On use: sticks a charge where the player looks, for "duration" ticks at most. Using the talent again sets it off for "value" damage within "radius". */
    SATCHEL,
    /** On use: "count" small rockets that home in on enemies in view within "range" and deal "value" damage within "radius" each. */
    SALVO,
    /** On use: pulls enemies within "radius" of where the player aims, up to "range" away, together and slows them for "duration" ticks. */
    TETHER,
    /** On use: repairs the Soul Core linked to the player by "value" of its health and halves the damage it takes for "duration" ticks. */
    CORE_SURGE,
    /** On use: leaves a decoy that monsters within "range" attack. After "duration" ticks it explodes for "value" damage within "radius". */
    DECOY,
    /**
     * On its trigger (default on_kill), "chance" per rank to cast the Ars Nouveau spell on the gun, for its mana but without its wait.
     * Projectile and Touch spells land on the nearest enemy within "radius" of the kill, or in view within "range" after a reload or a swap.
     */
    CAST_SPELL;

    public static EffectType parse(String s) {
        return EffectType.valueOf(s.trim().toUpperCase(Locale.ROOT));
    }
}
