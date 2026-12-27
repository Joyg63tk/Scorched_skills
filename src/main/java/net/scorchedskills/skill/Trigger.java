package net.scorchedskills.skill;

import java.util.Locale;

/**
 * When an action effect (apply_effect, ignite, load_ammo) happens. Passive effects such as damage or
 * attributes have no trigger: they apply whenever their keywords match.
 */
public enum Trigger {
    /** A gun hit lands. Keywords are the hit's. */
    ON_HIT,
    /** A gun hit kills. Keywords are the killing hit's. */
    ON_KILL,
    /** A reload of the held gun finishes. Keywords are the held gun's. */
    ON_RELOAD,
    /** The player switches from one gun to another. Keywords are the new gun's, plus "from:<weapon type>" of the old one. */
    ON_SWAP,
    /** The player uses this active talent from a skill slot. Only its own effects fire. Keywords are the held gun's, or none without a gun. */
    ON_USE;

    public static Trigger parse(String s) {
        return Trigger.valueOf(s.trim().toUpperCase(Locale.ROOT));
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
